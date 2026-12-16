package example;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;
import org.snapfx.SnapFX;
import org.snapfx.model.DockPosition;

/** Minimal editor with a dockable output panel. */
public final class Editor extends Application {
    /** Creates the workspace on the JavaFX application thread.
     * @param stage the main window
     */
    @Override
    public void start(Stage stage) {
        var workspace = new SnapFX();
        var editor = workspace.dock(new TextArea("Hello, SnapFX"), "Editor");
        workspace.dock(new TextArea("Ready"), "Console", editor, DockPosition.BOTTOM);
        stage.setScene(new Scene(workspace.buildLayout(), 900, 560));
        workspace.initialize(stage);
        stage.show();

        if ("1".equals(System.getenv("SNAPFX_SMOKE"))) {
            if (editor.getParent() == null || !stage.isShowing()) {
                throw new IllegalStateException("Expected a visible split workspace");
            }
            System.out.println("Verified editor workspace");
            stage.close();
        }
    }
}
