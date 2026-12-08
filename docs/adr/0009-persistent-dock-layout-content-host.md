# ADR 0009: Persistent Dock Layout Content Host

- **Status**: Accepted
- **Date**: 2026-12-08

## Context

The root returned by `SnapFX.buildLayout()` can also be the JavaFX scene root. In that setup, the dock layout and the drag service's overlays shared a child list. Rebuilding the dock layout cleared the list and removed the drop overlays. The scene root stayed the same, so the drag service's root-change listener had no event to respond to.

## Decision

Keep the returned root stable and give it a persistent child host for the composed dock and sidebar layout. A rebuild detaches the old content from this host before composing and adding the replacement. This preserves the existing order of detaching and re-hosting dock content during sidebar transitions.

The drag service continues attaching its overlays to the scene root and tracking actual root changes. The sidebar insertion line remains attached to the SnapFX root once created. Rebuilds hide it because its position depends on the previous sidebar geometry.

## Consequences

Layout rebuilds leave the overlay nodes in their existing scene and preserve their size bindings. The additional container adds one scene-graph level and removes the need to reattach overlay nodes after each rebuild.

## Manual Verification

1. In a JavaFX window with two docked nodes, use `buildLayout()` directly as the scene root, set the scene on the stage, and call `initialize(stage)`.
2. With drop visualization set to `DEFAULT`, drag one node over a valid docking target and release it to change the layout.
3. Drag again and verify that both the target's drop zones and the active drop indicator are visible.
