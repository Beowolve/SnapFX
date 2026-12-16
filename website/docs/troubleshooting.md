# Troubleshooting

import Walkthrough from '@site/src/components/Walkthrough';

## The build cannot resolve snapfx-core

Check the installed version under `~/.m2/repository/org/snapfx/snapfx-core`. Building the main branch can produce a development suffix. Install the [annotated release tag](/getting-started) and match the consumer version exactly. Check that Gradle consults the local repository and Maven uses the same home directory.

## JavaFX packages or native libraries are missing

Compare `java -version` with `./gradlew --version` or `mvn -version`. Use JDK 21. For Gradle check both the OpenJFX plugin and its controls module. Use `./gradlew dependencies --configuration runtimeClasspath` or `mvn dependency:tree`. Avoid mixing a bundled runtime with different downloaded modules.

If JavaFX reports an unnamed module warning, put the JavaFX libraries on the module path. For a modular application, verify the exported launch package and `requires org.snapfx;`.

## A drop does nothing

Check `isLocked()`, the selected target and whether the operation would change the current order. Try ALL_ZONES. Reproduce in MainDemo with **Debug** and **Drag HUD** and compare the selected target with the graph. Use 0.11.0 or later for the two-panel edge fix.

## A restored tool is missing

Check the saved type key, factory registration and whether the factory returned a fresh control. A placeholder can indicate a missing tool provider. Inspect `DockLayoutLoadException.getLocation()` on invalid input. Keep the original file and try [a default workspace](/examples#reset-a-workspace).

## Theme or divider changes are inconsistent

Verify the application's user-agent stylesheet and call `refreshUserAgentThemeIntegration()` after an external change. Test the same pane with local overrides removed. A regular SplitPane deliberately keeps its original style in DOCK_ONLY. [Compare the screenshots](/splitters).

## The UI stalls or JavaFX reports a thread exception

Move long I/O off the FX thread. Route model and bound-property updates back to it. Do not wait on a worker that is itself waiting for JavaFX. Review [localization bindings](/localization#thread-safety).

## Inspect a running graph

<Walkthrough name="Debug" />

```java
Stage inspector = new Stage();
inspector.setScene(new Scene(workspace.createGraphDebugView(), 680, 460));
inspector.show();
```

Watch for a split collapsing or the selected target changing. The graph view pauses observation when detached. Close the inspector when done.

To see drag feedback in context, wrap the layout once at startup with `new StackPane(workspace.buildLayout(), workspace.createDebugOverlay())`. The mouse-transparent overlay observes active drags while attached. Remove it when diagnosis is complete.

For a bug report include OS, JDK, JavaFX, SnapFX version, theme and the shortest repeatable steps. Remove private document data from any snapshot before [opening an issue](https://github.com/Beowolve/SnapFX/issues).

**JavaDoc** · [createGraphDebugView](https://snapfx.org/api/org.snapfx/org/snapfx/SnapFX.html#createGraphDebugView%28%29) · [createDebugOverlay](https://snapfx.org/api/org.snapfx/org/snapfx/SnapFX.html#createDebugOverlay%28%29)
