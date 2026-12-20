# Docking and drop zones

import Walkthrough from '@site/src/components/Walkthrough';

import Docking from '@site/src/components/Docking';

The **target** determines the region to change. The **position** determines how to divide it. Move Console in the diagram below. Select Tab to share the editor area or Lock to disable rearrangement.

<Docking/>

## Choose the target

Drag and drop a panel by its header. Pause over the intended target to check the highlighted area before releasing.

```java
DockNode editor = workspace.dock(new TextArea(), "Editor");
DockNode console = workspace.dock(new TextArea(), "Console",
    editor, DockPosition.BOTTOM);
workspace.dock(new ListView<>(), "Tasks", console, DockPosition.CENTER);
```

| Position | Result |
| --- | --- |
| LEFT or RIGHT | Split the target horizontally. The new panel goes before or after it. |
| TOP or BOTTOM | Stack panels vertically. |
| CENTER | Group the panel and target as tabs. |

To span a group, pass `workspace.getDockGraph().getRoot()` instead of a leaf. Get the current root after each change. When moving a panel within a two-panel split, dropping at the bottom of the whole split and dropping at the bottom of the remaining panel give the same order. With three panels the choice can change which siblings keep their original space.

## Read the overlay

<Walkthrough name="Docking" />

Drag a header or tab over another panel. Look at the **extent** of the highlighted region. A full-width edge belongs to a larger target. A narrow edge belongs to a single tool. Drop in the center to form a tab group. Drag along the tab strip to reorder. Press Escape to cancel.

In MainDemo use **Settings → Drop Visualization**. Start with DEFAULT. For debugging use ALL_ZONES, then compare SUBTREE (active subtree), ACTIVE_ONLY (indicator only) and OFF (hide visuals). OFF changes feedback. Use the layout lock to disable dragging.

```java
workspace.setDropVisualizationMode(DockDropVisualizationMode.ACTIVE_ONLY);
workspace.setLocked(true);
```

## Reorder tabs

<Walkthrough name="Tabs" />

## Expand a panel or tab group

Double-click the title bar or a tab to expand the region within its window. Double-click again to restore the previous split sizes. A tab group expands together and every member must allow it. Use [panel settings](/1.1.0/configuration) to keep a tab when only one member remains.

## Lock the layout

<Walkthrough name="Lock" />

The lock propagates to floating layouts. It does not make an editor read-only. Control editing permissions in your application. Compare the [recorded interaction](/1.1.0/gallery) and [DockDropVisualizationMode](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/dnd/DockDropVisualizationMode.html).

Locking prevents expansion but allows restoring an expanded group. Application commands such as MainDemo’s Info action keep their own disabled state.

**JavaDoc** · [dock](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#dock%28javafx.scene.Node,java.lang.String%29) · [setDropVisualizationMode](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#setDropVisualizationMode%28org.snapfx.dnd.DockDropVisualizationMode%29) · [setLocked](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#setLocked%28boolean%29)
