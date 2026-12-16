# Architecture and extension points

import Flow from '@site/src/components/Flow';

SnapFX separates a tree of layout data from the JavaFX views that render it. An application can inspect the graph without searching the scene for a particular tab skin.

## Follow one dock operation

<Flow story="architecture"/>

Moving a tool changes its parent. Removing it can collapse a split with only one remaining child. An edge target must still identify the remaining region after removal. A transfer to another graph also needs a distinct layout instance ID in the destination. Do not retain a split reference across arbitrary moves.

Inspect `getDockGraph().getRoot()` for the main root and `window.getDockGraph()` for a floating root. Observe `revisionProperty()` for model changes. Keep listeners short, avoid recursive edits and remove your listeners when the observer is discarded.

## Where to extend

| Need | Extension point | Boundary |
| --- | --- | --- |
| Recreate a tool | [DockNodeFactory](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/persistence/DockNodeFactory.html) | Create fresh JavaFX content for each saved type |
| Save panel-specific data | [DockNodeContentSerializer](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/persistence/DockNodeContentSerializer.html) | Supply a JSON object and handle older data |
| Translate framework labels | [DockLocalizationProvider](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/localization/DockLocalizationProvider.html) | Return null for unknown keys to continue fallback |
| Guard a close | [DockCloseRequest](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/close/DockCloseRequest.html) | Decide for all affected tools before cleanup |
| Integrate a theme | [DockUserAgentThemeMode](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/DockUserAgentThemeMode.html) | Keep global style selection in the application |

The facade is the starting point for application code. Avoid depending on implementation packages, particular rendered nodes or skin child order. Read the [architecture notes](https://github.com/Beowolve/SnapFX/blob/v1.0.0/ARCHITECTURE.md) and [decision records](https://github.com/Beowolve/SnapFX/tree/v1.0.0/docs/adr) for implementation rationale.
