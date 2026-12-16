# Install SnapFX

Use **JDK 21** and **JavaFX 21**. The examples use **SnapFX v1.0.0** from Maven Central. To explore without a build, [download a packaged demo](/1.0.0/gallery).

## Start with a complete project

Extract one ZIP into a new directory. Set `JAVA_HOME` to JDK 21. Run the command from the directory containing the build file.

| Project | Windows | macOS and Linux |
| --- | --- | --- |
| [Gradle editor](/downloads/1.0.0/gradle.zip) | `.\gradlew.bat run` | `./gradlew run` |
| [Maven editor](/downloads/1.0.0/maven.zip) | `mvn compile javafx:run` | `mvn compile javafx:run` |
| [FXML counter](/downloads/1.0.0/fxml.zip) | `.\gradlew.bat run` | `./gradlew run` |

Both editors put Console below Editor. Drag its header to the right edge to check docking. The Gradle projects include the wrapper. The Maven project needs Maven 3.9. The [FXML guide](/1.0.0/fxml) walks through controller injection and restoration.

## Gradle Kotlin DSL

Use this in `build.gradle.kts`. The OpenJFX plugin selects native libraries for your platform.

```kotlin
plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

repositories {
    mavenCentral()
}

javafx {
    version = "21.0.13.1"
    modules("javafx.controls")
}

dependencies {
    implementation("org.snapfx:snapfx-core:1.0.0")
}

application {
    mainClass.set("org.snapfx.documentation.examples.FirstLayout")
}
```

## Maven

Add this inside `<dependencies>` in a JavaFX application's `pom.xml` with compiler release 21.

```xml
<dependency>
    <groupId>org.snapfx</groupId>
    <artifactId>snapfx-core</artifactId>
    <version>1.0.0</version>
</dependency>
```

Use `mvn compile` to check resolution. Keep your JavaFX launch configuration, changing its main class to `org.snapfx.documentation.examples.FirstLayout` for the tutorial. A project already configured with the JavaFX Maven plugin can run `mvn javafx:run`.

## Modular applications

Skip this section for a non-modular app. Place `module-info.java` directly in `src/main/java`. Export the package containing your Application subclass to JavaFX Graphics.

```java title="module-info.java"
module example {
    requires org.snapfx;
    exports org.snapfx.documentation.examples to javafx.graphics;
}
```

In modular Gradle projects add `mainModule.set("example")` to the application block. SnapFX makes Base, Graphics and Controls readable transitively. Declare additional JavaFX modules such as FXML yourself. Gson is a runtime dependency. Keep JavaFX on the module path even if your own classes use the classpath.

**Next:** [Copy and run the first layout](/1.0.0/tutorial-first-layout). If resolution fails, [check the tag, repository and JavaFX configuration](/1.0.0/troubleshooting).
