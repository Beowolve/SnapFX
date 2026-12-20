# Demo gallery

import Walkthrough from '@site/src/components/Walkthrough';

[Download MainDemo](https://github.com/Beowolve/SnapFX/releases/latest) for Windows, Linux or macOS. Extract the complete archive and launch the application inside it. From source with JDK 21 use `./gradlew :snapfx-demo:run`.

Some recordings predate the 1.1.0 header controls. See [settings and defaults](/configuration) for single tabs, Maximize and custom commands.

## Showcase

Watch the console move between panels, windows and the sidebar, then see theme switching and layout restoration. The 36-second video includes music and on-screen text.

<video controls playsInline preload="none" poster="/img/snapfx-showcase.png" aria-label="SnapFX showcase in Full HD with music" src={require('@site/../docs/images/snapfx-showcase.mp4').default} />

## Explore MainDemo

<Walkthrough name="Overview" />

The short clips below use focused workspaces. Pause at a drop target or open **View still** for a closer look.

## Rearrange the workspace

<Walkthrough name="Docking" />

Try a panel edge and then the outer workspace edge. Watch how much of the workspace is highlighted.

[Explore drop zones](/docking) · [Reorder tabs](/docking#reorder-tabs) · [Lock the layout](/docking#lock-the-layout)

## Keep a tool nearby

<Walkthrough name="Sidebars" />

[Compare sidebar modes](/sidebars) · [Cancel a close request](/closing#protect-unsaved-documents) · [Restore a saved layout](/persistence#try-two-sessions)

## Align windows and change themes

<Walkthrough name="Snapping" />

[Float and reattach](/floating#float-and-reattach) · [Choose snap targets](/floating#control-snapping) · [Switch themes](/themes#built-in-themes) · [Apply AtlantaFX](/themes#atlantafx-integration) · [Compare dividers](/splitters#verify-a-theme)

## Diagnose a drop

[Watch the inspector during a drag](/troubleshooting#inspect-a-running-graph) and compare the selected target with the resulting layout tree.
