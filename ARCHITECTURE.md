# SnapFX Architecture Documentation

## Overview

SnapFX is a lightweight JavaFX docking framework with a strict separation between model and view. The framework follows a clean layered architecture that ensures maintainability, testability, and extensibility.

### Key Features
- **Tree-Based Model**: Logical structure completely decoupled from visual representation
- **Smart Layout Optimization**: Automatic flattening of nested containers with same orientation
- **Auto-Cleanup**: Empty containers automatically remove themselves from the tree
- **Drag & Drop**: Visual feedback with ghost overlay and drop zone indicators
- **Floating Windows**: Detachable tabs that create new stages
- **Locked Mode**: Prevents layout modifications in production mode
- **Persistence**: JSON-based serialization for saving/loading layouts
- **Localization**: Runtime locale/provider switching with JavaFX property API and fallback chain
- **Flat Scene Graph**: Minimal wrapper layers for optimal performance

### Architecture Overview

```
┌───────────────────────────────────────────────────────────────────┐
│                          SnapFX API                               │
│                   (Simple, fluent public API)                     │
│  - dock(content, title)                                           │
│  - dock(content, title, target, position)                         │
│  - undock(node)                                                   │
│  - buildLayout()                                                  │
│  - saveLayout() / loadLayout(json) throws DockLayoutLoadException │
│  - setLocked(boolean)                                             │
│  - ...                                                            │
└────────────────┬──────────────────────────────────────────────────┘
                 │
                 │ coordinates
                 │
    ┌────────────┼────────────┬──────────────┬───────────────┐
    │            │            │              │               │
    ▼            ▼            ▼              ▼               ▼
┌───────┐  ┌───────────┐  ┌──────────┐  ┌─────────┐  ┌──────────┐
│ Dock  │  │   Dock    │  │  Dock    │  │  Dock   │  │  Hidden  │
│ Graph │  │  Layout   │  │   Drag   │  │ Layout  │  │  Nodes   │
│       │  │  Engine   │  │ Service  │  │ Serial- │  │ Manager  │
│(Model)│  │  (View)   │  │  (D&D)   │  │  izer   │  │          │
└───┬───┘  └─────┬─────┘  └────┬─────┘  └────┬────┘  └────┬─────┘
    │            │             │             │            │
    │            │             │             │            │
    │  uses      │  reads      │  modifies   │  persists  │
    │            │             │             │            │
    ▼            │             ▼             │            │
┌─────────────────────────────────────────────────────────────────┐
│                        Model Layer                              │
│  ┌────────────────────────────────────────────────────┐         │
│  │ DockElement (Interface)                            │         │
│  │  - getId(), getParent(), removeFromParent()        │         │
│  └──┬────────────────────────────────────────────┬────┘         │
│     │                                            │              │
│     ▼                                            ▼              │
│  ┌──────────────┐                    ┌────────────────────┐     │
│  │  DockNode    │                    │  DockContainer     │     │
│  │  (Leaf)      │                    │  (Interface)       │     │
│  │              │                    │  - getChildren()   │     │
│  │ - title      │                    │  - addChild()      │     │
│  │ - content    │                    │  - removeChild()   │     │
│  │ - closeable  │                    └──┬────────────┬────┘     │
│  └──────────────┘                       │            │          │
│                                         ▼            ▼          │
│                              ┌───────────────┐  ┌─────────────┐ │
│                              │ DockSplitPane │  │ DockTabPane │ │
│                              │ (H/V splits)  │  │   (Tabs)    │ │
│                              │               │  │             │ │
│                              │ - orientation │  │ - selected  │ │
│                              │ - dividers    │  │   Index     │ │
│                              └───────────────┘  └─────────────┘ │
└─────────────────────────────────────────────────────────────────┘
                                     │
                                     │ converts to
                                     │
                                     ▼
┌─────────────────────────────────────────────────────────────────┐
│                         View Layer                              │
│  ┌──────────────────────────────────────────────────┐           │
│  │         DockLayoutEngine.buildSceneGraph()       │           │
│  │  Traverses DockGraph and creates JavaFX nodes    │           │
│  └────────────────────┬─────────────────────────────┘           │
│                       │                                         │
│                       ├──► DockNode → DockNodeView              │
│                       │     (VBox: Header + Content)            │
│                       │                                         │
│                       ├──► DockSplitPane → javafx.SplitPane     │
│                       │     (with bound divider positions)      │
│                       │                                         │
│                       └──► DockTabPane → javafx.TabPane         │
│                            (with synchronized selection)        │
└─────────────────────────────────────────────────────────────────┘
                                     │
                                     │ rendered as
                                     │
                                     ▼
┌─────────────────────────────────────────────────────────────────┐
│                    JavaFX SceneGraph                            │
│  - Standard JavaFX components (SplitPane, TabPane, VBox, etc.)  │
│  - Minimal wrapper layers                                       │
│  - Bidirectional property bindings to model                     │
│  - Event handlers for drag & drop, close buttons, etc.          │
└─────────────────────────────────────────────────────────────────┘
```

