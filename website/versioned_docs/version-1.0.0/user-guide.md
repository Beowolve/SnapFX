# Core concepts

import Flow from '@site/src/components/Flow';

A workspace is a tree of layout decisions. JavaFX renders that tree. Your application creates the controls and decides what their data means.

## What owns what?

<Flow story="user-guide"/>

| Object | Responsibility | Use it to… |
| --- | --- | --- |
| [SnapFX](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/SnapFX.html) | Coordinate the main stage, floating windows and policies | Dock controls, apply a theme, close a tool or save a session |
| [DockGraph](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/model/DockGraph.html) | Represent one layout and its structure | Inspect a root or target a whole group |
| [DockNode](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/model/DockNode.html) | Wrap a control with a title, icon and identity | Refer to a tool across moves |
| [DockSplitPane](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/model/DockSplitPane.html) | Arrange siblings on an axis | Allocate space between tools |
| [DockTabPane](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/model/DockTabPane.html) | Share a region among tabs | Keep several editors in one space |

Use the facade for operations involving windows, hidden tools or lifecycle policies. A graph belongs to one layout. Editing only the main graph cannot describe a complete multi-window session.

## Two forms of identity

```java
DockNode editor = new DockNode("editor", new TextArea(), "Report.java");
workspace.getDockGraph().setRoot(editor);
String type = editor.getDockNodeId();
String instance = editor.getId();
```

The type is the key used by the restore factory. The framework assigns the instance ID when adding the node. Two copies of the same editor type must have independent controls. Keep the document path or domain ID in your own model. Avoid the auto-generated type shortcut when you need predictable restoration.

## Lifecycle and threading

1. Construct the workspace and your controls on the JavaFX Application Thread, normally inside `Application.start`.
2. Build the initial graph, call `buildLayout()` once and put the result in a scene.
3. Set the scene on the primary stage. Call `initialize(stage)` before showing it. This connects window behavior, shortcut handling and styling.
4. Update the model through the facade. Keep references to tools, not rendered headers or divider controls. A split can disappear when its last sibling moves.
5. On shutdown, capture the layout before disposing the windows. Release application-owned subscriptions and resources when a tool is permanently removed.

Do expensive loading in the background. Dispatch UI changes with `Platform.runLater`. Observe the [binding rules](/1.0.0/localization#thread-safety) for localization properties.

## Choose a workflow

To count tools of a given type in the main graph and sidebars, use `getDockNodeCount("editor")`. Inspect floating graphs separately. The low-level `undock(node)` removes a tool from the main graph. For a Window menu that can reopen tools, prefer [hide and restore](/1.0.0/closing).

[Compose splits and tabs](/1.0.0/docking) · [Float a tool](/1.0.0/floating) · [Pin a sidebar](/1.0.0/sidebars) · [Save a workspace](/1.0.0/persistence) · [Understand the rendering path](/1.0.0/architecture)

**JavaDoc** · [buildLayout](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/SnapFX.html#buildLayout%28%29) · [initialize](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/SnapFX.html#initialize%28javafx.stage.Stage%29) · [getDockGraph](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/SnapFX.html#getDockGraph%28%29)
