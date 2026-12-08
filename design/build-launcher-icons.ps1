# Regenerates legacy launcher PNGs (mipmap-*) and the 512px store icon from the
# hex-aperture mark geometry in design/proposed-graphics-assets/brand/app-icon.svg.
Add-Type -AssemblyName System.Drawing
$root = Split-Path $PSScriptRoot -Parent
$res = Join-Path $root 'app\src\main\res'

function New-Icon([int]$size, [bool]$round) {
    $bmp = New-Object System.Drawing.Bitmap $size, $size
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = 'AntiAlias'
    $g.Clear([System.Drawing.Color]::Transparent)
    $navy = New-Object System.Drawing.SolidBrush ([System.Drawing.ColorTranslator]::FromHtml('#0A0E27'))
    if ($round) { $g.FillEllipse($navy, 0, 0, $size - 1, $size - 1) }
    else {
        $r = $size * 115 / 512 * 2
        $gp = New-Object System.Drawing.Drawing2D.GraphicsPath
        $gp.AddArc(0, 0, $r, $r, 180, 90); $gp.AddArc($size - $r - 1, 0, $r, $r, 270, 90)
        $gp.AddArc($size - $r - 1, $size - $r - 1, $r, $r, 0, 90); $gp.AddArc(0, $size - $r - 1, $r, $r, 90, 90)
        $gp.CloseFigure(); $g.FillPath($navy, $gp)
    }
    # Same scale as app-icon.svg (2.9 on a 512 tile).
    $s = $size / 512.0 * 2.9
    $blade = @(@(98, 54), @(76, 92.1), @(54, 71), @(68.7, 62.5))
    foreach ($k in 0..5) {
        $ang = $k * 60 * [math]::PI / 180
        $col = if ($k % 2 -eq 0) { '#61DFCD' } else { '#39A794' }
        $pts = foreach ($p in $blade) {
            $x = $p[0] - 54; $y = $p[1] - 54
            $rx = $x * [math]::Cos($ang) - $y * [math]::Sin($ang)
            $ry = $x * [math]::Sin($ang) + $y * [math]::Cos($ang)
            New-Object System.Drawing.PointF ([single]($size / 2 + $rx * $s)), ([single]($size / 2 + $ry * $s))
        }
        $g.FillPolygon((New-Object System.Drawing.SolidBrush ([System.Drawing.ColorTranslator]::FromHtml($col))), [System.Drawing.PointF[]]$pts)
    }
    $cr = 4.5 * $s
    $g.FillEllipse((New-Object System.Drawing.SolidBrush ([System.Drawing.ColorTranslator]::FromHtml('#E8F0FF'))), $size / 2 - $cr, $size / 2 - $cr, 2 * $cr, 2 * $cr)
    $g.Dispose(); return $bmp
}

$densities = @{ mdpi = 48; hdpi = 72; xhdpi = 96; xxhdpi = 144; xxxhdpi = 192 }
foreach ($d in $densities.GetEnumerator()) {
    foreach ($round in $false, $true) {
        $name = if ($round) { 'ic_launcher_round.png' } else { 'ic_launcher.png' }
        $bmp = New-Icon $d.Value $round
        $bmp.Save((Join-Path $res "mipmap-$($d.Key)\$name"), [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose()
    }
}
$bmp = New-Icon 512 $false
$bmp.Save((Join-Path $PSScriptRoot 'proposed-graphics-assets\brand\app-icon-512.png'), [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose()