### Component Relationships

```
                   ┌───────────────────┐
                   │   Application     │
                   │   (MainDemo)      │
                   └─────────┬─────────┘
                             │ uses
                             │
                   ┌─────────▼─────────┐
                   │     SnapFX        │◄────────────┐
                   │   (Facade)        │             │
                   └───┬───┬───┬───┬───┘             │
                       │   │   │   │                 │
        ┌──────────────┘   │   │   └─────────┐       │
        │                  │   │             │       │
        ▼                  ▼   ▼             ▼       │
  ┌──────────┐      ┌──────────────┐   ┌─────────┐   │
  │DockGraph │      │DockLayoutEng │   │  Dock   │   │
  │          │─────►│              │   │Layout   │   │
  │          │      │              │   │Serial-  │   │
  │          │      │              │   │ izer    │   │
  └────▲─────┘      └──────────────┘   └─────────┘   │
       │                                             │
       │ modifies                                    │
       │                                             │
  ┌────┴─────────┐                                   │
  │ DockDrag     │                                   │
  │ Service      │───────────────────────────────────┘
  │              │    fires layout change events
  └──────────────┘
```

## 1. Model Layer

### DockGraph
**Purpose**: Central data structure of the docking system.

```java
DockGraph {
    - root: DockElement
    - locked: BooleanProperty

    + dock(node, target, position)
    + undock(node)
    + move(node, target, position)
}
```

**Core responsibilities**:
- Holds the root of the logical tree
- Orchestrates docking operations
- Manages locked state

### DockElement (Interface)
**Purpose**: Base interface for all elements in the tree.

```java
interface DockElement {
    + getId(): String
    + getParent(): DockContainer
    + setParent(parent)
    + removeFromParent()
}
```

**Implementations**:
- `DockNode`: Leaf node (contains UI content)
- `DockSplitPane`: Split container
- `DockTabPane`: Tab container

### DockContainer (Interface)
**Purpose**: Containers can hold children.

```java
interface DockContainer extends DockElement {
    + getChildren(): ObservableList<DockElement>
    + addChild(element)
    + removeChild(element)
    + isEmpty(): boolean
    + cleanupIfEmpty()
}
```

### DockNode
**Purpose**: Wrapper for dockable nodes.

```java
DockNode {
    - id: String
    - title: StringProperty
    - content: ObjectProperty<Node>
    - closeable: BooleanProperty
    - floatable: BooleanProperty
    - alwaysTabbed: BooleanProperty
    - titleBarMode: ObjectProperty<DockTitleBarMode>
    - parent: DockContainer
}
```

**Properties**:
- Wraps a JavaFX Node
- Stores metadata
- Reacts to property changes

**Title bar mode**:
`DockNode.titleBarMode` optionally overrides SnapFX's global `DockTitleBarMode`. `null` inherits the global mode, while non-null `ALWAYS`, `NEVER` or `AUTO` applies only to that node's header; tab headers remain unaffected. The layout view listens to the property for immediate updates. The serializer stores the explicit `INHERIT` choice or mode name and preserves the node's configured value when an older layout omits the field. See [ADR 0021](docs/adr/0021-per-node-title-bar-mode.md).

### DockSplitPane
**Purpose**: Split container (horizontal/vertical).

```java
DockSplitPane {
    - orientation: Orientation
    - children: ObservableList<DockElement>
    - dividerPositions: ObservableList<DoubleProperty>

    + addChild(element)  // Smart flattening!
    + removeChild(element)
}
```

