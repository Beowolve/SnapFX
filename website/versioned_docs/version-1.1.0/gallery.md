# Demo gallery

import Walkthrough from '@site/src/components/Walkthrough';

[Download MainDemo](https://github.com/Beowolve/SnapFX/releases/tag/v1.1.0) for Windows, Linux or macOS. Extract the complete archive and launch the application inside it. From source with JDK 21 use `./gradlew :snapfx-demo:run`.

Some recordings predate the 1.1.0 header controls. See [settings and defaults](/1.1.0/configuration) for single tabs, Maximize and custom commands.

## Showcase

Follow a console from a split to a floating window and a pinned sidebar. Reorder tabs, expand a group, clear a locked console, change themes, inspect the layout tree and restore the workspace. The Full HD edition includes music and on-screen text.

<video controls playsInline preload="none" poster="/img/snapfx-showcase.png" aria-label="SnapFX showcase in Full HD with music" src={require('@site/../docs/images/snapfx-showcase.mp4').default} />

## Panel controls in 1.1.0

<Walkthrough name="Maximize" />

<Walkthrough name="Actions" />

[Configure button placement and panel commands](/1.1.0/configuration#panel-actions-and-permissions) · [Assign shortcuts](/1.1.0/shortcuts)

## Explore MainDemo

<Walkthrough name="Overview" />

The short clips below use focused workspaces. Pause at a drop target or open **View still** for a closer look.

## Rearrange the workspace

<Walkthrough name="Docking" />

Try a panel edge and then the outer workspace edge. Watch how much of the workspace is highlighted.

[Explore drop zones](/1.1.0/docking) · [Reorder tabs](/1.1.0/docking#reorder-tabs) · [Lock the layout](/1.1.0/docking#lock-the-layout)

## Keep a tool nearby

<Walkthrough name="Sidebars" />

[Compare sidebar modes](/1.1.0/sidebars) · [Cancel a close request](/1.1.0/closing#protect-unsaved-documents) · [Restore a saved layout](/1.1.0/persistence#try-two-sessions)

## Align windows and change themes

<Walkthrough name="Snapping" />

[Float and reattach](/1.1.0/floating#float-and-reattach) · [Choose snap targets](/1.1.0/floating#control-snapping) · [Switch themes](/1.1.0/themes#built-in-themes) · [Apply AtlantaFX](/1.1.0/themes#atlantafx-integration) · [Compare dividers](/1.1.0/splitters#verify-a-theme)

## Diagnose a drop

[Watch the inspector during a drag](/1.1.0/troubleshooting#inspect-a-running-graph) and compare the selected target with the resulting layout tree.
