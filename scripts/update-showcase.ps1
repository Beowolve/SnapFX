[CmdletBinding()]
param(
    [string]$FFmpeg = "ffmpeg",
    [ValidateSet("afterglow", "window-seat", "a-paper-sky")]
    [string]$Music = "window-seat",
    [switch]$Preview
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$encoder = (Get-Command -Name $FFmpeg -CommandType Application -ErrorAction Stop).Source
$pom = [xml][System.IO.File]::ReadAllText((Join-Path $root "examples/editor/pom.xml"))
$version = $pom.project.properties.'snapfx.version'
if ($version -notmatch '^\d+\.\d+\.\d+$') { throw "Expected a release version in the editor POM." }
$wrapper = if ($env:OS -eq "Windows_NT") { "gradlew.bat" } else { "gradlew" }
$output = Join-Path $root "build/showcase-render"
$assets = @{
    "full.mp4" = "docs/images/snapfx-showcase.mp4"
    "web.mp4" = "website/static/img/snapfx-showcase.mp4"
    "poster.png" = "website/static/img/snapfx-showcase.png"
    "showcase.json" = "website/showcase.json"
}
Push-Location $root
try {
    & (Join-Path $root $wrapper) :snapfx-demo:renderShowcase "-PshowcaseVersion=$version" "-PshowcaseEncoder=$encoder" `
        "-PshowcaseMusic=$($Music.ToLowerInvariant())"
    if ($LASTEXITCODE -ne 0) { throw "Showcase render failed. No site assets copied." }
    foreach ($name in $assets.Keys) {
        $file = Get-Item -LiteralPath (Join-Path $output $name)
        if (!$file.Length) { throw "Empty output: $name" }
    }
    if (!$Preview) {
        foreach ($name in $assets.Keys) {
            Copy-Item -LiteralPath (Join-Path $output $name) -Destination $assets[$name]
        }
    }
    Write-Host "Rendered SnapFX $version with $Music in $output"
} finally {
    Pop-Location
}