`DockSplitPaneView` synchronizes each divider with the corresponding model property in both directions. A ratio change updates the existing view. Inserting or removing a panel replaces the JavaFX dividers, so the view reconnects them when both lists have matching lengths. Disposing the view disconnects the listeners. See [ADR 0023](docs/adr/0023-live-divider-positions.md).

**Smart flattening**:
```java
// Before adding:
SplitPane(H) { A, B }
child = SplitPane(H) { C, D }

// After addChild:
SplitPane(H) { A, B, C, D }  // Flattened!
```

**Auto-cleanup**:
```java
// If only 1 child remains:
SplitPane { A } → A  // SplitPane removes itself
```

### DockTabPane
**Purpose**: Tab container.

```java
DockTabPane {
    - children: ObservableList<DockElement>
    - selectedIndex: IntegerProperty

    + addChild(node)  // DockNodes only!
    + removeChild(node)
}
```

**Auto-cleanup & flattening**:
```java
// If only 1 tab remains:
TabPane { Tab1 } → Tab1  // TabPane removes itself
```

The tab pane stays in place when the sole remaining tab has `alwaysTabbed` enabled.

**Always-tabbed nodes**:
`DockNode.alwaysTabbed` keeps a panel inside a `DockTabPane` even when it is alone. Split docking and root assignment wrap standalone panels in a single-tab pane. When assigning a layout, `DockGraph` applies this rule to split children at every depth without moving dividers. Root normalization, view unwrapping and removal of sibling tabs preserve the wrapper while the property is enabled.

Changing the property updates the graph and revision immediately. Enabling it wraps a standalone node in place. Disabling it collapses a single-tab wrapper while leaving multi-tab groups intact. The layout serializer restores explicit values and preserves the node's configured value when an older layout omits the field. See [ADR 0020](docs/adr/0020-per-node-always-tabbed.md).

## 2. View Layer

### DockLayoutEngine
**Purpose**: Converts DockGraph → JavaFX SceneGraph.

```java
DockLayoutEngine {
    - dockGraph: DockGraph
    - viewCache: Map<String, Node>
    - dockNodeViews: Map<String, DockNodeView>

    + buildSceneGraph(): Node
    - createView(element): Node
    - createSplitPaneView(model): SplitPane
    - createTabPaneView(model): TabPane
    - createDockNodeView(model): DockNodeView
}
```

**How it works**:
1. Traverses DockGraph recursively
2. Creates matching JavaFX components
3. Binds properties (bidirectional)
4. Caches views for performance

Incremental tab and split updates dispose evicted views through the same cleanup tasks as a full rebuild. A floating window builds its first view on show. While open, root and revision changes schedule one pending update per stage. That update checks the current root before closing an empty window or rebuilding its views. Closing releases cached views and overlay bindings and invalidates queued work, including across a reopen.

**Example**:
```java
// Model:
SplitPane(V) {
    TabPane { Node1, Node2 },
    Node3
}

// Becomes:
javafx.scene.control.SplitPane (vertical) {
    javafx.scene.control.TabPane {
        Tab { DockNodeView(Node1) },
        Tab { DockNodeView(Node2) }
    },
    DockNodeView(Node3)
}
```

### DockNodeView
**Purpose**: Visual representation of a DockNode.

```java
DockNodeView extends VBox {
    - header: HBox
        - titleLabel: Label
        - closeButton: Button
    - contentPane: StackPane
        - content: Node
}
```

**Behavior**:
- Header with title, application actions and configurable float, maximize and close buttons
- Float button reacts to `floatable` and `locked`
- Close button reacts to `closeable` and `locked`
- Content is bound from DockNode

## 3. Drag & Drop Layer

`DockNode.floatable` controls user-initiated creation of a new floating window. Float controls reflect the property, and the unresolved-drop handler checks it before detaching a node after trying existing targets. The layout serializer restores explicit values and preserves the node's configured value when an older layout omits the field. See [ADR 0010](docs/adr/0010-per-node-floating-availability.md).

### DockDragService
**Purpose**: Central service for D&D operations.

```java
DockDragService {
    - dockGraph: DockGraph
    - currentDrag: DockDragData
    - ghostOverlay: DockGhostOverlay
    - dropIndicator: DockDropIndicator

    + startDrag(node, event)
    + updateDrag(event)
    + endDrag(event)
    + cancelDrag()
}
```

