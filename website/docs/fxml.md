# FXML panels and controllers

import Example from '@site/src/components/Example';

Load each panel with JavaFX's `FXMLLoader`. SnapFX docks the resulting root node. The application owns the controller and the data it displays.

[Download the FXML counter](/downloads/fxml.zip) after [checking the installation instructions](/getting-started). Extract the project and run `./gradlew run` or `.\gradlew.bat run`. Click **Increment** twice, close **Counter** and click **Restore counter**. Expect **Count: 2** in the newly loaded view.

## Open the controller package

Add `javafx.fxml` alongside `javafx.controls` in the OpenJFX Gradle plugin. Enable reflective access only for the package with the injected fields and handlers.

```java
module example {
    requires org.snapfx;
    requires javafx.fxml;
    exports example to javafx.graphics;
    opens example to javafx.fxml;
}
```

## Inject dependencies

Place `counter.fxml` at `src/main/resources/example/counter.fxml`, next to the compiled controller on the module path. The file names its controller with `fx:controller="example.CounterController"`. Create a loader for each panel on the JavaFX application thread. The controller factory passes the same application-owned integer property to each new controller.

<Example name="CounterController"/>

<details>
<summary>See the loader and both factories in CounterApp.createPanel</summary>

<Example name="CounterApp"/>

</details>

This factory handles one controller type. For more types, dispatch on the requested class. If you supply a controller instance with `setController`, omit `fx:controller`. Handle `IOException` at the loading boundary. A missing resource usually means the filename, case or resource directory differs from the lookup path.

## Restore a panel

Register `workspace.setNodeFactory(this::createPanel)` before calling `loadLayout`. The SnapFX factory receives the stable key `counter` and creates a fresh view. The JavaFX controller factory receives a Java class. [Layout JSON](/persistence) stores placement. Save the count separately if it must survive a process restart.

## Release bindings

| Operation | Controller lifetime |
| --- | --- |
| Hide and restore | Keep the existing instance and bindings. |
| Cancel a close request | Keep the instance. |
| Accept a close with REMOVE | Dispose bindings and subscriptions in `setOnCloseHandled` for each removed node. |
| Direct removal or replacement | Dispose application-owned resources explicitly when retiring the view. |

The counter unbinds its label when removed. The restore button only loads a snapshot after removal. If your application uses `Node.userData` for something else, store the controller reference in your own view model instead. See [close decisions](/closing) for cancellation and multiple panels.
