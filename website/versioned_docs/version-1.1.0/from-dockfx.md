# From DockFX to SnapFX

If your application uses [RobertBColton/DockFX](https://github.com/RobertBColton/DockFX), start with one editor and a console. Keep their JavaFX controls and controllers. Remove the old docking wrappers before attaching the controls to SnapFX. A JavaFX node can only have one parent.

## What you gain for floating tools

**Align windows without writing move and resize handlers.** If you use floating palettes in DockFX, try [SnapFX snapping](/1.1.0/floating#control-snapping) in MainDemo. Enable Screen and Main Window, disable Floating Windows and set the distance to 12 pixels. Drag a palette near the editor frame, then near a second palette. It should snap to the frame while moving freely past the other palette.

**Restore a whole tool window in one operation.** Group Console and Tasks as tabs in a floating window, select Tasks and call `workspace.saveLayout()`. The [snapshot](/1.1.0/format) includes the tab selection, window bounds and always-on-top setting. Your application can use the same restore path for the main window and all floating groups.

## Replace the DockPane

[Install SnapFX](/1.1.0/getting-started) and open the [runnable editor example](/1.1.0/tutorial-first-layout). Replace imports of `org.dockfx.DockNode` with `org.snapfx.model.DockNode`. The two classes share a name but have different constructors.

| DockFX concept | SnapFX equivalent |
| --- | --- |
| `DockPane` in the scene | Keep a `SnapFX` instance and place `workspace.buildLayout()` in the scene. |
| Dockable content and title | Pass a stable type key, content and title to `DockNode`. |
| `DockPos.BOTTOM` relative to a sibling | Pass the target **before** `DockPosition.BOTTOM` to `workspace.dock`. |
| Docking at the outer edge | Target the current graph root. |
| Floating a tool | Call `workspace.floatNode(console)` after initialization. |
| Per-tool commands | Share one [panel action](/1.1.0/configuration#panel-actions-and-permissions) between the header and menu. Its label and disabled state follow the panel when it floats. |
| Single tool with a tab | Call `setAlwaysTabbed(true)` on the panel. Use AUTO title bars to avoid a second header. |

Use the following inside `start(Stage stage)`. Keep `workspace` as a field for later commands. Once the layout works, replace the two text areas with your own JavaFX controls.

```java
workspace = new SnapFX();
TextArea editorView = new TextArea();
TextArea consoleView = new TextArea();
DockNode editor = new DockNode("editor", editorView, "Editor");
DockNode console = new DockNode("console", consoleView, "Console");
workspace.getDockGraph().setRoot(editor);
workspace.dock(console, editor, DockPosition.BOTTOM);
stage.setScene(new Scene(workspace.buildLayout(), 960, 600));
workspace.initialize(stage);
stage.show();
```

## Check the target after a split

Add a Project tool on the left. Targeting `editor` leaves Console across the full width. Targeting `workspace.getDockGraph().getRoot()` makes Project span the full height. Try both in the [drop-zone diagram](/1.1.0/docking). Use `CENTER` for tabs.

If you used DockBar for a floating toolbar, decide whether it belongs in the application shell or needs a full dockable panel. Check toolbar sizing and keyboard traversal separately.

## Verify the switch

Float Console, return it as a tab and close it with unsaved editor text present. Confirm that your [close policy](/1.1.0/closing) protects the document. Save the new workspace to a separate file and [restore it on restart](/1.1.0/persistence). Keep any previous layout files for the old application.
