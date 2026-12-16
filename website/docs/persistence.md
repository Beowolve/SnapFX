# Restore a workspace

import Walkthrough from '@site/src/components/Walkthrough';

import Flow from '@site/src/components/Flow';

import Example from '@site/src/components/Example';

Keep layout state separate from document data. A saved split ratio describes where an editor sits. Your application still owns the file, edits and unsaved changes.

## Try two sessions

Save a layout with `saveLayout()` and restore it with `loadLayout(json)`. Register your factory with `setNodeFactory` first.

<Walkthrough name="Persistence" />

The clip uses an in-memory snapshot. To keep the layout across launches, follow the file-based exercise below.

From the current checkout run `./gradlew :snapfx-core:runDocsExample -Pexample=Workspace`. Move Console to the right, close the application normally and repeat the command. Expect the new position and an empty editor. The example uses `.snapfx-example.json` in your home directory.

<Example name="Workspace"/>

## Register panels with setNodeFactory

<Flow story="persistence"/>

Use the first DockNode constructor argument as a durable type key. Each factory invocation should return a fresh panel. Two editors can share a type key while their framework layout IDs differ. Reconnect documents using application data, never a translated title or the generated layout ID.

Register the factory before loading. A missing type needs an explicit compatibility policy. Map old keys to a replacement when you rename tools. Test imports of older workspaces before releasing a migration.

## Handle failures

- A missing file means first launch. Create defaults before attempting a restore.
- A malformed snapshot can raise [DockLayoutLoadException](https://snapfx.org/api/org.snapfx/org/snapfx/persistence/DockLayoutLoadException.html) with a location and `toDisplayMessage()`. Keep the file for diagnosis and offer an explicit reset.
- On a read error, explain how to choose another file. This example suppresses automatic writes after a failed restore.
- The example uses small local files and a temporary replacement. For slow storage, do file I/O off the FX thread. Pass the JSON string back to the FX thread for `loadLayout`. Capture `saveLayout()` on the FX thread before scheduling writes and wait for pending writes at shutdown.

See the [snapshot format](/format), [reset recipe](/examples#reset-a-workspace) and [DockNodeFactory](https://snapfx.org/api/org.snapfx/org/snapfx/persistence/DockNodeFactory.html).

**JavaDoc** · [setNodeFactory](https://snapfx.org/api/org.snapfx/org/snapfx/SnapFX.html#setNodeFactory%28org.snapfx.persistence.DockNodeFactory%29) · [saveLayout](https://snapfx.org/api/org.snapfx/org/snapfx/SnapFX.html#saveLayout%28%29) · [loadLayout](https://snapfx.org/api/org.snapfx/org/snapfx/SnapFX.html#loadLayout%28java.lang.String%29)
