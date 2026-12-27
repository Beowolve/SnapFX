# Settings and defaults

These are starting values for a fresh workspace. Set application defaults before creating windows. After loading a session, read current state back from the workspace before updating the settings UI.

| Concern | Initial value | Change it |
| --- | --- | --- |
| Layout lock | off | `setLocked` |
| Title bars | AUTO | `setTitleBarMode` |
| Close buttons | BOTH | `setCloseButtonMode` |
| Float buttons | BOTH | `setFloatButtonMode` |
| Maximize buttons | AUTO | `setMaximizeButtonMode` |
| Close policy | HIDE | `setDefaultCloseBehavior` |
| Drop overlay | DEFAULT | `setDropVisualizationMode` |
| Sidebar visibility | AUTO | `setSideBarMode` |
| Sidebar panel width | 300 px per side | `setSideBarPanelWidth` |
| Active sidebar icon collapses pinned tool | true | `setCollapsePinnedSideBarOnActiveIconClick` |
| New floating windows on top | true | `setDefaultFloatingAlwaysOnTop` |
| Pin button | AUTO | `setFloatingPinButtonMode` |
| User pin toggle | enabled | `setAllowFloatingPinToggle` |
| Pin while locked | ALLOW | `setFloatingPinLockedBehavior` |
| Snapping | enabled, 12 px | `setFloatingWindowSnappingEnabled`, `setFloatingWindowSnapDistance` |
| Snap targets | screen, main and floating windows | `setFloatingWindowSnapTargets` |
| Theme | Light | `setThemeStylesheet` |
| User-agent integration | AUTO | `setUserAgentThemeMode` |
| Splitter styling | DOCK_ONLY | `setSplitterStyleMode` |
| Language | English | `setLocale` |

## Coordinate titles and close actions

Title bar choices are ALWAYS, NEVER and AUTO. A hidden header removes the place where a title button would appear. Retain a keyboard action or a menu command when hiding controls. A button's visibility is separate from the [close policy](/1.1.1/closing).

### Keep a single panel in a tab

In MainDemo, open **Settings → Layout → Always Tabbed Panels → Choose Panels** and select a panel. For example, select **Project Explorer** to see a single tab immediately. The setting is saved with the layout.

Leave **Title Bar Mode** on **AUTO** to show just the tab. If you still see a second header, check **Panel Title Bars** for an **ALWAYS** override on that panel. In code, use `editor.setAlwaysTabbed(true)` to keep the tab even after the last neighboring tab closes.

## Panel actions and permissions

In MainDemo, open **Settings → Layout → Info action** and choose Console. The compact Info button and its menu item remain available when the layout is locked. The application controls each command's disabled state.

In panel menus, Maximize or Restore follows Float when both are available. Close ends the built-in actions. A separator puts application commands below them.

To offer a command that clears an output area, use `org.snapfx.model.DockPanelAction` with an observable label and disabled state. Here `console` wraps a JavaFX `TextArea`.

```java
TextArea output = (TextArea) console.getContent();
var caption = new SimpleStringProperty("Clear");
console.getPanelActions().add(new DockPanelAction(
    caption, output.textProperty().isEmpty(),
    DockPanelAction.Placement.BOTH, panel -> output.clear()));
console.setMinimizable(false);
console.setMaximizable(true);
```

Use `HEADER` or `MENU` to limit the command to one surface. Updating the caption also updates the button's accessible name. Configure actions and permissions in your [panel factory](/1.1.1/persistence) so restored instances receive them too. When minimization is disabled, a saved sidebar tool returns to the corresponding edge of the main layout.

### Choose where to show panel buttons

In **Settings → Layout**, choose independent placements for Close, Float and Maximize. Changes apply immediately to the main layout and panels inside floating windows. The floating window's own controls stay separate.

| Mode | Placement |
| --- | --- |
| `AUTO` | Title bar for standalone panels and tab header for grouped panels |
| `TAB_ONLY` | Tab headers only |
| `TITLE_ONLY` | Visible panel title bars only |
| `BOTH` | Both locations when present |
| `NEVER` | No button |

For example, show Close once per panel, hide Float and put Maximize only on tab headers. The three mode types are in `org.snapfx.view`.

```java
workspace.setCloseButtonMode(DockCloseButtonMode.AUTO);
workspace.setFloatButtonMode(DockFloatButtonMode.NEVER);
workspace.setMaximizeButtonMode(DockMaximizeButtonMode.TAB_ONLY);
```

Hiding a button leaves other entry points available. To restrict user actions, set `setCloseable(false)`, `setFloatable(false)` or `setMaximizable(false)` on the panel. Maximize switches to Restore when expanded. A panel that already fills its window needs no maximize button.

Double-click a panel header or tab to expand it within its window. Use the same gesture or **Restore** to return. A tab group expands together and every member must allow it. Locking prevents expansion but still lets users restore. Moving or removing a panel ends the expanded view. A saved layout always contains the full tree.

Use `workspace.getDockGraph().toggleMaximize(editor)` for a main panel or the owning floating window's graph for a floating panel. Observe `maximizedElementProperty()` to synchronize application controls. Provide a [shortcut](/1.1.1/shortcuts) if you hide title bars.

## Set proportions

For a root split with two children, use `workspace.setRootSplitRatios(0.25, 0.75)`. Supply one ratio per child and check the boolean result. To move one divider in an existing split, use `split.setDividerPosition(0, 0.25)`. Both calls update the visible layout. Child size constraints can limit how far the divider moves.

Choose the split that directly separates the panels. For example, if two panels sit side by side above a full-width console, the root split controls the console's height. Call `workspace.setSplitRatios(topSplit, 1, 3)` on the horizontal split above it to give the left panel a quarter of the width. Setting a maximum width on the content alone can leave empty space inside its panel.

Compare [shortcut defaults](/1.1.1/shortcuts), [sidebar state](/1.1.1/sidebars), [theme integration](/1.1.1/themes) and [SnapFX](https://snapfx.org/api-versions/1.1.1/org.snapfx/org/snapfx/SnapFX.html).

**JavaDoc** · [setRootSplitRatios](https://snapfx.org/api-versions/1.1.1/org.snapfx/org/snapfx/SnapFX.html#setRootSplitRatios%28double...%29) · [setSplitRatios](https://snapfx.org/api-versions/1.1.1/org.snapfx/org/snapfx/SnapFX.html#setSplitRatios%28org.snapfx.model.DockSplitPane,double...%29)
