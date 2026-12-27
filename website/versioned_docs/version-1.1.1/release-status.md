# Releases and migration

[Latest release and downloads](https://github.com/Beowolve/SnapFX/releases/tag/v1.1.1) · [Changelog](https://github.com/Beowolve/SnapFX/blob/v1.1.1/CHANGELOG.md)

## Switching docking libraries

[Compare docking features](/1.1.1/comparison) across SnapFX, DockFX, AnchorFX and InfoNode.

These guides walk through rebuilding a workspace in SnapFX 1.1.1. Save a separate JSON file and keep the original layout for rollback.

### DockFX

[Reuse your JavaFX controls](/1.1.1/from-dockfx), share commands between headers and menus and snap floating tools to selected edges. One snapshot restores multi-panel windows. Decide where to host floating toolbars.

### AnchorFX

[Review a group close request once](/1.1.1/from-anchorfx) and control maximization and sidebar moves per tool. Check restricted regions first. A SnapFX split cannot confine tools to a substation.

### InfoNode

[Rebuild Swing views in JavaFX](/1.1.1/from-infonode), expand a tab group in place and diagnose invalid layout fields by JSON path. Expansion is temporary. Sidebars support the left and right edges.

## Moving from 1.1.0 to 1.1.1

[Update to `org.snapfx:snapfx-core:1.1.1` from Maven Central](/1.1.1/getting-started). The public API and saved layout format are unchanged. See the [1.1.0 guides](https://snapfx.org/1.1.0/intro) and [JavaDoc](https://snapfx.org/api-versions/1.1.0/) for the previous release.

Open an existing layout and [set a divider position](/1.1.1/configuration#set-proportions) after the panels appear. The divider now moves in place. If you set a ratio in a window resize handler, check that you want to reapply it on every resize. To let users keep their own adjustments, set the initial ratio once.

## Moving from 1.0.0 to 1.1.0

Use Java 21 and JavaFX 21. When upgrading directly from 1.0.0 to 1.1.1, follow these steps as well. See the [1.0.0 guides](https://snapfx.org/1.0.0/intro) and [JavaDoc](https://snapfx.org/api-versions/1.0.0/).

1. Recompile and check exhaustive switches. `DockCloseButtonMode` adds `AUTO` and `NEVER`. `DockShortcutAction` adds `TOGGLE_ACTIVE_MAXIMIZED` and `MINIMIZE_ACTIVE_NODE`. Both [shortcuts](/1.1.1/shortcuts) start unbound.
2. Check [header placement](/1.1.1/configuration). Close and Float default to BOTH. Maximize defaults to AUTO. To omit the new button, use `setMaximizeButtonMode(DockMaximizeButtonMode.NEVER)`. To prevent expansion, use `setMaximizable(false)` on the panel.
3. Load a copy of a 1.0.0 layout. Missing [header fields](/1.1.1/format) keep the factory defaults. Recreate panel actions and minimize and maximize permissions in your factory. Check tabs, floating tools and both sidebars.
4. Maximize a group, save and reopen the workspace. Expect the full split tree. Keep the original file if you need to return to 1.0.0.

## Moving from 0.11.0 to 1.0.0

Recompile consumers of these three properties. Their JVM return types changed. Existing observation via `get()` and `addListener(...)` continues to work after recompilation.

| Property | How to update the state |
| --- | --- |
| `DockGraph.rootProperty()` | Call `setRoot(element)` to assign layout IDs and advance the revision. |
| `DockGraph.revisionProperty()` | Let graph operations advance it. Use your own invalidation signal for application state. |
| `DockDragService.currentDragProperty()` | Use the gesture lifecycle. The property becomes active after crossing the drag threshold. |

Use the read-only property types when storing references. The objects inside the properties are still live. For example, pointer movement can change a drag target without replacing its drag object.

## Moving from 0.10.0

1. Update the [SnapFX dependency](/1.1.1/getting-started) in your project to 1.1.1. Remove old manually added core JARs from its classpath.
2. Review [splitter styles](/1.1.1/splitters). The default affects docking dividers only. Choose NATIVE to inherit the active theme throughout.
3. Check custom tab CSS against the updated JavaFX theme rendering. Verify active tabs and the absence of an extra panel frame.
4. Back up representative layouts. Reopen them, move a panel to the edge of a two-panel split and verify both main and floating windows. Add another panel after moving one between windows.
5. Switch between internal themes and AtlantaFX if your application supports both.

## Compatibility policy

Pin the dependency version and review release notes on every upgrade. Public API compatibility applies from 1.0.0 onward.
