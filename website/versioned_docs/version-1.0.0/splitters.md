# Splitter styles

import Walkthrough from '@site/src/components/Walkthrough';

Since 0.11.0, you can choose how much of a scene shares SnapFX's compact divider style. The left divider below separates docked panels. The right divider belongs to a regular JavaFX SplitPane inside Workspace. Each capture shows the hover state on both dividers for comparison.

```java
workspace.setSplitterStyleMode(DockSplitterStyleMode.SCENE_WIDE);
```

## NATIVE

Let the active JavaFX theme style both dividers. Choose this when the host already supplies a complete SplitPane skin or stylesheet.

![Both dividers use the standard JavaFX skin](/img/native.png)

## DOCK_ONLY · default

Keep the compact gradient and accent hover for docking dividers. Split panes provided by editors or plugins keep their own theme.

![Only the left docking divider has the accent highlight](/img/dock.png)

## SCENE_WIDE

Use the compact style on ordinary split panes in the managed scene too. Check nested controls, especially those with custom CSS.

![Both the docking divider and the inner SplitPane have blue highlights](/img/scene.png)

## Verify a theme

<Walkthrough name="Splitters" />

Use **MainDemo → Settings → Splitter Style**. Compare horizontal and vertical splits at rest and on hover, then switch to Dark. Use `getSplitterStyleMode()` for your own settings UI. The mode controls appearance independently of [layout locking](/1.0.0/docking).

See [DockSplitterStyleMode](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/DockSplitterStyleMode.html) and the [CSS reference](/1.0.0/css).

**JavaDoc** · [setSplitterStyleMode](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/SnapFX.html#setSplitterStyleMode%28org.snapfx.DockSplitterStyleMode%29) · [getSplitterStyleMode](https://snapfx.org/api-versions/1.0.0/org.snapfx/org/snapfx/SnapFX.html#getSplitterStyleMode%28%29)
