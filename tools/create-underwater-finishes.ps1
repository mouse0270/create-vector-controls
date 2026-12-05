$ErrorActionPreference='Stop'
$assets='src/main/resources/assets/vectorcontrols'
function WriteJson($path,$value){$value | ConvertTo-Json -Depth 70 | Set-Content -Encoding utf8NoBOM $path}
foreach($name in @('block','grouped','joint','rotor','rotor_reversed')){
 $j=Get-Content "$assets/models/block/underwater/$name.json" -Raw | ConvertFrom-Json -AsHashtable
 $j.textures.bronze='create:block/andesite_block';$j.textures.particle='create:block/andesite_block'
 if($j.loader -eq 'neoforge:obj'){$j.mtl_override='vectorcontrols:models/block/underwater/marine_andesite.mtl'}
 WriteJson "$assets/models/block/underwater/${name}_andesite.json" $j
}
(Get-Content "$assets/models/block/underwater/marine.mtl" -Raw).Replace('create:block/brass_block','create:block/andesite_block') | Set-Content -Encoding utf8NoBOM "$assets/models/block/underwater/marine_andesite.mtl"
$j=Get-Content "$assets/models/item/underwater_propeller.json" -Raw | ConvertFrom-Json -AsHashtable
$j.Remove('overrides') | Out-Null
$grey=$j | ConvertTo-Json -Depth 30 | ConvertFrom-Json -AsHashtable
$grey.textures.bronze='create:block/andesite_block';$grey.textures.particle='create:block/andesite_block';$grey.mtl_override='vectorcontrols:models/block/underwater/marine_andesite.mtl'
WriteJson "$assets/models/item/underwater_propeller_andesite.json" $grey
$j.overrides=@(@{predicate=@{'vectorcontrols:andesite_finish'=1};model='vectorcontrols:item/underwater_propeller_andesite'})
WriteJson "$assets/models/item/underwater_propeller.json" $j
$states=Get-Content "$assets/blockstates/underwater_propeller.json" -Raw | ConvertFrom-Json -AsHashtable
$variants=@{}
foreach($key in $states.variants.Keys){if($key.Contains('andesite_finish=true')){continue};$baseKey=$key -replace ',andesite_finish=false','';foreach($finish in @('false','true')){$v=$states.variants[$key] | ConvertTo-Json | ConvertFrom-Json -AsHashtable;if($finish -eq 'true'){$v.model+='_andesite'};$variants["$baseKey,andesite_finish=$finish"]=$v}}
WriteJson "$assets/blockstates/underwater_propeller.json" @{variants=$variants}
$loot='src/main/resources/data/vectorcontrols/loot_table/blocks/underwater_propeller.json'
$j=Get-Content $loot -Raw | ConvertFrom-Json -AsHashtable
$j.pools[0].entries[0].functions=@(@{function='minecraft:copy_state';block='vectorcontrols:underwater_propeller';properties=@('andesite_finish');conditions=@(@{condition='minecraft:block_state_property';block='vectorcontrols:underwater_propeller';properties=@{andesite_finish='true'}})})
WriteJson $loot $j
