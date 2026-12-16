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
