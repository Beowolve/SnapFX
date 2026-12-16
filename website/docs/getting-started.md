# Install SnapFX

Use **JDK 21** and **JavaFX 21**. These instructions target the **v0.11.0** preview. Maven Central publication is planned for 1.0. If you only want to explore, [download a packaged demo](/gallery).

## Install the library locally

Check `java -version` and `JAVA_HOME` first. Use a JDK without bundled JavaFX to avoid mixing two runtimes. From a terminal with Git installed, run the following once. On Windows use `.\gradlew.bat` in place of `./gradlew`.

```bash
git clone --branch v0.11.0 https://github.com/Beowolve/SnapFX.git
cd SnapFX
./gradlew :snapfx-core:publishToMavenLocal
```

You should see `BUILD SUCCESSFUL`. The wrapper installs the library, POM and Gradle metadata under your local Maven repository. Keep the tag checkout for the [runnable tutorials](/tutorial-first-layout). For the next steps switch to **your own project**.

## Start with a complete project

After installing the preview locally, extract one ZIP into a new directory. Set `JAVA_HOME` to JDK 21. Run the command from the directory containing the build file.

| Project | Windows | macOS and Linux |
| --- | --- | --- |
| [Gradle editor](/downloads/gradle.zip) | `.\gradlew.bat run` | `./gradlew run` |
| [Maven editor](/downloads/maven.zip) | `mvn compile javafx:run` | `mvn compile javafx:run` |
| [FXML counter](/downloads/fxml.zip) | `.\gradlew.bat run` | `./gradlew run` |

Both editors put Console below Editor. Drag its header to the right edge to check docking. The Gradle projects include the wrapper. The Maven project needs Maven 3.9. The [FXML guide](/fxml) walks through controller injection and restoration.

## Gradle Kotlin DSL

Use this in `build.gradle.kts`. The OpenJFX plugin selects native libraries for your platform. Limit local resolution to the SnapFX group so that unrelated local artifacts cannot shadow Central.

```kotlin
plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

repositories {
    mavenLocal { content { includeGroup("org.snapfx") } }
    mavenCentral()
}

javafx {
    version = "21.0.13.1"
    modules("javafx.controls")
}

dependencies {
    implementation("org.snapfx:snapfx-core:0.11.0")
}

application {
    mainClass.set("org.snapfx.documentation.examples.FirstLayout")
}
```

## Maven

Add this inside `<dependencies>` in a JavaFX application's `pom.xml` with compiler release 21. Maven reads your local repository by default. Keep the same repository location if you use custom Maven settings.

```xml
<dependency>
    <groupId>org.snapfx</groupId>
    <artifactId>snapfx-core</artifactId>
    <version>0.11.0</version>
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

**Next:** [Copy and run the first layout](/tutorial-first-layout). If resolution fails, [check the tag, repository and JavaFX configuration](/troubleshooting).
