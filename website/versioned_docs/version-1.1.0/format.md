# Persistence format

import Flow from '@site/src/components/Flow';

Use `SnapFX.saveLayout()` and `loadLayout(json)` for whole workspaces. [DockLayoutSerializer](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/persistence/DockLayoutSerializer.html) works at graph level. A single graph cannot describe all floating windows.

## Read a snapshot

<Flow story="format"/>

This diagram describes the multi-window envelope. The loader can also encounter a standalone graph. Optional fields can be absent. Avoid code that depends on JSON order, whitespace or an exact set of keys.

| Field | Meaning |
| --- | --- |
| `mainLayout` | Main graph, including `root`, `locked`, `layoutIdCounter` and `sideBars` |
| `floatingWindows[]` | One `layout` per window, with `x`, `y`, `width`, `height` and `alwaysOnTop` |
| `type` | Kind of graph element |
| `id` | Layout instance identifier |
| `dockNodeId` | Application key passed to the factory |
| `children` | Ordered split or tab members |
| `dividerPositions` | Split boundary positions |
| `selectedIndex` | Active tab |
| `alwaysTabbed` | Keep a tab when this panel stands alone |
| `titleBarMode` | Panel override `AUTO`, `ALWAYS` or `NEVER`. `INHERIT` clears the override and follows the workspace. |
| `contentData` | Optional application-defined object |

When a 1.0 layout omits either header field, the node keeps its factory default. Saved values take precedence, including `false` and `INHERIT`. Register actions and minimize and maximize permissions in the factory. Maximizing a group leaves the saved tree intact.

## Save panel state

Implement [DockNodeContentSerializer](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/persistence/DockNodeContentSerializer.html) on the JavaFX content of a DockNode. Return a JSON **object** from `serializeContent()`. Parse the object supplied to `deserializeContent(String)` with the application's JSON library. Put a schema version inside that object if it may evolve. Do not store credentials or sensitive document bodies in a shared layout.

```json
{"schema": 1, "documentKey": "report", "cursor": 42}
```

Reuse durable keys. Validate a document reference against the user's allowed workspace before opening it. When a type cannot be recreated SnapFX can show a placeholder with diagnostic information. See [restore and recovery](/1.1.0/persistence) and [migration checks](/1.1.0/release-status).
