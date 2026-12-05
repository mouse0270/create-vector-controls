# Simple pitched marine rotor: explicit mesh avoids overlapping cubes on the beveled cap.
function Point($x,$y,$z){[System.Numerics.Vector3]::new($x,$y,$z)}
function StartMesh{ $script:mesh=[Collections.Generic.List[string]]::new();$script:mesh.Add('mtllib marine.mtl');$script:vertex=0 }
function Face($points,$material,$planar=$false,$faceUv=$null){
 $script:mesh.Add("usemtl $material");$ids=@();$uv=@(@(.25,.25),@(.75,.25),@(.75,.75),@(.25,.75))
  if($faceUv){$uv=@(@(($faceUv[0]/16),($faceUv[1]/16)),@(($faceUv[2]/16),($faceUv[1]/16)),@(($faceUv[2]/16),($faceUv[3]/16)),@(($faceUv[0]/16),($faceUv[3]/16)))}
 for($i=0;$i -lt $points.Count;$i++){$v=$points[$i];$script:mesh.Add(('v {0:F7} {1:F7} {2:F7}' -f ($v.X/16),($v.Y/16),($v.Z/16)));if($planar){$script:mesh.Add(('vt {0:F7} {1:F7}' -f (.25+($v.X-4.75)/13),(.25+($v.Z-4.75)/13)))}else{$script:mesh.Add(('vt {0} {1}' -f $uv[$i][0],$uv[$i][1]))};$script:vertex++;$ids+="$($script:vertex)/$($script:vertex)"}
 $script:mesh.Add('f '+($ids -join ' '))
}
function MeshCube($e,$lift=0){
 $a=$e.from;$b=$e.to;$points=@((Point $a[0] $a[1] $a[2]),(Point $b[0] $a[1] $a[2]),(Point $b[0] $b[1] $a[2]),(Point $a[0] $b[1] $a[2]),(Point $a[0] $a[1] $b[2]),(Point $b[0] $a[1] $b[2]),(Point $b[0] $b[1] $b[2]),(Point $a[0] $b[1] $b[2]))
 for($i=0;$i -lt 8;$i++){
  $v=$points[$i]
  if($e.rotation){$r=$e.rotation;$o=Point $r.origin[0] $r.origin[1] $r.origin[2];$v-=$o;$c=[Math]::Cos($r.angle*[Math]::PI/180);$s=[Math]::Sin($r.angle*[Math]::PI/180)
   switch($r.axis){'x'{$v=Point $v.X ($c*$v.Y-$s*$v.Z) ($s*$v.Y+$c*$v.Z)} 'y'{$v=Point ($c*$v.X+$s*$v.Z) $v.Y (-$s*$v.X+$c*$v.Z)} 'z'{$v=Point ($c*$v.X-$s*$v.Y) ($s*$v.X+$c*$v.Y) $v.Z}};$v+=$o
  };$v.Y+=$lift;$points[$i]=$v
 }
 $faceNames=@('north','south','west','east','down','up');$faceIndex=0
 foreach($indices in @(@(0,3,2,1),@(4,5,6,7),@(0,4,7,3),@(1,2,6,5),@(0,1,5,4),@(3,7,6,2))){$material=$e.faces[$faceNames[$faceIndex]].texture.TrimStart('#');if($material -in @("shaft","shaft_end")){Face @($indices | ForEach-Object {$points[$_]}) $material $false $e.faces[$faceNames[$faceIndex]].uv}else{Face @($indices | ForEach-Object {$points[$_]}) $material};$faceIndex++}
}
function Cap($lift){
 $rings=@();foreach($tier in @(@(3.25,6.8),@(3.25,9),@(2.8,9.5))){$ring=@();foreach($i in 0..7){$a=($i*45+22.5)*[Math]::PI/180;$ring+=Point (8+$tier[0]*[Math]::Cos($a)) ($tier[1]+$lift) (8+$tier[0]*[Math]::Sin($a))};$rings+=,$ring}
 foreach($i in 0..7){$j=($i+1)%8;foreach($k in 0..1){Face @($rings[$k][$i],$rings[$k+1][$i],$rings[$k+1][$j],$rings[$k][$j]) 'bronze'};Face @((Point 8 (9.5+$lift) 8),$rings[2][$j],$rings[2][$i]) 'bronze' $true;Face @((Point 8 (6.8+$lift) 8),$rings[0][$i],$rings[0][$j]) 'bronze'}
 MeshCube (Cube @(7.4,9.5,7.4) @(8.6,9.85,8.6) '#metal') $lift
}
function Rotor($reverse,$lift){
 $hand=if($reverse){-1}else{1}
 # Each radial assembly has one root arm, one collar, and one pitched blade plate.
 foreach($sector in 0..3){
  $parts=@(@(2.5,5.25,-.85,.85,7.4,8.6,'#bronze'),@(4.6,5.65,-2.15,2.15,7.05,8.95,'#metal'),@(5.5,12,-2,2,7.55,8.45,'#bronze'))
  foreach($part in $parts){$a=$part[0];$b=$part[1];$c=$part[2];$d=$part[3]
   switch($sector){0{$x0=$a;$x1=$b;$z0=$c;$z1=$d;$axis='x';$pitch=-22.5*$hand}1{$x0=-$d;$x1=-$c;$z0=$a;$z1=$b;$axis='z';$pitch=-22.5*$hand}2{$x0=-$b;$x1=-$a;$z0=-$d;$z1=-$c;$axis='x';$pitch=22.5*$hand}3{$x0=$c;$x1=$d;$z0=-$b;$z1=-$a;$axis='z';$pitch=22.5*$hand}}
   MeshCube (Cube @((8+$x0),$part[4],(8+$z0)) @((8+$x1),$part[5],(8+$z1)) $part[6] @{origin=@(8,8,8);axis=$axis;angle=$pitch}) $lift
  }
 };Cap $lift
}
$meshDir="$root/assets/vectorcontrols/models/block/underwater"
$mtl=@();foreach($key in $textures.Keys){$mtl+="newmtl $key";$mtl+='Kd 1 1 1';$mtl+="map_Kd $($textures[$key])"};$mtl | Set-Content "$meshDir/marine.mtl"
foreach($reverse in @($false,$true)){
 $name=if($reverse){'rotor_reversed'}else{'rotor'};StartMesh;Rotor $reverse 0;$script:mesh | Set-Content "$meshDir/$name.obj"
 SaveJson "$meshDir/$name.json" @{parent='minecraft:block/block';loader='neoforge:obj';model="vectorcontrols:models/block/underwater/$name.obj";automatic_culling=$false;emissive_ambient=$false;textures=$textures}
}
StartMesh;foreach($e in $base){MeshCube $e}
# Items have no block-entity renderer, so include their rear shaft explicitly.
$itemShaft=Cube @(6,0,6) @(10,8,10) '#shaft'
$itemShaft.faces.down.texture='#shaft_end';$itemShaft.faces.up.texture='#shaft_end'
foreach($face in @("north","south","east","west")){$itemShaft.faces[$face].uv=@(6,0,10,8)};$itemShaft.faces.down.uv=@(6,6,10,10);$itemShaft.faces.up.uv=@(6,6,10,10);
MeshCube $itemShaft;MeshCube $singleSpindle 6;Rotor $false 6;$script:mesh | Set-Content "$meshDir/item.obj"
SaveJson "$root/assets/vectorcontrols/models/item/underwater_propeller.json" @{parent='minecraft:block/block';loader='neoforge:obj';model='vectorcontrols:models/block/underwater/item.obj';automatic_culling=$false;emissive_ambient=$false;textures=$textures}