**Workflow**:
```
1. startDrag()
   → create DockDragData
   → show GhostOverlay

2. updateDrag()
   → update ghost position
   → compute drop target & zone
   → show DropIndicator

3. endDrag()
   → hide overlays
   → perform dockGraph.move()
```

`SnapFX.buildLayout()` returns a stable root with a dedicated child for rebuilt dock and sidebar content. The drag service attaches its drop-zone and active-target overlays alongside that child, even when the layout is embedded. The overlays follow the layout across scene changes. Pointer positions and drop zones use scene coordinates, which each overlay converts to local coordinates for drawing. The sidebar insertion preview stays attached to the SnapFX root and is hidden when rebuilt strip geometry invalidates its position. See [ADR 0009](docs/adr/0009-persistent-dock-layout-content-host.md) and [ADR 0011](docs/adr/0011-embedded-drop-overlays.md).

### DockDragData
**Purpose**: Transfer object for D&D.

```java
DockDragData {
    - draggedNode: DockNode
    - dropTarget: DockElement
    - dropPosition: DockPosition
    - mouseX, mouseY: double
}
```

### DockPosition (Enum)
**Purpose**: Defines drop zones.

```java
enum DockPosition {
    TOP,      // Split top
    BOTTOM,   // Split bottom
    LEFT,     // Split left
    RIGHT,    // Split right
    CENTER    // Add as tab
}
```

## 4. Persistence Layer

### DockLayoutSerializer
**Purpose**: JSON serialization/deserialization.

```java
DockLayoutSerializer {
    - dockGraph: DockGraph
    - gson: Gson
    - nodeRegistry: Map<String, DockNode>

    + serialize(): String
    + deserialize(json)
    + registerNode(node)
}
```

**JSON structure**:
```json
{
  "locked": false,
  "root": {
    "id": "uuid-123",
    "type": "DockSplitPane",
    "orientation": "HORIZONTAL",
    "dividerPositions": [0.3, 0.7],
    "children": [
      {
        "id": "uuid-456",
        "type": "DockNode",
        "title": "Editor",
        "closeable": true,
        "floatable": true,
        "alwaysTabbed": false,
        "titleBarMode": "NEVER"
      },
      {
        "id": "uuid-789",
        "type": "DockTabPane",
        "selectedIndex": 0,
        "children": [...]
      }
    ]
  }
}
```

**Note**: JavaFX nodes cannot be serialized. The application must register DockNodes with `registerNode()` beforehand.

## 5. API Layer

The [public API baseline](snapfx-core/api/public-api.txt) follows JPMS exports. A graph owns root replacement and revision changes. The drag service owns gesture activation and completion. Clients can observe these transitions through read-only JavaFX properties. This protects the property references while the model remains editable through its own operations. See [ADR 0018](docs/adr/0018-public-api-boundary.md).

The `org.snapfx` module requires JavaFX Base, Graphics and Controls transitively because callers use their types in public signatures. The Gradle library exposes JavaFX Controls through its API configuration, which also supplies Graphics and Base. Gson remains an implementation dependency. See [ADR 0013](docs/adr/0013-facade-and-content-boundaries.md).

The facade owns its live layout engine and drag handlers. Applications can edit the graph through `getDockGraph()` and create connected diagnostics through `createGraphDebugView()` and `createDebugOverlay()`. The shortcut, floating and sidebar controllers and the snapshot service live in non-exported thematic subpackages. The hidden-node list is a live read-only view so changes pass through the same placement operations as the UI.

Content serializers exchange JSON object text. The layout serializer validates and embeds that object under `contentData`, preserving the existing file structure without exposing Gson types. See [ADR 0013](docs/adr/0013-facade-and-content-boundaries.md).

Diagnostic views observe the graph and drag service only while attached to a scene. The inspector retains its log but drops its tree on detachment. Reattaching synchronizes the current state without replaying missed events. The overlay samples mutable target data on JavaFX pulses only while its window is showing and a drag is active.

Snapshot loading decodes floating trees in isolated graphs, then loads the main tree and sidebar entries before replacing the old windows. The prepared roots become the new floating windows without a second factory pass. See [ADR 0015](docs/adr/0015-single-pass-panel-restore.md).

### SnapFX (Main class)

