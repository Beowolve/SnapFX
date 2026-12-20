# Docking framework comparison

Compare SnapFX 1.1.0 with DockFX, AnchorFX and InfoNode Docking Windows 1.6.1. **Unverified** means the sources below do not establish equivalent behavior. Check your fork or release before relying on it.

## Workspace features

| Feature | SnapFX 1.1.0 | DockFX | AnchorFX | InfoNode 1.6.1 |
| --- | --- | --- | --- | --- |
| UI toolkit | JavaFX | JavaFX | JavaFX | Swing |
| Layout | Splits and tab groups | Splits, tab stacking planned | Splits and tabs | Splits and tabs |
| Floating tools | Panels and groups | Detached panels | Detached panels | Floating windows |
| Maximize | Panel or tab group within its window | Floating stage | Per-panel option | View or group |
| Minimized tools | Left and right sidebars | Unverified | Unverified | Window bars on all four edges |
| Docking boundaries | Panels can move between splits | Unverified | Restricted substations | Unverified |
| Saved layout | JSON with panel state and floating groups | Unverified | Unverified | Binary stream with view serializer |
| Reopen after maximizing | Full layout | Unverified | Unverified | Can restore maximization |

## Where SnapFX helps

- **Floating palettes.** [Choose snap targets](/1.1.0/floating#control-snapping) separately for screen edges, the main window and other floating windows. Save a floating tab group and reopen it with the same selection and bounds.
- **Unsaved documents.** [Review a group close request](/1.1.0/closing#protect-unsaved-documents) once. A single cancellation keeps every editor in the window open.
- **Locked workspaces.** Keep an Info command available while preventing users from rearranging tools. [Panel settings](/1.1.0/configuration#panel-actions-and-permissions) also let you place close, float and maximize controls independently.
- **Layout diagnostics.** A load error can identify a field such as `$.root.selectedIndex`. Inspect the [JSON snapshot](/1.1.0/format) without decoding a binary stream.

## Before you switch

[DockFX users](/1.1.0/from-dockfx) can reuse JavaFX controls. [AnchorFX users](/1.1.0/from-anchorfx) should check whether tools must stay inside a substation. [InfoNode users](/1.1.0/from-infonode) need JavaFX views and a plan for top and bottom window bars. SnapFX does not import these frameworks’ layout files.

## Sources

- DockFX [feature list](https://github.com/RobertBColton/DockFX#about), [DockPane](https://github.com/RobertBColton/DockFX/blob/master/src/main/java/org/dockfx/DockPane.java) and [DockNode](https://github.com/RobertBColton/DockFX/blob/master/src/main/java/org/dockfx/DockNode.java)
- AnchorFX [features and station examples](https://github.com/alexbodogit/AnchorFX#features)
- InfoNode [1.6.1 source archive](https://deb.debian.org/debian/pool/main/libi/libidw-java/libidw-java_1.6.1.orig.tar.gz), particularly `RootWindow`, `DockingWindow` and `WindowBar`
