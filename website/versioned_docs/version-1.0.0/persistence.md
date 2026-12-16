# Restore a workspace

import Walkthrough from '@site/src/components/Walkthrough';

import Flow from '@site/src/components/Flow';



Keep layout state separate from document data. A saved split ratio describes where an editor sits. Your application still owns the file, edits and unsaved changes.

## Try two sessions

Save a layout with `saveLayout()` and restore it with `loadLayout(json)`. Register your factory with `setNodeFactory` first.

<Walkthrough name="Persistence" />

The clip uses an in-memory snapshot. To keep the layout across launches, follow the file-based exercise below.

From the `v1.0.0` checkout run `./gradlew :snapfx-core:runDocsExample -Pexample=Workspace`. Move Console to the right, close the application normally and repeat the command. Expect the new position and an empty editor. The example uses `.snapfx-example.json` in your home directory.

```java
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
```

[Download Workspace.java](/downloads/1.0.0/Workspace.java)

## Register panels with setNodeFactory

<Flow story="persistence"/>

Use the first DockNode constructor argument as a durable type key. Each factory invocation should return a fresh panel. Two editors can share a type key while their framework layout IDs differ. Reconnect documents using application data, never a translated title or the generated layout ID.

Register the factory before loading. A missing type needs an explicit compatibility policy. Map old keys to a replacement when you rename tools. Test imports of older workspaces before releasing a migration.

## Handle failures

- A missing file means first launch. Create defaults before attempting a restore.
- A malformed snapshot can raise [DockLayoutLoadException](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/persistence/DockLayoutLoadException.html) with a location and `toDisplayMessage()`. Keep the file for diagnosis and offer an explicit reset.
- On a read error, explain how to choose another file. This example suppresses automatic writes after a failed restore.
- The example uses small local files and a temporary replacement. For slow storage, do file I/O off the FX thread. Pass the JSON string back to the FX thread for `loadLayout`. Capture `saveLayout()` on the FX thread before scheduling writes and wait for pending writes at shutdown.

See the [snapshot format](/1.0.0/format), [reset recipe](/1.0.0/examples#reset-a-workspace) and [DockNodeFactory](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/persistence/DockNodeFactory.html).

**JavaDoc** · [setNodeFactory](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/SnapFX.html#setNodeFactory%28org.snapfx.persistence.DockNodeFactory%29) · [saveLayout](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/SnapFX.html#saveLayout%28%29) · [loadLayout](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/SnapFX.html#loadLayout%28java.lang.String%29)
