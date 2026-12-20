# Floating windows and snapping

import Walkthrough from '@site/src/components/Walkthrough';

import Flow from '@site/src/components/Flow';

Use a floating window for a tool that needs another screen. Its layout can contain several panels and has its own graph. The original workspace still coordinates shortcuts, styling and persistence.

## Float and reattach

<Walkthrough name="Floating" />

<Flow story="floating"/>

```java
DockFloatingWindow tools = workspace.floatNode(console);
workspace.attachFloatingWindow(tools);
```

Try these calls from separate menu actions so the user can work in the window between them. To start at a chosen screen location use `floatNode(console, 160.0, 100.0)`. Reattach the window as a group. Use `getFloatingWindows()` to list live windows instead of holding a window reference across a layout reload.

Set `console.setFloatable(false)` to restrict interactive floating. Explicit `floatNode` calls can still float that panel. Check your application's policy before offering a menu command.

Maximize on a panel expands it inside the floating layout. The outer window’s maximize button resizes the operating system window. [Panel button modes](/1.1.0/configuration) control the inner headers.

## Control snapping

<Walkthrough name="Snapping" />

```java
workspace.setFloatingWindowSnappingEnabled(true);
workspace.setFloatingWindowSnapDistance(12);
workspace.setFloatingWindowSnapTargets(EnumSet.of(
    DockFloatingSnapTarget.SCREEN,
    DockFloatingSnapTarget.MAIN_WINDOW));
```

This configuration omits other floating windows. Include FLOATING_WINDOWS to restore the third default target. Move or resize near an edge. A larger distance makes alignment easier but may interfere with fine placement. Snapping aligns a window without merging its graph.

## Keep a palette on top

```java
workspace.setOnFloatingPinChanged(event ->
    System.out.println(event.source() + " → " + event.alwaysOnTop()));
for (DockFloatingWindow window : workspace.getFloatingWindows()) {
    workspace.setFloatingWindowAlwaysOnTop(window, true);
}
```

This affects open windows. Use `setOnFloatingPinChanged(null)` when the consumer is disposed. Before replacing a workspace, use `closeFloatingWindows(true)` to bring tools back into the main layout. Passing false closes the windows without attaching their tools.

Set `setDefaultFloatingAlwaysOnTop(false)` before creating windows if the application should not keep them above other windows. Use `setAllowFloatingPinToggle(false)` to remove the user's ability to change that setting. The floating window pin controls stacking. A sidebar pin controls expansion.

**Try it:** In MainDemo float two tools, compare Screen, Main Window and Floating under Snap Targets, then adjust Snap Distance. Save, relaunch and [restore](/1.1.0/persistence). See [DockFloatingWindow](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/floating/DockFloatingWindow.html) and [DockFloatingSnapTarget](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/floating/DockFloatingSnapTarget.html).

**JavaDoc** · [floatNode](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#floatNode%28org.snapfx.model.DockNode%29) · [attachFloatingWindow](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#attachFloatingWindow%28org.snapfx.floating.DockFloatingWindow%29) · [setFloatingWindowSnapTargets](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#setFloatingWindowSnapTargets%28java.util.Set%29)