Close requests reserve their panel identities through the decision, state change and completion callback. Nested requests involving any reserved panel are ignored as a group. Unrelated panels can still close. Removing a floating window disconnects its callbacks and shortcuts before further window cleanup. See [ADR 0014](docs/adr/0014-close-request-lifecycle.md).

**Purpose**: Simple, fluent API for end users.

```java
SnapFX {
    - dockGraph: DockGraph
    - layoutEngine: DockLayoutEngine
    - dragService: DockDragService
    - serializer: DockLayoutSerializer
    - locale: ObjectProperty<Locale>
    - localizationProvider: ObjectProperty<DockLocalizationProvider>

    + initialize(stage)
    + getDefaultThemeName(): String
    + getAvailableThemeStylesheets(): Map<String, String>
    + getAvailableThemeNames(): List<String>
    + setThemeStylesheet(stylesheetResourcePath)
    + getThemeStylesheetResourcePath(): String
    + getUserAgentThemeMode(): DockUserAgentThemeMode
    + setUserAgentThemeMode(mode)
    + refreshUserAgentThemeIntegration()
    + getDefaultLocale(): Locale
    + getAvailableLocales(): List<Locale>
    + localeProperty(): ObjectProperty<Locale>
    + getLocale(): Locale
    + setLocale(locale)
    + localizationProviderProperty(): ObjectProperty<DockLocalizationProvider>
    + getLocalizationProvider(): DockLocalizationProvider
    + setLocalizationProvider(provider)
    + dock(content, title): DockNode
    + dock(content, title, target, position): DockNode
    + undock(node)
    + buildLayout(): Parent
    + setLocked(locked)
    + saveLayout(): String
    + loadLayout(json) throws DockLayoutLoadException
}
```

**Usage**:
```java
SnapFX snapFX = new SnapFX();
snapFX.initialize(stage); // applies default /snapfx.css automatically
snapFX.setThemeStylesheet(
    SnapFX.getAvailableThemeStylesheets().get("Dark")
); // optional runtime theme switch
snapFX.setUserAgentThemeMode(DockUserAgentThemeMode.AUTO); // default, can be overridden
snapFX.refreshUserAgentThemeIntegration(); // call after runtime user-agent stylesheet changes

// Simple docking
DockNode editor = snapFX.dock(new TextArea(), "Editor");

// With position
DockNode console = snapFX.dock(
    new TextArea(),
    "Console",
    editor,
    DockPosition.BOTTOM
);

// Build layout
Parent layout = snapFX.buildLayout();
scene.setRoot(layout);

// Lock layout
snapFX.setLocked(true);

// Save/load
String json = snapFX.saveLayout();
try {
    snapFX.loadLayout(json);
} catch (DockLayoutLoadException e) {
    // Handle invalid/corrupt layout data.
}
```

Theme stylesheet internals are encapsulated in `org.snapfx.theme`:

- `DockThemeCatalog`: built-in named theme map/list (`Light`, `Dark`)
- `DockThemeStylesheetManager`: path/url resolution and scene stylesheet application

Splitter styling is independent of the selected theme. The stylesheet manager selects one of two scopes or removes both for `NATIVE`. The default `DOCK_ONLY` selector matches direct dividers of docking split panes, so split panes in panel content retain their native appearance. `SCENE_WIDE` includes application controls in the same scene. The primary stage, embedded layout and floating windows share the selected mode. Changing scenes removes the splitter override from a scene once the primary stage and layout have both left it. See [ADR 0016](docs/adr/0016-splitter-style-scope.md).

SnapFX keeps the scene listener alive while the layout is in use. The primary stage holds only a weak registration, so reusing a stage does not retain discarded layouts. Reinitialization explicitly removes the registration from the previous stage.

User-agent theme compatibility behavior is coordinated by `SnapFX`:

- `DockUserAgentThemeMode`: mode enum (`AUTO`, `MODENA`, `ATLANTAFX_COMPAT`)
- `AUTO`: inspects `Application.getUserAgentStylesheet()` and enables compatibility heuristically for AtlantaFX user-agent stylesheets
- `MODENA`: forces compatibility layer off
- `ATLANTAFX_COMPAT`: forces compatibility layer on
- `refreshUserAgentThemeIntegration()`: reapplies compatibility state to primary/floating managed scenes (for runtime user-agent stylesheet changes)
- Compatibility styling is additive (`/snapfx-atlantafx-compat.css`) and keeps `snapfx-core` free of hard AtlantaFX module dependencies. Split panes expose AtlantaFX colors through SnapFX-specific lookups consumed by the active divider stylesheet.
- MainDemo applies user-agent theme changes after the selector popup closes. It keeps the live ComboBox skins and replaces the theme choices as a list when the source changes, avoiding callbacks into disposed JavaFX skins.

