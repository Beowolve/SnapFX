# ADR 0010: Per-Node Floating Availability

- **Status**: Accepted
- **Date**: 2026-12-08

## Context

Applications need to control which panels users can detach into a new floating window. The same unresolved-drop handler also routes drops into sidebars and existing floating windows.

## Decision

Add a default-enabled observable `floatable` property to `DockNode`. Framework float controls observe the property. When handling a drag, SnapFX first resolves sidebar and existing-window targets, then checks the property before opening a new window. Explicit `SnapFX.floatNode(...)` calls and restoring saved placements remain available to the host application.

Serialize the value with each node. A missing value in an older layout preserves the value already assigned by the node factory or model.

## Manual Verification

1. In MainDemo, open **Settings**, then **Floating Windows**. Under **Allow New Windows**, clear the check mark for a docked panel.
2. Verify that the panel's float controls disappear and dragging it outside the layout no longer opens a window.
3. Drag the same panel to a sidebar or an existing floating window and verify that it still docks there. Save and reload the layout and verify that the check mark stays cleared.
