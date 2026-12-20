# From InfoNode to SnapFX

[InfoNode Docking Windows](https://sourceforge.net/projects/infonode/) uses Swing. Start with a representative workspace open in the old application. Capture the split positions, selected tabs, minimized tools and floating windows. Keep the original layout file for rollback.

## What you gain when diagnosing layout problems

InfoNode 1.6.1 writes a binary stream through `RootWindow.write`. With SnapFX you can open a [JSON snapshot](/format#read-a-snapshot) in a text editor and compare it with a working copy. If the wrong tab opens, look for `selectedIndex` and check the order of `children` in that group.

**Get the location of a bad value.** For a standalone graph with a tab group at its root, an out-of-range tab selection produces a `DockLayoutLoadException` whose `getLocation()` returns `$.root.selectedIndex`. Your support log can identify the field without including the user's document data.

**Keep the rest of the layout useful.** If an optional plug-in is missing, a panel factory can supply a [placeholder](/format#save-panel-state) for its tool. Users can still find the surrounding tabs and splits while you explain how to restore the missing tool.

## Identify views before rebuilding the layout

Find the `ViewMap`, `StringViewMap` or custom `ViewSerializer` supplied to `RootWindow`. Record what each entry opens. For example, two editor views can both use the SnapFX type key `editor` while the application tracks two different document paths. Keep unsaved changes in the document model.

| InfoNode 1.6.1 | SnapFX starting point |
| --- | --- |
| `RootWindow` | Build a workspace and set the root of its `DockGraph`. |
| `View` | Put a JavaFX control or [FXML view](/fxml) in a `DockNode`. A Swing component cannot be passed directly. |
| `SplitWindow` | Dock against an edge and [set ratios](/configuration) in child order. |
| `TabWindow` | Dock at `CENTER` and check the selected tab. Directly nested tab groups can flatten. |
| `WindowBar` | [Pin a tool](/sidebars) to the left or right. For a bottom console, try a normal bottom split. It stays visible when space is tight. |
| `FloatingWindow` | [Float a panel](/floating) and check bounds on the destination display. |

## Recreate an editor workspace

Run the [three-panel editor](/tutorial-first-layout). For an original horizontal split with Project on the left at 25%, call `workspace.setRootSplitRatios(0.25, 0.75)` after docking Project and check the return value. The right branch now contains Editor above Console. For a minimized Project tool, try `workspace.pinToSideBar(project, Side.LEFT)` with `javafx.geometry.Side`.

Restore maximized views in InfoNode before comparing layouts. SnapFX 1.0 does not provide in-place maximization of a docked group. In the [development build](/configuration#panel-actions-and-permissions), double-click a tab to expand the group and double-click again to restore it. Check top and bottom bars, group minimization and focus order separately.

## Start a new workspace file

SnapFX `loadLayout` expects SnapFX JSON. Rebuild the default layout in code and give the new file a distinct name.

Register a [node factory](/persistence), open two documents of the same type, move one to a floating window and restart. Verify both document identities, the selected tabs and the floating window position. Test the [close policy](/closing) with unsaved work before retiring the Swing application.
