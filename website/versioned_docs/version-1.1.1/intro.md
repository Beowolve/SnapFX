# Choose your starting point

SnapFX turns JavaFX controls into movable panels. Users can rearrange a workspace without your application having to manage a window for every tool.

| I want to… | Start here |
| --- | --- |
| Try docking before writing code | [Demo gallery](/1.1.1/gallery) |
| Upgrade to 1.1.1 | [Check divider positions and existing layouts](/1.1.1/release-status#moving-from-110-to-111) |
| Customize tabs, buttons and application commands | [Panel settings](/1.1.1/configuration) |
| Use SnapFX in my own project | [Installation](/1.1.1/getting-started) |
| Compare SnapFX with my current docking library | [Feature comparison](/1.1.1/comparison) |
| Run a complete example from source | [First layout](/1.1.1/tutorial-first-layout) |
| Understand what owns each panel | [Core concepts](/1.1.1/user-guide) |
| Add one specific behavior | [Cookbook](/1.1.1/examples) |
| Look up a method or default | [API map](/1.1.1/api-reference) · [Settings](/1.1.1/configuration) |
| Diagnose an unexpected result | [Troubleshooting](/1.1.1/troubleshooting) |

## Quick start

After [installation](/1.1.1/getting-started), try this inside your JavaFX Application's `start(Stage stage)`. The task list goes to the right of the editor. Change RIGHT to CENTER and the two panels will share a tab group.

```java
SnapFX app = new SnapFX();
DockNode editor = app.dock(new TextArea(), "Editor");
app.dock(new ListView<>(), "Tasks",
    editor, DockPosition.RIGHT);

stage.setScene(new Scene(app.buildLayout(), 800, 480));
app.initialize(stage);
stage.show();
```

For imports, explicit tool keys and a full runnable application, follow [Your first IDE layout](/1.1.1/tutorial-first-layout).

## What ships where?

Use **snapfx-core** in your application. It contains the layout model, JavaFX views, interaction handling, built-in styles and persistence. **snapfx-demo** is an example host with a Settings panel and diagnostic tools. Its editor, file menu and AtlantaFX dependency are application choices.

Choose **Development** for the development branch or select a release in the version menu for its guides, downloads and JavaDoc. See the [migration guide](/1.1.1/release-status) when upgrading.
