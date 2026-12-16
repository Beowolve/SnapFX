param([string]$FFmpeg = "ffmpeg")

& (Join-Path $PSScriptRoot "update-docs-media.ps1") -Scenario Docking -Preview -FFmpeg $FFmpeg
