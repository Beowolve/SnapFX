package org.snapfx.documentation.examples;

import javafx.application.Platform;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.snapfx.model.DockNode;
import org.snapfx.model.DockSplitPane;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentationExamplesTest {
    @BeforeAll
    static void startToolkit() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyRunning) {
            // The test suite shares a single JavaFX toolkit.
        }
        Platform.setImplicitExit(false);
    }

    @Test
    void editorIncludesAllThreePanels() throws Exception {
        onFxThread(() -> {
            Stage stage = new Stage();
            try {
                FirstLayout app = new FirstLayout();
                app.start(stage);
                assertTrue(stage.isShowing());
                assertInstanceOf(DockSplitPane.class, app.workspace.getDockGraph().getRoot());
                String layout = app.workspace.saveLayout();
                for (String id : new String[]{"editor", "console", "project"}) {
                    assertTrue(layout.contains("\"" + id + "\""));
                }
            } finally {
                stage.close();
            }
            return null;
        });
    }

    @Test
    void dashboardRetainsShellAndLocksLayout() throws Exception {
        onFxThread(() -> {
            Stage stage = new Stage();
            try {
                Dashboard app = new Dashboard();
                app.start(stage);
                assertInstanceOf(BorderPane.class, stage.getScene().getRoot());
                assertTrue(app.workspace.isLocked());
                assertInstanceOf(DockSplitPane.class, app.workspace.getDockGraph().getRoot());
            } finally {
                stage.close();
            }
            return null;
        });
    }

    @Test
    void restoresChangedLayoutAndPreservesInvalidFile(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("layout.json");
        onFxThread(() -> {
            openSession(file, true, false);
            openSession(file, false, false);
            Files.writeString(file, "{broken");
            openSession(file, false, true);
            assertEquals("{broken", Files.readString(file));
            return null;
        });
    }

    private void openSession(Path file, boolean changeLayout, boolean expectFailure) throws Exception {
        Stage stage = new Stage();
        try {
            Workspace app = new Workspace();
            app.file = file;
            app.start(stage);
            boolean failed = stage.getTitle() != null && stage.getTitle().contains("saving disabled");
            assertEquals(expectFailure, failed);
            if (changeLayout) {
                app.workspace.getDockGraph().setRoot(new DockNode(
                    "editor", new TextArea(), "Editor"));
            } else if (!expectFailure) {
                assertInstanceOf(DockNode.class, app.workspace.getDockGraph().getRoot());
            }
            app.stop();
        } finally {
            stage.close();
        }
    }

    private void onFxThread(Callable<Void> action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(action);
        Platform.runLater(task);
        task.get(20, TimeUnit.SECONDS);
    }
}
