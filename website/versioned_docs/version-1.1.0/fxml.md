# FXML panels and controllers



Load each panel with JavaFX's `FXMLLoader`. SnapFX docks the resulting root node. The application owns the controller and the data it displays.

[Download the FXML counter](/downloads/1.1.0/fxml.zip) after [checking the installation instructions](/1.1.0/getting-started). Extract the project and run `./gradlew run` or `.\gradlew.bat run`. Click **Increment** twice, close **Counter** and click **Restore counter**. Expect **Count: 2** in the newly loaded view.

## Open the controller package

Add `javafx.fxml` alongside `javafx.controls` in the OpenJFX Gradle plugin. Enable reflective access only for the package with the injected fields and handlers.

```java
module example {
    requires org.snapfx;
    requires javafx.fxml;
    exports example to javafx.graphics;
    opens example to javafx.fxml;
}
```

## Inject dependencies

Place `counter.fxml` at `src/main/resources/example/counter.fxml`, next to the compiled controller on the module path. The file names its controller with `fx:controller="example.CounterController"`. Create a loader for each panel on the JavaFX application thread. The controller factory passes the same application-owned integer property to each new controller.

```java
package example;

import javafx.beans.property.IntegerProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/** Binds one FXML view to the application-owned count. */
final class CounterController {
    private final IntegerProperty count;
    @FXML private Label value;

    CounterController(IntegerProperty count) {
        this.count = count;
    }

    @FXML
    private void initialize() {
        value.textProperty().bind(count.asString("Count: %d"));
    }

    @FXML
    private void increment() {
        count.set(count.get() + 1);
    }

    void dispose() {
        value.textProperty().unbind();
    }
}
```

[Download CounterController.java](/downloads/1.1.0/CounterController.java)

<details>
<summary>See the loader and both factories in CounterApp.createPanel</summary>

```java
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
```

[Download CounterApp.java](/downloads/1.1.0/CounterApp.java)

</details>

This factory handles one controller type. For more types, dispatch on the requested class. If you supply a controller instance with `setController`, omit `fx:controller`. Handle `IOException` at the loading boundary. A missing resource usually means the filename, case or resource directory differs from the lookup path.

## Restore a panel

Register `workspace.setNodeFactory(this::createPanel)` before calling `loadLayout`. The SnapFX factory receives the stable key `counter` and creates a fresh view. The JavaFX controller factory receives a Java class. [Layout JSON](/1.1.0/persistence) stores placement. Save the count separately if it must survive a process restart.

## Release bindings

| Operation | Controller lifetime |
| --- | --- |
| Hide and restore | Keep the existing instance and bindings. |
| Cancel a close request | Keep the instance. |
| Accept a close with REMOVE | Dispose bindings and subscriptions in `setOnCloseHandled` for each removed node. |
| Direct removal or replacement | Dispose application-owned resources explicitly when retiring the view. |

The counter unbinds its label when removed. The restore button only loads a snapshot after removal. If your application uses `Node.userData` for something else, store the controller reference in your own view model instead. See [close decisions](/1.1.0/closing) for cancellation and multiple panels.
