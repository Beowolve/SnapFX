# Your first IDE layout

import Flow from '@site/src/components/Flow';



Build an editor with a console underneath and a project tree that spans the left edge. You can run this in the current repository or copy the example into your own application.

## Run it

From the SnapFX source checkout, run `./gradlew :snapfx-core:runDocsExample -Pexample=FirstLayout`.

In a [separate Gradle or Maven project](/1.0.0/getting-started), save the file below as `src/main/java/org/snapfx/documentation/examples/FirstLayout.java`. Run `./gradlew run` or launch the class with your JavaFX configuration.

```java
package org.snapfx.documentation.examples;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.TextArea;
import javafx.scene.control.TreeView;
import javafx.stage.Stage;
import org.snapfx.SnapFX;
import org.snapfx.model.DockNode;
import org.snapfx.model.DockPosition;

/** A three-panel editor with a project tree spanning the left edge. */
public class FirstLayout extends Application {
    SnapFX workspace;

    /** Builds and shows the editor.
     * @param stage the JavaFX primary stage
     */
    @Override
    public void start(Stage stage) {
        workspace = new SnapFX();
        DockNode editor = new DockNode("editor", new TextArea("Hello, SnapFX"), "Editor");
        DockNode console = new DockNode("console", new TextArea("Ready"), "Console");
        DockNode project = new DockNode("project", new TreeView<>(), "Project");

        workspace.getDockGraph().setRoot(editor);
        workspace.dock(console, editor, DockPosition.BOTTOM);
        workspace.dock(project, workspace.getDockGraph().getRoot(), DockPosition.LEFT);

        stage.setScene(new Scene(workspace.buildLayout(), 960, 600));
        workspace.initialize(stage);
        stage.show();
    }
}
```

[Download FirstLayout.java](/downloads/1.0.0/FirstLayout.java)

## Read the layout from the inside out

1. **Start with one leaf.** Editor becomes the root of the main graph. The name `editor` is the application's stable type key.
2. **Split the editor.** The console targets the editor's bottom edge. A vertical split becomes the new root.
3. **Target the whole group.** Read the root again before placing Project. Targeting Editor instead would leave Console spanning the full width.
4. **Attach the scene.** Build once, assign the scene, initialize with its owning stage and then show it. Work on the FX thread throughout.

<Flow story="tutorial-first-layout"/>

## Check the result

Type into Editor. Drag Console onto the center of Editor to form tabs, then drag it to the outer bottom edge. The editor should keep the text you typed. Relaunching this example resets the layout.

Next, [save the arrangement across launches](/1.0.0/persistence) or [embed it in an existing shell](/1.0.0/dashboard).
