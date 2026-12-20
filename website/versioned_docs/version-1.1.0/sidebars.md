# Sidebars and pinning

import Walkthrough from '@site/src/components/Walkthrough';

A sidebar keeps an occasional tool available without reserving the same space as a permanent split. Choose the left or right side. Keep a second tool docked while trying this example.

```java
workspace.setSideBarMode(DockSideBarMode.AUTO);
workspace.pinToSideBar(project, Side.LEFT);
workspace.setSideBarPanelWidth(Side.LEFT, 280);
workspace.pinOpenSideBar(Side.LEFT);
```

Use `setMinimizable(false)` on a panel to block moves to either sidebar, including drag and drop. This leaves [closing and hiding](/1.1.0/closing) independent. If the factory disallows a saved sidebar placement, the panel returns to the corresponding edge of the main layout.

## Three independent choices

<Walkthrough name="Sidebars" />

| Action | What changes |
| --- | --- |
| `pinToSideBar(project, Side.LEFT)` | Moves the tool into the left strip |
| `pinOpenSideBar(Side.LEFT)` | Keeps the panel open |
| `collapsePinnedSideBar(Side.LEFT)` | Releases the open state without restoring the tool |
| `restoreFromSideBar(project)` | Returns the tool to the docking layout |

Use `getSideBarNodes(Side.LEFT)` to populate a list of tools and `getPinnedSide(project)` to select the corresponding side in your UI. The default width is 300 px per side. Read it with `getSideBarPanelWidth(side)` when rebuilding the settings view.

Choose AUTO to show populated strips, ALWAYS to reserve a visible strip, or NEVER to hide it. Check `isPinnedToSideBar(project)` separately from `isSideBarPinnedOpen(Side.LEFT)`. The first is about tool membership, the second about the side.

Use `setCollapsePinnedSideBarOnActiveIconClick(true)` if clicking an active icon should collapse a pinned panel. Disable layout lock before moving or restoring tools. A width is associated with a side, so switching tools can retain the panel width.

**Try it:** In MainDemo move Project Explorer to the left strip, open it, toggle the pin and click back in the editor. Compare with the [sidebar recording](/1.1.0/gallery) and [DockSideBarMode](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/sidebar/DockSideBarMode.html).

**JavaDoc** · [pinToSideBar](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#pinToSideBar%28org.snapfx.model.DockNode,javafx.geometry.Side%29) · [restoreFromSideBar](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#restoreFromSideBar%28org.snapfx.model.DockNode%29) · [pinOpenSideBar](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#pinOpenSideBar%28javafx.geometry.Side%29)
