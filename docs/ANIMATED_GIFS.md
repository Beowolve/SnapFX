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

## Render the showcase

Use Windows with JDK 21, Segoe UI and FFmpeg with VP9 decoding, libx264 and AAC encoding. Run from the repository root. Rendering uses the committed WebMs and leaves the mouse alone.

```powershell
.\scripts\update-showcase.ps1 -Preview
.\scripts\update-showcase.ps1
npm.cmd --prefix website run build
```

Pass `-FFmpeg C:\Tools\ffmpeg.exe` if FFmpeg is outside PATH. Preview writes to `build/showcase-render`. Review `full.mp4` (1080p with music), `web.mp4` (720p silent) and `poster.png`. Without `-Preview`, the script also replaces the public assets and `website/showcase.json`. The release label comes from `snapfx.version` in the [editor POM](../examples/editor/pom.xml). The website tests check both MP4 titles and durations against the release metadata.

The Full HD edition uses **Window Seat** by default. Choose a [music master](music/README.md) with `-Music afterglow`, `-Music window-seat` or `-Music a-paper-sky`. For example, run `.\scripts\update-showcase.ps1 -Music afterglow -Preview` to audition another track without replacing the site assets. The homepage video stays silent.

Edit the [chapter list](../snapfx-demo/src/test/java/org/snapfx/demo/tools/ShowcaseFilm.java) to change captions, order or lengths. Keep cuts on the two-second grid. The renderer plays the 58-second masters at their original speed for the current cut. For a different runtime it adjusts the tempo while preserving pitch. Review musical cues after changing the timing. To refresh the underlying interactions first, use the recorder below with `-Scenario Docking,Tabs,Maximize,Snapping,Sidebars,Actions,Themes,Debug,Persistence` and review the new clips.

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
