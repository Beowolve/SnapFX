package example;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;
import javafx.application.Application;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import org.snapfx.SnapFX;
import org.snapfx.close.DockCloseBehavior;
import org.snapfx.model.DockNode;
import org.snapfx.persistence.DockLayoutLoadException;

/** Single-tool workspace demonstrating controller lifetime across close and reload. */
public final class CounterApp extends Application {
    private final IntegerProperty count = new SimpleIntegerProperty();
    private final SnapFX workspace = new SnapFX();
    private String snapshot;

    /** Opens the counter and provides a way to restore it after closing.
     * @param stage the main window
     */
    @Override
    public void start(Stage stage) {
        workspace.setNodeFactory(this::createPanel);
        workspace.setDefaultCloseBehavior(DockCloseBehavior.REMOVE);
        workspace.setOnCloseHandled(result -> {
            if (result.appliedBehavior() == DockCloseBehavior.REMOVE) {
                result.request().nodes().forEach(this::dispose);
            }
        });
        DockNode panel = createPanel("counter");
        workspace.getDockGraph().setRoot(panel);
        var restore = new Button("Restore counter");
        restore.setOnAction(event -> restoreCounter());
        var root = new BorderPane(workspace.buildLayout());
        root.setTop(new ToolBar(restore));
        stage.setScene(new Scene(root, 640, 400));
        workspace.initialize(stage);
        stage.show();
        snapshot = workspace.saveLayout();
        if ("1".equals(System.getenv("SNAPFX_SMOKE"))) {
            verifyLifecycle(panel, restore);
            stage.close();
        }
    }

    private DockNode createPanel(String key) {
        if (!"counter".equals(key)) throw new IllegalArgumentException("Unknown tool " + key);
        var loader = new FXMLLoader(Objects.requireNonNull(getClass().getResource("counter.fxml")));
        loader.setControllerFactory(type -> type.cast(new CounterController(count)));
        try {
            Parent view = loader.load();
            view.setUserData(loader.getController());
            return new DockNode(key, view, "Counter");
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private void dispose(DockNode node) {
        ((CounterController) node.getContent().getUserData()).dispose();
    }

    private void restoreCounter() {
        if (workspace.getDockNodeCount("counter") != 0) return;
        try {
            workspace.loadLayout(snapshot);
        } catch (DockLayoutLoadException error) {
            throw new IllegalStateException("Cannot restore counter", error);
        }
    }

    private void verifyLifecycle(DockNode panel, Button restore) {
        var label = (Label) panel.getContent().lookup("#value");
        ((Button) panel.getContent().lookup(".button")).fire();
        workspace.hide(panel);
        workspace.restore(panel);
        if (!label.textProperty().isBound() || !"Count: 1".equals(label.getText())) {
            throw new IllegalStateException("Hiding should retain the controller");
        }
        workspace.close(panel);
        if (label.textProperty().isBound()) throw new IllegalStateException("Controller still bound");
        restore.fire();
        var restored = (DockNode) workspace.getDockGraph().getRoot();
        if (restored.getContent().getUserData() == panel.getContent().getUserData() ||
            !"Count: 1".equals(((Label) restored.getContent().lookup("#value")).getText())) {
            throw new IllegalStateException("Expected a new controller with the original count");
        }
        System.out.println("Verified FXML lifecycle");
    }
}
