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