Localization internals are split between public extension API and internal resolver service:

- `org.snapfx.localization.DockLocalizationProvider`: extension SPI for user translations
- `org.snapfx.localization.DockResourceBundleLocalizationProvider`: `ResourceBundle` adapter
- `org.snapfx.localization.internal.DockLocalizationService`: runtime resolver + fallback chain + formatting

### Localization Architecture

Runtime localization is coordinated centrally by `SnapFX` and propagated into layout, drag, serializer, floating, and debug surfaces.

Localization properties check the JavaFX thread before binding or unbinding. One-way bindings expose only the last value accepted on that thread, so a background notification cannot refresh controls or change the value returned by the facade. See [ADR 0006](docs/adr/0006-localization-provider-and-runtime-locale-switching.md).

Fallback chain for `text(key, args...)` resolution:

1. User provider (`setLocalizationProvider(...)`)
2. Built-in bundle for active locale (`setLocale(...)`)
3. Built-in English bundle fallback
4. Raw key fallback (with deduplicated DEBUG log entry)

Threading contract:

- `setLocale(...)`, `setLocalizationProvider(...)`, and mutation of their exposed properties must run on the JavaFX Application Thread.
- Violations fail fast with `IllegalStateException`.

Out-of-scope by design:

- Locale persistence (application responsibility; caller restores via `setLocale(...)` during startup)
- Automatic RTL layout transformation (`NodeOrientation` remains application-specific)

## 6. Data Flow

### Dock operation
```
User: snapFX.dock(node, target, position)
  │
  ▼
SnapFX: dockGraph.dock(node, target, position)
  │
  ▼
DockGraph: Analyze position
  ├─ CENTER? → dockAsTab()
  │    └─ Create/extend TabPane
  │
  └─ Other? → dockAsSplit()
       └─ Create SplitPane with Orientation
  │
  ▼
Model updated
  │
  ▼
User: snapFX.buildLayout()
  │
  ▼
DockLayoutEngine: buildSceneGraph()
  │
  ▼
Traverse DockGraph
  └─ For each element:
       createView(element)
         ├─ DockNode → DockNodeView
         ├─ SplitPane → javafx.SplitPane
         └─ TabPane → javafx.TabPane
  │
  ▼
SceneGraph ready
```

### Property binding
```
DockNode.title (Model)
    ↕ (bidirectional)
DockNodeView.titleLabel.text (View)
    ↕
Tab.text (if used in a TabPane)
```

### Floating Reattach Strategy

SnapFX uses host-aware placement memory to restore nodes after floating-window attach operations.

Placement history uses weak keys and weak references to hosts and neighboring elements. The active layout owns live targets. A discarded target follows the existing fallback path. Permanent removal drops the entry immediately, and successful layout replacement clears the previous history. Failed decoding preserves it. See [ADR 0001](docs/adr/0001-floating-reattach-placement-strategy.md).

- Placement capture happens before undocking from either the main layout or a floating layout.
- Captured anchors include preferred target/position/tab-index, previous and next sibling anchors, and source host context (main layout or specific floating window).
- During `attachFloatingWindow(...)`, restore is attempted in this order:
  - preferred anchor in original host
  - neighbor anchors in original host
  - remembered anchors in main layout (when applicable)
  - fallback docking
- Fallback behavior is non-blocking:
  - if original floating host is still active, fallback can dock into that host root
  - otherwise fallback docks into the main layout
- Hidden/closed floating windows are never treated as valid restore hosts.
- No user dialogs are shown when restore anchors are invalid; attach always resolves via fallback.

### Floating Drag/Resize Snapping

Floating-window snapping is handled in `DockFloatingWindow` with candidate-scoring helpers in `DockFloatingSnapEngine`.

- The same runtime settings (`enabled`, `distance`, `targets`) apply to both title-bar drag and edge/corner resize.
- Supported snap targets stay identical for drag and resize: `SCREEN`, `MAIN_WINDOW`, `FLOATING_WINDOWS`.
- `MAIN_WINDOW` and `FLOATING_WINDOWS` keep overlap-aware candidate filtering:
  - horizontal snap candidates require vertical overlap
  - vertical snap candidates require horizontal overlap
