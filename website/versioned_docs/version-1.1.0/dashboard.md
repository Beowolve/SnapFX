# Build a dashboard



An operations dashboard often has fixed navigation and movable content. Keep a toolbar outside SnapFX so users cannot drag it out of the application shell.

## Run the dashboard

From the current source checkout run `./gradlew :snapfx-core:runDocsExample -Pexample=Dashboard`. In a separate [JavaFX project](/1.1.0/getting-started), use the same source package as FirstLayout and change the launch class to Dashboard.

```java
package org.snapfx.documentation.examples;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import org.snapfx.SnapFX;
import org.snapfx.model.DockNode;
import org.snapfx.model.DockPosition;

/** A dashboard inside an existing application shell. */
public class Dashboard extends Application {
    SnapFX workspace;

    /** Opens the dashboard in presentation mode.
     * @param stage the JavaFX primary stage
     */
    @Override
    public void start(Stage stage) {
        workspace = new SnapFX();
        BorderPane shell = new BorderPane();
        shell.setTop(new ToolBar(new Label("Operations")));
        DockNode summary = workspace.dock(new Label("12 services online"), "Status");
        ListView<String> events = new ListView<>();
        events.getItems().addAll("Build passed", "Deployment complete");
        workspace.dock(events, "Events", summary, DockPosition.RIGHT);
        workspace.setLocked(true);

        shell.setCenter(workspace.buildLayout());
        stage.setScene(new Scene(shell, 800, 480));
        workspace.initialize(stage);
        stage.show();
    }
}
```

[Download Dashboard.java](/downloads/1.1.0/Dashboard.java)

## Integrate an existing application

1. Keep your application-owned `Stage`, `Scene` and outer `BorderPane`. Move only the central tools into the docking graph. Detach controls from their old containers before reusing them.
2. Give the graph its first panel. Target that returned DockNode when adding the list to its right.
3. Insert `workspace.buildLayout()` in the center. If the scene is already installed on the stage, initialize the workspace directly after insertion.
4. Unlock with `workspace.setLocked(false)`. Move Events below Status. The toolbar should stay fixed. Enable the lock again for presentation mode.

Use [stability across sessions](/1.1.0/persistence) when operators should keep their own arrangements. Switch to explicit DockNode keys before saving.
