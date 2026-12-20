# Choose your starting point

SnapFX turns JavaFX controls into movable panels. Users can rearrange a workspace without your application having to manage a window for every tool.

| I want to… | Start here |
| --- | --- |
| Try docking before writing code | [Demo gallery](/gallery) |
| Upgrade to 1.1.0 | [Check existing layouts and shortcuts](/release-status#moving-from-100-to-110) |
| Customize tabs, buttons and application commands | [Panel settings](/configuration) |
| Use SnapFX in my own project | [Installation](/getting-started) |
| Compare SnapFX with my current docking library | [Benefits and trade-offs](/release-status#switching-docking-libraries) |
| Run a complete example from source | [First layout](/tutorial-first-layout) |
| Understand what owns each panel | [Core concepts](/user-guide) |
| Add one specific behavior | [Cookbook](/examples) |
| Look up a method or default | [API map](/api-reference) · [Settings](/configuration) |
| Diagnose an unexpected result | [Troubleshooting](/troubleshooting) |

## Quick start

After [installation](/getting-started), try this inside your JavaFX Application's `start(Stage stage)`. The task list goes to the right of the editor. Change RIGHT to CENTER and the two panels will share a tab group.

```java
SnapFX app = new SnapFX();
DockNode editor = app.dock(new TextArea(), "Editor");
app.dock(new ListView<>(), "Tasks",
    editor, DockPosition.RIGHT);

stage.setScene(new Scene(app.buildLayout(), 800, 480));
app.initialize(stage);
stage.show();
```

For imports, explicit tool keys and a full runnable application, follow [Your first IDE layout](/tutorial-first-layout).

## What ships where?

Use **snapfx-core** in your application. It contains the layout model, JavaFX views, interaction handling, built-in styles and persistence. **snapfx-demo** is an example host with a Settings panel and diagnostic tools. Its editor, file menu and AtlantaFX dependency are application choices.

Choose **Development** for the development branch or select a release in the version menu for its guides, downloads and JavaDoc. See the [migration guide](/release-status) when upgrading.
