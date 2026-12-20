[CmdletBinding()]
param(
    [ValidateSet("Docking", "Overview", "Tabs", "Floating", "Snapping", "Sidebars",
        "Maximize", "Actions", "Lock", "Themes", "AtlantaFX", "Splitters", "Closing", "Debug", "Persistence")]
    [string[]]$Scenario,
    [switch]$Screenshots,
    [switch]$Videos,
    [switch]$All,
    [switch]$Preview,
    [string]$FFmpeg = "ffmpeg"
)

$ErrorActionPreference = "Stop"

if (!$Scenario -and !$Screenshots -and !$Videos -and !$All) {
    throw "Select -Scenario, -Screenshots, -Videos or -All. The recorder moves the real pointer."
}
$recordVideo = $All -or $Videos -or !$Screenshots
$recordImages = $All -or $Screenshots -or !$Videos
if ($recordVideo) {
    $encoder = (Get-Command -Name $FFmpeg -CommandType Application -ErrorAction Stop).Source
}
$root = Split-Path -Parent $PSScriptRoot
$wrapper = if ($env:OS -eq "Windows_NT") { "gradlew.bat" } else { "gradlew" }
$output = Join-Path $root "build/docking-preview"
$assets = Join-Path $root "website/static/img"
$stills = Join-Path $assets "stills"
$mode = if ($recordVideo) { "video" } else { "screenshots" }
$catalog = [System.IO.File]::ReadAllText((Join-Path $root "website/recordings.json")) | ConvertFrom-Json
$selected = $catalog.PSObject.Properties.Name | Where-Object { !$Scenario -or $_ -in $Scenario }
$finished = @()
Push-Location $root
try {
    foreach ($name in $selected) {
        Write-Host "Recording $name with the real pointer. Leave the mouse still. Press Escape to cancel."
        & (Join-Path $root $wrapper) -q :snapfx-demo:captureDockingPreview "-PmediaScenario=$name" "-PmediaMode=$mode"
        if ($LASTEXITCODE -ne 0) { throw "Capture failed for $name. No site assets copied." }
        $folder = if ($name -eq "Docking") { $output } else { Join-Path $output $name }
        $slug = $catalog.$name.slug
        if ($recordVideo) {
            $frames = Join-Path $folder "docking.mjpeg"
            $video = Join-Path $folder "docking.webm"
            & $encoder -hide_banner -loglevel error -y -f image2pipe -framerate 60 -c:v mjpeg -i $frames `
                -an -pix_fmt yuv420p -c:v libvpx-vp9 -b:v 0 -crf 16 -deadline good -cpu-used 3 -threads 4 $video
            if ($LASTEXITCODE -ne 0) { throw "VP9 encoding failed for $name." }
            $finished += @{ File = $video; Target = Join-Path $assets "$slug.webm" }
        }
        if ($recordImages) {
            $finished += @{ File = Join-Path $folder "before.png"; Target = Join-Path $stills "$slug.png" }
            $detail = $catalog.$name.detail
            $finished += @{ File = Join-Path $folder "$detail.png"; Target = Join-Path $stills "$slug-detail.png" }
        }
        Write-Host "Verified $name in $folder"
    }
    if (!$Preview) {
        foreach ($asset in $finished) {
            if (!(Test-Path -LiteralPath $asset.File -PathType Leaf)) { throw "Missing $($asset.File)" }
        }
        if ($recordImages) { New-Item -ItemType Directory -Force $stills | Out-Null }
        foreach ($asset in $finished) {
            Copy-Item -LiteralPath $asset.File -Destination $asset.Target
        }
    }
} finally {
    Pop-Location
}
