# ADR 0020: Per-Node Always Tabbed

- **Status**: Accepted
- **Date**: 2026-12-17

## Context

Applications that want side panels to always remain tabs need two behaviors from the docking model: a node placed on a split edge must be wrapped in a tab pane, and a tab pane must not collapse to a bare node when that node is the last remaining tab. Making this a graph-wide mode would prevent mixing tabbed panels with ordinary content in the same workspace.

## Decision

Add a default-disabled observable `alwaysTabbed` property to `DockNode`.

- `DockGraph.setRoot(...)` wraps always-tabbed nodes at the root and under splits at any depth. It replaces split children in place to preserve divider positions and leaves existing tab groups intact.
- Split docking wraps an always-tabbed node in a single-tab `DockTabPane` before inserting it.
- `DockTabPane.removeChild(...)` keeps the tab pane when the sole remaining child has `alwaysTabbed` enabled, and continues to flatten otherwise.
- Root normalization and layout view unwrapping preserve a single-tab pane that contains an always-tabbed node.
- The graph observes the property on every node currently in the layout. Enabling it wraps a standalone root or split child immediately; disabling it collapses a single-tab wrapper immediately while preserving multi-tab groups. The resulting graph revision updates rendered views without re-docking.
- The layout serializer stores the value with each node. A missing value in an older layout preserves the value assigned by the node factory or model.

## Manual Verification

1. In MainDemo, open **Settings**, then **Layout**. Under **Always Tabbed Panels**, enable a docked panel and verify it immediately gains a tab header without re-docking.
2. Drag that panel to a different side of the workspace and verify its new split group displays a tab header.
3. Dock another tab next to it, remove that tab, and verify the always-tabbed panel keeps its single tab header.
4. Clear the setting on a single-tab panel and verify the wrapper collapses; clear it on a multi-tab panel and verify the tab group remains.
5. Save and reload the layout and verify the setting and single-tab rendering are preserved.
