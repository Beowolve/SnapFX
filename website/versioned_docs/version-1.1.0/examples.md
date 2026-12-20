# Cookbook

These recipes assume an initialized `SnapFX workspace` and run on the JavaFX Application Thread. Start with the [complete editor](/1.1.0/tutorial-first-layout) for a runnable shell.

## Add a document dynamically

```java
DockNode report = new DockNode("document", new TextArea(), "Report");
workspace.dock(report, editor, DockPosition.CENTER);
```

Keep the returned or created DockNode in a map keyed by your own document ID if each document should open only once. Register a factory for `document` before restoring a session. The title alone cannot distinguish files in different directories.

## Pair an icon with a tool

```java
Image icon = new Image(Objects.requireNonNull(
    getClass().getResourceAsStream("/icons/project.png")));
project.setIcon(icon);
project.setCloseable(false);
```

Supply the PNG in `src/main/resources/icons`. Check light and dark contrast. Set the icon again when creating the node in your restore factory.

## Show two tools as tabs

```java
workspace.dock(new ListView<>(), "Tasks", console, DockPosition.CENTER);
```

Target Console for a local group. To put the same tool below the whole workspace, use the graph root with BOTTOM. [Compare targets](/1.1.0/docking).

## Reset a workspace

```java
String defaults = workspace.saveLayout();
```

Capture this immediately after constructing defaults and **before** reading the user's file. Store it in the application. When a user requests Reset, confirm any unsaved changes and call the following on the FX thread.

```java
try {
    workspace.loadLayout(defaults);
} catch (DockLayoutLoadException failure) {
    new Alert(Alert.AlertType.ERROR, failure.toDisplayMessage()).show();
}
```

Keep the user's last file until the reset succeeds. Refresh application references after loading. A factory can create new controls.

## Put tools in a sidebar

```java
workspace.pinToSideBar(project, Side.RIGHT);
workspace.pinOpenSideBar(Side.RIGHT);
```

[Collapse or restore](/1.1.0/sidebars) · [Confirm before closing](/1.1.0/closing#protect-unsaved-documents) · [Change a shortcut](/1.1.0/shortcuts) · [Embed in a BorderPane](/1.1.0/dashboard)
