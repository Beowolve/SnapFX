# Keyboard shortcuts

Use JavaFX's platform shortcut modifier (Ctrl on Windows and Linux, Command on macOS). A tab action needs a tab group and a pin action needs an active floating window.

| Action | Default |
| --- | --- |
| CLOSE_ACTIVE_NODE | Shortcut + W |
| NEXT_TAB | Shortcut + Tab |
| PREVIOUS_TAB | Shortcut + Shift + Tab |
| CANCEL_DRAG | Escape |
| TOGGLE_ACTIVE_FLOATING_ALWAYS_ON_TOP | Shortcut + Shift + P |
| TOGGLE_ACTIVE_MAXIMIZED | Unbound (F9 in MainDemo) |
| MINIMIZE_ACTIVE_NODE | Unbound (F8 in MainDemo, moves to the left sidebar) |

The two optional actions honor [panel permissions](/1.1.0/configuration#panel-actions-and-permissions). Maximizing a docked group leaves the operating system window size unchanged.

When focus is inside a regular JavaFX tab, panel shortcuts look for an enclosing dock panel. If the tab belongs to the host application outside the workspace, close, minimize and maximize leave the workspace untouched.

## Avoid a conflict with the host application

```java
workspace.setShortcut(DockShortcutAction.CLOSE_ACTIVE_NODE,
    new KeyCodeCombination(KeyCode.W, KeyCombination.SHORTCUT_DOWN,
        KeyCombination.SHIFT_DOWN));
```

Read `getShortcut(action)` for a single binding or `getShortcuts()` for a preferences view. Display the JavaFX key combination's display text so the label matches the platform. Use `clearShortcut(action)` to release a combination to the host and `resetShortcutsToDefaults()` to discard overrides.

Test focus inside a text field, in a second tab and in a floating window. Check the host's accelerators if a command fires twice. Closing is subject to the same [close policy](/1.1.0/closing) as a button. See [DockShortcutAction](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/shortcuts/DockShortcutAction.html).

**JavaDoc** · [setShortcut](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#setShortcut%28org.snapfx.shortcuts.DockShortcutAction,javafx.scene.input.KeyCombination%29) · [clearShortcut](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#clearShortcut%28org.snapfx.shortcuts.DockShortcutAction%29) · [resetShortcutsToDefaults](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#resetShortcutsToDefaults%28%29)
