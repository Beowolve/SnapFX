# Your first IDE layout

import Flow from '@site/src/components/Flow';

import Example from '@site/src/components/Example';

Build an editor with a console underneath and a project tree that spans the left edge. You can run this in the current repository or copy the example into your own application.

## Run it

From a current SnapFX development checkout use `./gradlew :snapfx-core:runDocsExample -Pexample=FirstLayout`. This task was added after the v0.11.0 tag.

In a [separate Gradle or Maven project](/getting-started), save the file below as `src/main/java/org/snapfx/documentation/examples/FirstLayout.java`. Run `./gradlew run` or launch the class with your JavaFX configuration.

<Example name="FirstLayout"/>

## Read the layout from the inside out

1. **Start with one leaf.** Editor becomes the root of the main graph. The name `editor` is the application's stable type key.
2. **Split the editor.** The console targets the editor's bottom edge. A vertical split becomes the new root.
3. **Target the whole group.** Read the root again before placing Project. Targeting Editor instead would leave Console spanning the full width.
4. **Attach the scene.** Build once, assign the scene, initialize with its owning stage and then show it. Work on the FX thread throughout.

<Flow story="tutorial-first-layout"/>

## Check the result

Type into Editor. Drag Console onto the center of Editor to form tabs, then drag it to the outer bottom edge. The editor should keep the text you typed. Relaunching this example resets the layout.

Next, [save the arrangement across launches](/persistence) or [embed it in an existing shell](/dashboard).
