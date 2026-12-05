$ErrorActionPreference='Stop'
$root='src/main/resources'
function SaveJson($path,$value){New-Item -ItemType Directory -Force (Split-Path $path) | Out-Null; $value | ConvertTo-Json -Depth 40 | Set-Content $path}
function Cube($from,$to,$texture,$rotation=$null){
 $dx=[Math]::Min(12,$to[0]-$from[0]);$dy=[Math]::Min(12,$to[1]-$from[1]);$dz=[Math]::Min(12,$to[2]-$from[2])
 $faces=@{};foreach($face in @('up','down','north','south','east','west')){
  $u=$dx;$v=$dy;if($face -in @('up','down')){$v=$dz};if($face -in @('east','west')){$u=$dz}
  $faces[$face]=@{uv=@(2,2,(2+$u),(2+$v));texture=$texture}
 }
 $e=@{from=$from;to=$to;faces=$faces};if($rotation){$e.rotation=$rotation};return $e
}
function Octagon($radius,$bottom,$top,$texture){
 # Disjoint bands form a stepped round section without overlapping coplanar faces.
 $bands=@(@(-1,-.8,.55),@(-.8,-.45,.85),@(-.45,.45,1),@(.45,.8,.85),@(.8,1,.55))
 foreach($band in $bands){Cube @((8-$radius*$band[2]),$bottom,(8+$radius*$band[0])) @((8+$radius*$band[2]),$top,(8+$radius*$band[1])) $texture}
}
$textures=@{particle='create:block/brass_block';body='create:block/industrial_iron_block';metal='minecraft:block/polished_deepslate';bronze='create:block/brass_block';bolt='minecraft:block/iron_block';rear='minecraft:block/polished_andesite';shaft='create:block/axis';shaft_end='create:block/axis_top'}
# Disjoint body pieces: corner rails replace material instead of overlaying casing faces.
$base=@((Cube @(1.25,2,0) @(14.75,6.75,16) '#body'),(Cube @(0,2,1.25) @(1.25,6.75,14.75) '#body'),(Cube @(14.75,2,1.25) @(16,6.75,14.75) '#body'),(Cube @(0,6.75,0) @(16,8,16) '#metal'))
foreach($x in @(0,14.75)){foreach($z in @(0,14.75)){
 $base+=Cube @($x,1,$z) @(($x+1.25),6.75,($z+1.25)) '#bronze'
 $base+=Cube @($x,8,$z) @(($x+1.25),8.5,($z+1.25)) '#bolt'
}}
# Continue the side shell to the back rim, leaving the center recessed.
$base+=Cube @(1.25,1,0) @(14.75,2,2) '#body'
$base+=Cube @(1.25,1,14) @(14.75,2,16) '#body'
$base+=Cube @(0,1,1.25) @(1.25,2,14.75) '#body'
$base+=Cube @(14.75,1,1.25) @(16,2,14.75) '#body'
$base+=Cube @(1.25,1,2) @(2,2,14) '#body'
$base+=Cube @(14,1,2) @(14.75,2,14) '#body'
function Ring($outerMin,$outerMax,$innerMin,$innerMax,$bottom,$top,$texture){
 @((Cube @($outerMin,$bottom,$outerMin) @($innerMin,$top,$outerMax) $texture),
 (Cube @($innerMax,$bottom,$outerMin) @($outerMax,$top,$outerMax) $texture),
 (Cube @($innerMin,$bottom,$outerMin) @($innerMax,$top,$innerMin) $texture),
 (Cube @($innerMin,$bottom,$innerMax) @($innerMax,$top,$outerMax) $texture))
}
# Matching rear materials: brass perimeter, polished andesite panel, dark bearing surround.
# The native rotating half-shaft reaches y=0; the pocket exposes two model pixels of its length.
$base+=Ring 0 16 2 14 0 1 '#bronze'
$base+=Ring 2 14 5 11 1.5 2 '#rear'
$base+=Ring 4 12 5 11 1 1.5 '#metal'
$casing=@($base)
$base+=Octagon 4.1 8 9.25 '#bronze'
$base+=Octagon 3.25 9.25 10 '#metal'
$base+=Cube @(6.5,10,6.5) @(9.5,12,9.5) '#metal'
# Fork shoulders make the short steering joint visible behind the rotor.
$base+=Cube @(3.5,8,6) @(5,11.5,10) '#metal'
$base+=Cube @(11,8,6) @(12.5,11.5,10) '#metal'
$base+=Cube @(3.25,9,7) @(5.25,10.5,9) '#bronze'
$base+=Cube @(10.75,9,7) @(12.75,10.5,9) '#bronze'
SaveJson "$root/assets/vectorcontrols/models/block/underwater/block.json" @{textures=$textures;elements=$base}
# Cover the rear half-shaft ends (y=8) with a real thickness, not a coplanar front face.
$groupedCasing=@($casing | ForEach-Object { $e=$_ | ConvertTo-Json -Depth 20 | ConvertFrom-Json -AsHashtable; if($e.from[1] -eq 6.75 -and $e.to[1] -eq 8){$e.to[1]=8.125};$e })
SaveJson "$root/assets/vectorcontrols/models/block/underwater/grouped.json" @{textures=$textures;elements=$groupedCasing}
# In rotor coordinates: enters the steering joint and continues inside both staggered caps.
$spindle=Cube @(6.75,3,6.75) @(9.25,12,9.25) '#shaft'
$spindle.faces.up.texture='#shaft_end';$spindle.faces.down.texture='#shaft_end'
foreach($face in @('north','south','east','west')){$spindle.faces[$face].uv=@(6,0,10,9)}
$spindle.faces.up.uv=@(6,6,10,10);$spindle.faces.down.uv=@(6,6,10,10)
SaveJson "$root/assets/vectorcontrols/models/block/underwater/spindle.json" @{textures=$textures;elements=@($spindle)}
$singleSpindle=$spindle | ConvertTo-Json -Depth 20 | ConvertFrom-Json -AsHashtable
$singleSpindle.to[1]=8
foreach($face in @('north','south','east','west')){$singleSpindle.faces[$face].uv=@(6,0,10,5)}
SaveJson "$root/assets/vectorcontrols/models/block/underwater/spindle_single.json" @{textures=$textures;elements=@($singleSpindle)}
SaveJson "$root/assets/vectorcontrols/models/block/underwater/joint.json" @{textures=$textures;elements=@($base | Select-Object -Skip $casing.Count)}
SaveJson "$root/assets/vectorcontrols/models/block/empty.json" @{elements=@();textures=@{particle='create:block/brass_block'}}
. (Join-Path $PSScriptRoot 'marine-rotor-mesh.ps1')
$original=Get-Content "$root/assets/vectorcontrols/blockstates/andesite_propeller.json" -Raw | ConvertFrom-Json -AsHashtable
$variants=@{};foreach($key in $original.variants.Keys){foreach($grouped in @($false,$true)){$variant=@{};foreach($property in $original.variants[$key].Keys){$variant[$property]=$original.variants[$key][$property]};$model=if($grouped){'grouped'}else{'block'};$variant.model="vectorcontrols:block/underwater/$model";$variants["$key,grouped=$($grouped.ToString().ToLower())"]=$variant}}
SaveJson "$root/assets/vectorcontrols/blockstates/underwater_propeller.json" @{variants=$variants}
$lang=Get-Content "$root/assets/vectorcontrols/lang/en_us.json" -Raw | ConvertFrom-Json -AsHashtable
$lang['block.vectorcontrols.underwater_propeller']='Vector Underwater Propeller'
$lang['tooltip.vectorcontrols.water']='Water-only thrust. Submerge the blades; reverse shaft rotation or wrench the head to reverse thrust.'
$lang['tooltip.vectorcontrols.immersion']='  Blade immersion: %s%%'
SaveJson "$root/assets/vectorcontrols/lang/en_us.json" $lang
SaveJson "$root/data/vectorcontrols/recipe/underwater_propeller.json" @{type='minecraft:crafting_shaped';category='redstone';pattern=@('CLC','LPL','CLC');key=@{C=@{item='minecraft:copper_ingot'};L=@{item='create:redstone_link'};P=@{item='create:precision_mechanism'}};result=@{id='vectorcontrols:underwater_propeller';count=1}}
$s=Get-Content "$root/data/vectorcontrols/loot_table/blocks/andesite_propeller.json" -Raw; $s.Replace('andesite_propeller','underwater_propeller') | Set-Content "$root/data/vectorcontrols/loot_table/blocks/underwater_propeller.json"
foreach($tool in @('axe','pickaxe')){$p="$root/data/minecraft/tags/block/mineable/$tool.json";$tag=Get-Content $p -Raw | ConvertFrom-Json -AsHashtable;$tag.values=@($tag.values+'vectorcontrols:underwater_propeller' | Select-Object -Unique);SaveJson $p $tag}









. (Join-Path $PSScriptRoot 'create-underwater-finishes.ps1')
