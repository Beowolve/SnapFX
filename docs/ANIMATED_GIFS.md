# SnapFX Animated GIF Showcase

This page collects animated GIFs that demonstrate key SnapFX interactions.
Update this file whenever new feature-focused GIFs are added to `docs/images/`.

## Main Demo Overview

![Main Demo Animated Preview](images/main-demo.gif)

## Feature GIFs

### Drag and Drop

Shows drag-and-drop interactions across the main layout.

![SnapFX Drag and Drop](images/SnapFX-DragDrop.gif)

### Side Bars

Shows side-bar workflows including docking to/from side bars.

![SnapFX Side Bars](images/SnapFX-SideBars.gif)

### Snapping and Themes

Shows floating-window snapping behavior and theme switching.

![SnapFX Snapping and Themes](images/SnapFX-Snapping-Themes.gif)

## Maintenance Notes

- Keep GIF filenames descriptive and stable once linked.
- Prefer focused, short recordings per feature area.
- Re-run preview generation tasks when `MainDemo` visuals change.

## Generate website media

Use an interactive desktop with room for a 1280 × 720 window and JDK 21. Video encoding requires FFmpeg with libvpx-vp9 on PATH or an explicit `-FFmpeg` path. **Leave the mouse still during recording.** JavaFX moves the real pointer. Press Escape to cancel.

```powershell
.\scripts\update-docs-media.ps1 -Scenario Docking,Tabs -Preview
.\scripts\update-docs-media.ps1 -Scenario Sidebars
.\scripts\update-docs-media.ps1 -Screenshots
.\scripts\update-docs-media.ps1 -Videos
.\scripts\update-docs-media.ps1 -All
```

Choose names from [the recording catalog](../website/recordings.json). Each entry maps a scenario to a WebM, a clean poster and a detail frame. A scenario alone refreshes both formats. Without a scenario filter the selected formats cover the entire catalog.

With `-Preview`, inspect `build/docking-preview/docking.webm` and the PNGs for Docking, or the corresponding scenario subdirectory for other clips. Without it, the script copies the requested files to `website/static/img` after all selected scenarios pass. Review the guides at normal playback speed and run `npm --prefix website run build` before committing.

The recorder advances one sample per JavaFX pulse and encodes at 60 fps. Capture can take longer than playback. Refresh affected scenarios when visuals change. Release builds use the checked-in assets. The GIFs above and the README preview have separate workflows.
