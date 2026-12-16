# Build a dashboard

import Example from '@site/src/components/Example';

An operations dashboard often has fixed navigation and movable content. Keep a toolbar outside SnapFX so users cannot drag it out of the application shell.

## Run the dashboard

From the current source checkout run `./gradlew :snapfx-core:runDocsExample -Pexample=Dashboard`. In a separate [JavaFX project](/getting-started), use the same source package as FirstLayout and change the launch class to Dashboard.

<Example name="Dashboard"/>

## Integrate an existing application

1. Keep your application-owned `Stage`, `Scene` and outer `BorderPane`. Move only the central tools into the docking graph. Detach controls from their old containers before reusing them.
2. Give the graph its first panel. Target that returned DockNode when adding the list to its right.
3. Insert `workspace.buildLayout()` in the center. If the scene is already installed on the stage, initialize the workspace directly after insertion.
4. Unlock with `workspace.setLocked(false)`. Move Events below Status. The toolbar should stay fixed. Enable the lock again for presentation mode.

Use [stability across sessions](/persistence) when operators should keep their own arrangements. Switch to explicit DockNode keys before saving.
