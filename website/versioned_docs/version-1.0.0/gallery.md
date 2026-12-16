# Demo gallery

import Walkthrough from '@site/src/components/Walkthrough';

[Download MainDemo](https://github.com/Beowolve/SnapFX/releases/tag/v1.0.0) for Windows, Linux or macOS. Extract the complete archive and launch the application inside it. From source with JDK 21 use `./gradlew :snapfx-demo:run`.

## Showcase

Watch the console move between panels, windows and the sidebar, then see theme switching and layout restoration. The 36-second video includes music and on-screen text.

<video controls playsInline preload="none" poster="/img/snapfx-showcase.png" aria-label="SnapFX showcase in Full HD with music" src={require('@site/../docs/images/snapfx-showcase.mp4').default} />

## Explore MainDemo

<Walkthrough name="Overview" />

The short clips below use focused workspaces. Pause at a drop target or open **View still** for a closer look.

## Rearrange the workspace

<Walkthrough name="Docking" />

Try a panel edge and then the outer workspace edge. Watch how much of the workspace is highlighted.

[Explore drop zones](/1.0.0/docking) · [Reorder tabs](/1.0.0/docking#reorder-tabs) · [Lock the layout](/1.0.0/docking#lock-the-layout)

## Keep a tool nearby

<Walkthrough name="Sidebars" />

[Compare sidebar modes](/1.0.0/sidebars) · [Cancel a close request](/1.0.0/closing#protect-unsaved-documents) · [Restore a saved layout](/1.0.0/persistence#try-two-sessions)

## Align windows and change themes

<Walkthrough name="Snapping" />

[Float and reattach](/1.0.0/floating#float-and-reattach) · [Choose snap targets](/1.0.0/floating#control-snapping) · [Switch themes](/1.0.0/themes#built-in-themes) · [Apply AtlantaFX](/1.0.0/themes#atlantafx-integration) · [Compare dividers](/1.0.0/splitters#verify-a-theme)

## Diagnose a drop

[Watch the inspector during a drag](/1.0.0/troubleshooting#inspect-a-running-graph) and compare the selected target with the resulting layout tree.
