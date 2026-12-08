# Renders brand/app-icon.svg to brand/photon.ico, the icon the launcher shortcuts use.
#
# There is no SVG rasterizer on a stock Windows box and none in the repo, so this drives
# Edge headless (present on every Windows 10/11) for the SVG -> PNG step and Pillow, installed
# in the repo's .venv, for the PNG -> multi-size ICO step. Run it after editing app-icon.svg.
$ErrorActionPreference = 'Stop'

$iconsRoot = $PSScriptRoot                        # art/icons
$repo      = Split-Path -Parent (Split-Path -Parent $iconsRoot)
$brand     = Join-Path $iconsRoot 'brand'
$svg       = Join-Path $brand 'app-icon.svg'
$png       = Join-Path $env:TEMP 'photon-app-icon.png'
$ico       = Join-Path $brand 'photon.ico'

$edge = @(
    "$env:ProgramFiles\Microsoft\Edge\Application\msedge.exe",
    "${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe"
) | Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
if (-not $edge) { throw 'Microsoft Edge not found; it is the only SVG rasterizer available here.' }

$python = Join-Path $repo '.venv\Scripts\python.exe'
if (-not (Test-Path -LiteralPath $python)) {
    throw "Pillow's virtualenv not found at $python - the PNG -> ICO step needs it."
}

# Inline the SVG rather than <img src="file://...">: Chromium refuses file:// subresources
# from a file:// page, and the mark would silently render as an empty page.
$html = Join-Path $env:TEMP 'photon-app-icon.html'
$svgMarkup = (Get-Content -LiteralPath $svg -Raw).Trim()
@"
<!doctype html>
<html><head><meta charset="utf-8"><style>
  html, body { margin: 0; padding: 0; background: transparent; }
  svg { display: block; width: 512px; height: 512px; }
</style></head><body>
$svgMarkup
</body></html>
"@ | Set-Content -LiteralPath $html -Encoding UTF8

$htmlUri = 'file:///' + ($html -replace '\\', '/')
Write-Output "rasterizing $svg via Edge ..."
& $edge --headless=new --disable-gpu --no-first-run --no-default-browser-check --hide-scrollbars `
    --force-device-scale-factor=1 --window-size=512,512 --default-background-color=00000000 `
    --user-data-dir="$env:TEMP\photon-icon-edge" --screenshot="$png" $htmlUri | Out-Null

if (-not (Test-Path -LiteralPath $png)) { throw "Edge did not write $png" }

& $python -c @"
from PIL import Image
im = Image.open(r'$png').convert('RGBA')
if im.size != (512, 512):
    raise SystemExit(f'expected a 512x512 screenshot, got {im.size}')
sizes = [(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)]
im.save(r'$ico', format='ICO', sizes=sizes)
print('wrote', r'$ico', 'with sizes', sizes)
"@
