package org.snapfx.documentation.examples;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;
import org.snapfx.SnapFX;
import org.snapfx.model.DockNode;
import org.snapfx.model.DockPosition;
import org.snapfx.persistence.DockLayoutLoadException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Restores a workspace without overwriting an unreadable layout. */
public class Workspace extends Application {
    SnapFX workspace;
    Path file = Path.of(System.getProperty("user.home"), ".snapfx-example.json");
    private boolean writable;

    private DockNode createPanel(String type) {
        return switch (type) {
            case "editor" -> new DockNode(type, new TextArea(), "Editor");
            case "console" -> new DockNode(type, new TextArea(), "Console");
            default -> null;
        };
    }

    /** Opens a default layout, then attempts to restore the previous session.
     * @param stage the JavaFX primary stage
     */
    @Override
    public void start(Stage stage) {
        workspace = new SnapFX();
        workspace.setNodeFactory(this::createPanel);
        DockNode editor = createPanel("editor");
        workspace.getDockGraph().setRoot(editor);
        workspace.dock(createPanel("console"), editor, DockPosition.BOTTOM);
        stage.setScene(new Scene(workspace.buildLayout(), 900, 560));
        workspace.initialize(stage);
        stage.show();
        try {
            if (!Files.notExists(file)) {
                workspace.loadLayout(Files.readString(file));
            }
            writable = true;
        } catch (IOException | DockLayoutLoadException failure) {
            stage.setTitle("Cannot restore layout — saving disabled");
            System.err.println(failure.getMessage());
        }
    }

    /** Saves the layout on normal application shutdown.
     * @throws IOException if the file cannot be written or replaced
     */
    @Override
    public void stop() throws IOException {
        if (writable) {
            Path next = Files.createTempFile(file.getParent(), "workspace", ".tmp");
            try {
                Files.writeString(next, workspace.saveLayout());
                Files.move(next, file, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(next);
            }
        }
    }
}