- During resize, only the actively dragged edge(s) are snapped; the opposite edge remains fixed.
- After resize snapping, minimum width/height constraints are re-applied while preserving that fixed-opposite-edge behavior.

### Sidebar Overlay and Pinned Panel Rendering

Phase-C side bars split state across model and view layers on purpose:

- `DockGraph` persists pinned entries per side and a side-bar pinned-open flag.
- `DockGraph` also persists a preferred side-bar panel width per side (LEFT/RIGHT) for layout roundtrips.
- SnapFX uses the pinned-open flag as the persistent "pinned open" state for left/right side panels.
- `SnapFX` keeps transient UI-only state for collapsed overlay panels (selected node per side + whether an overlay is currently open).
- `SnapFX` also applies a framework sidebar visibility mode (`AUTO`, `ALWAYS`, `NEVER`) that controls sidebar UI rendering and built-in sidebar move context-menu availability without deleting persisted sidebar model state.

Rendering architecture:

- The main dock layout still comes from `DockLayoutEngine.buildSceneGraph()`.
- `SnapFX.buildLayout()` wraps that layout in a composed root (`BorderPane` inside `StackPane`).
- Left/right side hosts render icon strips plus optional pinned side panels that consume layout space.
- `DockSideBarMode.AUTO` renders sidebars only when pinned entries exist; `ALWAYS` renders empty left/right strips to allow direct D&D targets; `NEVER` suppresses framework sidebar UI rendering entirely.
- Both pinned and overlay side-bar panels read the same per-side preferred width and apply runtime clamping based on current layout width.
- A dedicated resize handle is rendered on the inner panel edge (left panel = right edge, right panel = left edge).
- Overlay panels are rendered in a top `StackPane` layer so they can overlap the main layout without changing the model.

Interaction rules (Phase-C visual baseline):

- Side-bar strips show icon buttons for pinned `DockNode`s (title tooltip with zero show delay).
- Pinning a node into a side bar keeps the strip collapsed by default; callers/UI explicitly open pinned panels.
- In collapsed mode, clicking an icon opens an overlay panel for that side.
- Clicking the same icon again closes the overlay; clicking a different icon switches the overlay content.
- Outside clicks close collapsed overlays.
- In pinned-open mode, clicking the active icon collapses the panel by default; this policy is configurable via SnapFX API for alternative UX preferences.
- This icon-collapse for pinned panels is transient UI state in `SnapFX` and does not change the underlying pinned-mode flag in `DockGraph`.
- Pin toggle moves the panel between overlay mode and pinned-open mode without moving/removing the pinned `DockNode`.
- Only one side-bar panel is open per side at a time.
- Sidebar restore from `SnapFX` reuses the same remembered placement strategy as floating-window attach (preferred anchor, neighbor anchors, fallback), which avoids common restore misplacements when parent containers collapse during pinning.
- Sidebar strip icons and expanded panel headers expose built-in framework context menus for restore/move/pin actions, so host apps do not need demo-specific menus for common sidebar workflows.
- When `DockSideBarMode.NEVER` is active, framework `Move to Left/Right Sidebar` node/tab context-menu actions are hidden (not only disabled), so hosts can disable sidebar workflows cleanly at the framework UI layer.
- Sidebar panel width changes (resize handle or API) are treated as persisted view preferences; they remain available while the layout is locked because they do not mutate docking structure topology.

## 7. Design Patterns

### 1. Model-View-Controller (MVC)
- **Model**: DockGraph, DockNode, etc.
- **View**: DockLayoutEngine, DockNodeView
- **Controller**: SnapFX API, DockDragService

### 2. Composite Pattern
```
DockElement
    ├─ DockNode (Leaf)
    └─ DockContainer (Composite)
         ├─ DockSplitPane
         └─ DockTabPane
```

### 3. Observer Pattern
- ObservableList for children
- Properties for bindings
- ListChangeListener for updates

### 4. Facade Pattern
- SnapFX exposes a simplified API
- Hides complexity of graph, engine, etc.

### 5. Builder Pattern (implizit)
```java
DockNode node = snapFX.dock(content, "Title")
    .dock(other, "Other", node, DockPosition.RIGHT)
    .dock(third, "Third", other, DockPosition.BOTTOM);
```

