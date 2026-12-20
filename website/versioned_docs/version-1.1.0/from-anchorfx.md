# From AnchorFX to SnapFX

Start by identifying the stations in your [AnchorFX application](https://github.com/alexbodogit/AnchorFX). A single station with several tools maps naturally to one SnapFX workspace. Check any `DockSubStation` boundaries before moving the controls.

## What you gain when closing a group

AnchorFX's `closeableProperty()` lets you disable closing for an individual tool. SnapFX offers the same control through `setCloseable(false)` and lets you [decide at close time](/1.1.0/closing#protect-unsaved-documents) based on every panel in the request.

For example, put two editors in a floating window and edit just one document. When the user closes the window, `setOnCloseRequest` lets your application inspect `request.nodes()`, prompt once and cancel the entire close. Use `setOnCloseHandled` to release resources only after removal succeeds.

For reusable tools, choose `HIDE` and build a [Window menu](/1.1.0/closing#offer-a-window-menu) from `getHiddenNodes()`. Restoring a hidden search panel brings back the same controls, including the current query, for the rest of that session.

## Map the station and its panels

| AnchorFX | SnapFX |
| --- | --- |
| `AnchorageSystem.createStation()` | Create `new SnapFX()` and use `buildLayout()` for the workspace view. |
| `AnchorageSystem.createDock(title, panel)` | Create `new DockNode("editor", panel, title)` using an application type key. |
| First dock at the station center | Set the first panel as the graph root. |
| Per-tool maximization | Use `setMaximizable(false)` to prevent expansion. One restricted panel blocks expansion of its entire tab group. |
| Dock at another panel's center | Call `workspace.dock(tool, editor, DockPosition.CENTER)` to create tabs. |
| `DockNodeCreationListener` | Pass the newly created node to the controller explicitly. Reconnect it whenever a factory creates a replacement. |

## Rebuild a proportional split

In the [first layout example](/1.1.0/tutorial-first-layout), replace the initial graph operations with the following code. Keep the example's scene setup and stage initialization. Here Project occupies the left quarter and Editor fills the rest.

```java
workspace.getDockGraph().setRoot(editor);
workspace.dock(project, editor, DockPosition.LEFT);
if (!workspace.setRootSplitRatios(0.25, 0.75)) {
    throw new IllegalStateException("Expected a two-panel root split");
}
workspace.dock(console, editor, DockPosition.CENTER);
```

SnapFX takes one ratio per child in visual order. Apply the ratios after creating the split. [Minimum sizes](/1.1.0/configuration) can affect the visible divider position. Resize the stage and check that switching between Editor and Console preserves Project's position.

## Check restricted regions

An AnchorFX substation can confine its tools to that station. A SnapFX split or tab group defines layout only. A user can still drag a tool out of the group. Disabling floating alone leaves in-window moves available.

For a tool that must stay in the workspace, combine `setFloatable(false)` and `setMinimizable(false)` to block interactive detachment and sidebar moves. Test a drag to a neighboring split separately. A fixed station boundary remains an application requirement.

If a boundary is mandatory, keep fixed controls outside the docking area and test dragging across each boundary before replacing the old station. Record any remaining restrictions as application requirements. For a tool that only needs to stay available after closing, use [hide and restore](/1.1.0/closing).

Keep the old settings intact. Register a [panel factory](/1.1.0/persistence) and save a new SnapFX layout after checking each station.
