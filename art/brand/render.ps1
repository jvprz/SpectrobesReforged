# Renders the logo+title PNGs from lockup.html with headless Edge, then trims transparent edges.
$ErrorActionPreference = 'Stop'
$edge = 'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe'
$dir = $PSScriptRoot
$page = 'file:///' + $dir.Replace([char]92,[char]47) + '/lockup.html'
Add-Type -AssemblyName System.Drawing
function Invoke-Shot($query, $out, $w, $h) {
  $tmp = Join-Path $env:TEMP ("sr-" + [guid]::NewGuid() + '.png')
  & $edge --headless=new --disable-gpu --hide-scrollbars --default-background-color=00000000 --allow-file-access-from-files "--window-size=$w,$h" "--screenshot=$tmp" "$page$query" | Out-Null
  Start-Sleep -Milliseconds 300
  Move-Item -Force $tmp (Join-Path $dir $out)
}
function Invoke-Trim($file, $pad) {
  $path = Join-Path $dir $file
  $src = [System.Drawing.Bitmap]::FromFile($path)
  $minX=$src.Width;$minY=$src.Height;$maxX=0;$maxY=0
  for($y=0;$y -lt $src.Height;$y+=2){for($x=0;$x -lt $src.Width;$x+=2){if($src.GetPixel($x,$y).A -gt 8){if($x -lt $minX){$minX=$x};if($x -gt $maxX){$maxX=$x};if($y -lt $minY){$minY=$y};if($y -gt $maxY){$maxY=$y}}}}
  $w=$maxX-$minX+1+2*$pad;$h=$maxY-$minY+1+2*$pad
  $dst = New-Object System.Drawing.Bitmap $w,$h
  $g=[System.Drawing.Graphics]::FromImage($dst);$g.Clear([System.Drawing.Color]::Transparent)
  $g.DrawImage($src,(New-Object System.Drawing.Rectangle $pad,$pad,($maxX-$minX+1),($maxY-$minY+1)),(New-Object System.Drawing.Rectangle $minX,$minY,($maxX-$minX+1),($maxY-$minY+1)),[System.Drawing.GraphicsUnit]::Pixel)
  $src.Dispose();$dst.Save($path,[System.Drawing.Imaging.ImageFormat]::Png);$dst.Dispose();"$file ${w}x$h"
}
Invoke-Shot '?ink=dark' 'logo-title-dark.png' 1500 520
Invoke-Shot '?ink=light' 'logo-title-light.png' 1500 520
Invoke-Shot '?banner=1' 'banner.png' 1600 400
Invoke-Trim 'logo-title-dark.png' 16
Invoke-Trim 'logo-title-light.png' 16