## 8. Performance Optimizations

### 1. View caching
```java
Map<String, Node> viewCache;
// Prevents unnecessary recreation
```

### 2. Lazy loading
```java
// Views are created only during buildSceneGraph()
```

### 3. Smart flattening
```java
// Prevents deep nesting
SplitPane(H) { SplitPane(H) { A, B }, C }
// → SplitPane(H) { A, B, C }
```

### 4. Flat scene graph
```java
// Minimal wrapper layers
// Directly: SplitPane → TabPane → Content
```

## 9. Extension Points

### Panel commands and maximization

The workspace propagates independent close, float and maximize modes to existing and future floating layouts. Each mode delegates to the same placement rules. Visibility bindings update existing controls without rebuilding the layout. Each tab group shares a maximization permission binding. An unavailable button takes no layout space. The floating stage retains separate window controls.

Each `DockNode` owns its ordered command list. Headers and menus create separate controls bound to each command's observable label and disabled state. Weak list listeners keep discarded views collectible. Applications recreate commands and permissions in their node factory.

Each `DockGraph` exposes an optional maximized element. The layout engine uses that element for rendering and drop zones while serialization traverses the actual root. The host tracks focus across view rebuilds. Structural revisions clear the temporary selection. Sidebar permission checks precede detachment so a denied move cannot discard a floating tool. See [ADR 0022](docs/adr/0022-panel-actions-and-maximization.md).

### New container types
```java
class DockGridPane implements DockContainer {
    // 2D-Grid Layout
}
```

### Custom DockNodeView
```java
class MinimalDockNodeView extends StackPane {
    // No header, content only
}
```

### Advanced D&D zones
```java
enum DockPosition {
    // ... existing
    TOP_LEFT,
    TOP_RIGHT,
    // etc.
}
```

### Floating Windows
```java
class DockFloatingWindow {
    - stage: Stage
    - dockElement: DockElement
}
```

## 10. Best Practices

### 1. Register nodes before deserialization
```java
serializer.registerNode(myNode);
String json = serializer.serialize();
try {
    serializer.deserialize(json);
} catch (DockLayoutLoadException e) {
    // Handle invalid/corrupt layout data.
}
```

### 2. Rebuild after layout changes
```java
try {
    snapFX.loadLayout(json);
} catch (DockLayoutLoadException e) {
    // Handle invalid/corrupt layout data.
}
Parent newLayout = snapFX.buildLayout();
scene.setRoot(newLayout);
```

### 3. Use DockPosition.CENTER for tabs
```java
// Multiple editors in tabs
snapFX.dock(editor1, "File1.java");
snapFX.dock(editor2, "File2.java", editor1, CENTER);
```

### 4. Lock the layout in production
```java
snapFX.setLocked(true);
// Prevents accidental rearranging
```

## 11. Release publication

The tag workflow checks base assets and per-platform demo results before staging a Central deployment or publishing on GitHub. A confirmed failure to acquire a hosted runner permits a partial set of demos. Once the GitHub release exists, retries can only append missing demo files and checksums. See [ADR 0012](docs/adr/0012-deferred-demo-assets.md).

Stable releases reuse the signed rehearsal path. The tag must match the generated version. Central validates the upload and the workflow tests downloaded artifacts before GitHub publication. After manual Central approval, a separate job checks the public files against the verified SHA-256 digests before GitHub and Discord announcements. Pages waits for the documented GitHub release. See [ADR 0019](docs/adr/0019-central-approval.md).

The base asset job also builds the documentation. Core tests run the same example applications embedded by the site and compile them as a separate module. The demo test source set compiles short guide fragments with the optional theme dependency. A failed site build or invalid API reference blocks publication. See [ADR 0017](docs/adr/0017-documentation-release-gate.md).

## Summary

SnapFX provides a clean architecture with:

✅ Strict separation: model ↔ view  
✅ SOLID-friendly design: interface-based, extensible  
✅ Performance: flat scene graph, smart flattening  
✅ Simple API: `dock()`, `undock()`, `buildLayout()`  
✅ Persistence: JSON-based  
✅ Tests: comprehensive JUnit 5 + TestFX coverage

The architecture is production-ready and can serve as a base for complex docking systems.
