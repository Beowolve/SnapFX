# Releases and migration

[Latest release and downloads](https://github.com/Beowolve/SnapFX/releases/latest) · [Changelog](https://github.com/Beowolve/SnapFX/blob/main/CHANGELOG.md)

## 0.11.0 preview

This guide uses the v0.11.0 preview coordinates. Install it [from the tag](/getting-started). Maven Central publication is planned for the first stable release. The website and [JavaDoc](https://snapfx.org/api/) follow main, so a development suffix can appear in the API title.

## Moving from 0.11.0 to the development build

Recompile consumers of these three properties. Their JVM return types changed. Existing observation via `get()` and `addListener(...)` continues to work after recompilation.

| Property | How to update the state |
| --- | --- |
| `DockGraph.rootProperty()` | Call `setRoot(element)` to assign layout IDs and advance the revision. |
| `DockGraph.revisionProperty()` | Let graph operations advance it. Use your own invalidation signal for application state. |
| `DockDragService.currentDragProperty()` | Use the gesture lifecycle. The property becomes active after crossing the drag threshold. |

Use the read-only property types when storing references. The objects inside the properties are still live. For example, pointer movement can change a drag target without replacing its drag object.

## Moving from 0.10.0

1. Install the new tag and update the version in the consuming project. Remove old manually added core JARs from its classpath.
2. Review [splitter styles](/splitters). The default affects docking dividers only. Choose NATIVE to inherit the active theme throughout.
3. Check custom tab CSS against the updated JavaFX theme rendering. Verify active tabs and the absence of an extra panel frame.
4. Back up representative layouts. Reopen them, move a panel to the edge of a two-panel split and verify both main and floating windows. Add another panel after moving one between windows.
5. Switch between internal themes and AtlantaFX if your application supports both.

## Before 1.0

The preview API can still change. Pin a tag for reproducible builds and review release notes on every upgrade. Stable publication requires the API review, release rehearsal and [documentation checks](https://github.com/Beowolve/SnapFX/blob/main/RELEASING.md).
