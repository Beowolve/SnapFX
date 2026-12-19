# ADR 0021: Per-Node Title Bar Mode Override

- **Status**: Accepted
- **Date**: 2026-12-17

## Context

The global `DockTitleBarMode` hides or shows title bars for every panel in a workspace. Applications need fixed content panels without a header while keeping normal headers for movable panels, without switching to a global mode or traversing rendered views.

## Decision

Add a nullable observable `titleBarMode` property to `DockNode`.

- A `null` value inherits SnapFX's global `DockTitleBarMode`.
- A non-null `ALWAYS`, `NEVER` or `AUTO` value overrides the global mode for that node's `DockNodeView` header.
- Tab headers are separate from the node title bar and remain unaffected.
- The layout engine listens to the node property so header visibility updates immediately without rebuilding the layout.
- The layout serializer stores explicit overrides and explicit `INHERIT` choices, and preserves the node factory value when an older layout omits the field.

## Manual Verification

1. In MainDemo, open **Settings**, then **Layout**. Under **Panel Title Bars**, set a standalone panel to **Never** and verify its header disappears.
2. Set it back to **Inherit** and verify the global title bar mode applies again.
3. Dock the panel in a tab group and verify the tab header remains visible.
4. Save, clear the panel override to **Inherit**, reload through a factory with a non-null mode and verify it still inherits.
5. Save and reload the layout and verify the override is preserved.
