# ADR 0011: Keep drop overlays inside the SnapFX layout

- **Status**: Accepted
- **Date**: 2026-12-15

## Context

The scene-root attachment described in [ADR 0009](0009-persistent-dock-layout-content-host.md) assumes the scene exists at initialization and remains on the stage. Replacing the scene leaves feedback behind. A control used as the scene root also required a wrapper to host the overlays.

## Decision

Once both the primary stage and the stable SnapFX layout exist, attach the two unmanaged, mouse-transparent overlays to the layout alongside the content host. Reuse them on repeated initialization. Keep hit testing in scene coordinates and convert bounds to overlay coordinates when drawing.

## Consequences

The application retains ownership of its scene root. Feedback follows the layout through reparenting and respects ancestor clipping and visibility. Standalone drag services can still use the scene-root overload.

## Manual verification

Open a window with a toolbar and an empty anchored content area. Insert a four-node split layout, enable all zones and drag a title across panes. Check that the marks align with the target, disappear on Escape and reappear after docking and resizing.
