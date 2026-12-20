# ADR 0022: Panel commands, permissions and temporary maximization

- **Status** Accepted
- **Date** 2026-12-19

## Context

A panel can move between a tab, a standalone view, a sidebar and a floating graph. Reparenting controls between these surfaces breaks JavaFX ownership. Replacing the graph root to maximize a panel would also change saved layouts and restore anchors.

## Decision

Bind each control to a shared command descriptor. The application owns the callback, label and disabled state. Application commands may remain usable during layout lock. A panel factory assigns permissions on creation so an imported layout cannot grant permission. A previously pinned tool that must remain docked returns to the corresponding edge of the main layout.

Keep one optional maximized element per graph. Expand a leaf or its immediate tab group only when every member permits expansion. Restore remains available after locking or revoking permission. A structural edit ends maximization. Save the complete tree and keep the zoom state local to the session.

Keep button placement separate from permission. The close, float and maximize APIs share five placement rules. AUTO chooses a tab header for grouped panels and a title bar for standalone panels. TAB_ONLY, TITLE_ONLY and BOTH choose explicit locations. NEVER hides the button while preserving other input methods. Close and Float retain BOTH for compatibility with existing layouts. Maximize defaults to AUTO. Use the same maximize and restore glyphs as the floating stage. The stage and its internal dock graph retain separate actions.

The framework reserves no new key combinations. MainDemo uses F8 to minimize and F9 to toggle maximization.

## Manual verification

1. Enable Info for Console in Settings. Check that the header height stays constant and that the button and menu item work after locking. Unlock, float it and then move it to the left sidebar. Verify the same command on the panel header and strip menu.
2. Select Tasks, resize the split, focus an editor and expand the Tasks group from Settings. Restore and check the divider, selected tab and focus. Repeat using a double-click and F9 inside a floating split.
3. Disable maximization on one tab and try the other tab's menu. Disable minimization on a floating tool and try F8 and a sidebar drop. Verify the tool stays in its window.
4. Save while expanded and reload. Check that the entire layout returns and application commands follow factory defaults.
5. Set Title Bar Mode to ALWAYS. Compare all five placements for Close, Float and Maximize in both main and floating splits. Choose NEVER and verify the context menu and double-click gestures still work.
