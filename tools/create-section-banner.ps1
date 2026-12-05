# Original pixel-art hover animation; one right-hand rotor inside a transparent one-pixel gutter.
Add-Type -AssemblyName System.Drawing
$path=Join-Path $PSScriptRoot '../src/main/resources/assets/vectorcontrols/textures/gui/sprites/banner.png'
New-Item -ItemType Directory -Force (Split-Path $path) | Out-Null
$frames=16;$bitmap=[Drawing.Bitmap]::new(162,(18*$frames))
function Pixel($x,$y,$hex){if($x -ge 1 -and $x -lt 161 -and $y -ge 1 -and $y -lt 17){$bitmap.SetPixel($x,($y+18*$script:frame),[Drawing.ColorTranslator]::FromHtml($hex))}}
function Rect($x,$y,$w,$h,$hex){for($py=$y;$py -lt $y+$h;$py++){for($px=$x;$px -lt $x+$w;$px++){Pixel $px $py $hex}}}
for($script:frame=0;$script:frame -lt $frames;$script:frame++){
 for($y=1;$y -lt 17;$y++){for($x=1;$x -lt 161;$x++){$colors=@('#343d3d','#394342','#414a48','#303838');Pixel $x $y $colors[([int][Math]::Floor($x/8)+[int][Math]::Floor($y/4))%4]}}

 foreach($x in @(3,158)){Pixel $x 4 '#858d83';Pixel $x 13 '#858d83'}
 # A quarter turn loops seamlessly for four identical blades, with crisp nearest-pixel sampling.
 $angle=$script:frame*[Math]::PI/(2*$frames);$c=[Math]::Cos($angle);$s=[Math]::Sin($angle)
 for($y=2;$y -le 15;$y++){for($x=139;$x -le 153;$x++){
  $dx=$x-146;$dy=$y-8.5;$u=$dx*$c+$dy*$s;$v=-$dx*$s+$dy*$c
  if(([Math]::Abs($u) -le 1.1 -and [Math]::Abs($v) -le 6.4) -or ([Math]::Abs($v) -le 1.1 -and [Math]::Abs($u) -le 6.4)){
   $color=if($u+$v -lt -1){'#dfbb6d'}elseif($u+$v -gt 1){'#a7803e'}else{'#c19b4e'};Pixel $x $y $color
  }
 }}
 Rect 144 7 5 4 '#222a29';Rect 145 8 3 2 '#c4a365';Pixel 146 8 '#68726a'
}
$bitmap.Save([IO.Path]::GetFullPath($path),[Drawing.Imaging.ImageFormat]::Png);$bitmap.Dispose()
@{animation=@{frametime=2;width=162;height=18;interpolate=$false}} | ConvertTo-Json -Depth 4 | Set-Content "$path.mcmeta"

