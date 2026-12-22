Add-Type -AssemblyName System.Drawing
$root = Split-Path $PSScriptRoot
$labels = [IO.File]::ReadAllText("$root\build\poster.json", [Text.Encoding]::UTF8) | ConvertFrom-Json
$img = [Drawing.Bitmap]::FromFile("$root\build\poster_raw.png")
$g = [Drawing.Graphics]::FromImage($img)
$g.TextRenderingHint = 'AntiAliasGridFit'
$font = New-Object Drawing.Font('Segoe UI', 24, [Drawing.FontStyle]::Bold, [Drawing.GraphicsUnit]::Pixel)
$fmt = New-Object Drawing.StringFormat
$fmt.Alignment = 'Center'; $fmt.LineAlignment = 'Center'
$band = New-Object Drawing.SolidBrush ([Drawing.Color]::FromArgb(38, 42, 50))
foreach ($l in $labels) {
    $g.FillRectangle($band, $l.x + 6, $l.y + 4, $l.w - 12, $l.h - 12)
    $g.DrawString($l.name, $font, [Drawing.Brushes]::White, (New-Object Drawing.RectangleF ($l.x + 6), ($l.y + 4), ($l.w - 12), ($l.h - 12)), $fmt)
}
$g.Dispose()
$img.Save("$root\art\preview\_tutte_le_tute.png", [Drawing.Imaging.ImageFormat]::Png)
$img.Dispose()
