# Releases and migration

[Latest release and downloads](https://github.com/Beowolve/SnapFX/releases/latest) · [Changelog](https://github.com/Beowolve/SnapFX/blob/main/CHANGELOG.md)

## Switching docking libraries

| Coming from | What SnapFX handles for you | What to check before switching |
| --- | --- | --- |
| [DockFX](/from-dockfx) | Align floating tools to selected window edges and restore multi-panel windows from one snapshot. | Decide where floating toolbars belong. |
| [AnchorFX](/from-anchorfx) | Apply one close policy to a group of editors and restore hidden tools with their state intact. | Check whether your tools depend on substation boundaries. |
| [InfoNode](/from-infonode) | Inspect saved layouts as JSON and locate invalid fields when a layout fails to load. | Plan JavaFX replacements for Swing views and check top and bottom window bars. |

These guides cover rebuilding a workspace with SnapFX 1.0. They assume you keep the original layout files for the previous application.

## SnapFX 1.0.0

[Install `org.snapfx:snapfx-core:1.0.0` from Maven Central](/getting-started). Select **1.0.0 (stable)** in the version menu for the [release guides](https://snapfx.org/1.0.0/intro) and [matching JavaDoc](https://snapfx.org/api-versions/1.0.0/). **Development** follows the development branch.

## Moving from 0.11.0 to 1.0.0

Recompile consumers of these three properties. Their JVM return types changed. Existing observation via `get()` and `addListener(...)` continues to work after recompilation.

| Property | How to update the state |
| --- | --- |
| `DockGraph.rootProperty()` | Call `setRoot(element)` to assign layout IDs and advance the revision. |
| `DockGraph.revisionProperty()` | Let graph operations advance it. Use your own invalidation signal for application state. |
| `DockDragService.currentDragProperty()` | Use the gesture lifecycle. The property becomes active after crossing the drag threshold. |

Use the read-only property types when storing references. The objects inside the properties are still live. For example, pointer movement can change a drag target without replacing its drag object.

## Moving from 0.10.0

1. Update the [SnapFX dependency](/getting-started) in your project to 1.0.0. Remove old manually added core JARs from its classpath.
2. Review [splitter styles](/splitters). The default affects docking dividers only. Choose NATIVE to inherit the active theme throughout.
3. Check custom tab CSS against the updated JavaFX theme rendering. Verify active tabs and the absence of an extra panel frame.
4. Back up representative layouts. Reopen them, move a panel to the edge of a two-panel split and verify both main and floating windows. Add another panel after moving one between windows.
5. Switch between internal themes and AtlantaFX if your application supports both.

## Compatibility policy

Pin the dependency version and review release notes on every upgrade. Public API compatibility applies from 1.0.0 onward.
