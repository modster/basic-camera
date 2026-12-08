# Regenerates index.html by inlining every SVG in brand/ and ui/.
# currentColor inherits from CSS, so UI icons render in terminal green on the CRT backdrop.
$root = $PSScriptRoot
$ErrorActionPreference = 'Stop'

function Read-Icons([string]$dir) {
    Get-ChildItem (Join-Path $root $dir) -Filter *.svg | Sort-Object Name | ForEach-Object {
        $svg = (Get-Content $_.FullName -Raw).Trim()
        # XML well-formedness gate: fail the build on a malformed icon
        [xml]$null = $svg
        [PSCustomObject]@{ Name = $_.BaseName; Svg = $svg }
    }
}

function Render-Cells($icons, [string]$cls) {
    ($icons | ForEach-Object {
        "      <div class=""cell""><div class=""glyph $cls"">$($_.Svg)</div><span class=""name"">$($_.Name)</span></div>"
    }) -join "`n"
}

$brand = Read-Icons 'brand'
$ui    = Read-Icons 'ui'
$stamp = Get-Date -Format 'yyyy-MM-dd HH:mm'

$html = @"
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>Photon Photo - Terminal Lens icon set</title>
<style>
  :root { color-scheme: dark; }
  body { background: #0A0E27; color: #B0C4D4; font-family: 'JetBrains Mono', ui-monospace, monospace;
         margin: 0; padding: 32px 40px 56px; }
  h1 { color: #61DFCD; font-size: 15px; letter-spacing: .18em; margin: 0 0 4px; font-weight: 600; }
  h2 { color: #7CDBF5; font-size: 12px; letter-spacing: .18em; margin: 36px 0 14px; font-weight: 500; }
  p.meta { margin: 0; font-size: 11px; opacity: .65; }
  .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(112px, 1fr)); gap: 14px; }
  .grid.brand { grid-template-columns: repeat(auto-fill, minmax(180px, 1fr)); }
  .cell { background: #131829; border: 1px solid #1D2738; border-radius: 8px;
          display: flex; flex-direction: column; align-items: center; gap: 8px; padding: 16px 8px 12px; }
  .glyph { width: 48px; height: 48px; color: #61DFCD; }
  .glyph svg { width: 100%; height: 100%; display: block; }
  .glyph.brandglyph { width: 108px; height: 108px; }
  .grid.brand .cell { padding-top: 22px; }
  .name { font-size: 10px; letter-spacing: .12em; }
</style>
</head>
<body>
  <h1>PHOTON PHOTO &mdash; TERMINAL LENS ICON SET</h1>
  <p class="meta">hybrid fill+stroke &middot; 24dp grid &middot; currentColor UI glyphs &middot; generated $stamp by build-contact-sheet.ps1</p>

  <h2>BRAND MARKS</h2>
  <div class="grid brand">
$(Render-Cells $brand 'brandglyph')
  </div>

  <h2>UI ICONS &mdash; ACTIVE (#61DFCD)</h2>
  <div class="grid">
$(Render-Cells $ui '')
  </div>
</body>
</html>
"@

Set-Content (Join-Path $root 'index.html') $html -Encoding UTF8
Write-Output "index.html regenerated: $($brand.Count) brand marks, $($ui.Count) UI icons."
