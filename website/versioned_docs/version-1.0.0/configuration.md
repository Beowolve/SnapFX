# Settings and defaults

These are starting values for a fresh workspace. Set application defaults before creating windows. After loading a session, read current state back from the workspace before updating the settings UI.

| Concern | Initial value | Change it |
| --- | --- | --- |
| Layout lock | off | `setLocked` |
| Title bars | AUTO | `setTitleBarMode` |
| Close buttons | BOTH | `setCloseButtonMode` |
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

Title bar choices are ALWAYS, NEVER and AUTO. Close buttons can be TAB_ONLY, TITLE_ONLY or BOTH. A hidden header removes the place where a title button would appear. Retain a keyboard action or a menu command when hiding controls. A button's visibility is separate from the [close policy](/1.0.0/closing).

## Set proportions

Once a root split has two children, try `workspace.setRootSplitRatios(0.25, 0.75)`. Supply one ratio per child. Check the boolean result. For a nested split use `setSplitRatios(split, ...)`. Minimum sizes of child controls can constrain the rendered result.

Compare [shortcut defaults](/1.0.0/shortcuts), [sidebar state](/1.0.0/sidebars), [theme integration](/1.0.0/themes) and [SnapFX](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/SnapFX.html).

**JavaDoc** · [setRootSplitRatios](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/SnapFX.html#setRootSplitRatios%28double...%29) · [setSplitRatios](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/SnapFX.html#setSplitRatios%28org.snapfx.model.DockSplitPane,double...%29)
