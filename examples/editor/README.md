# Dockable editor

Use JDK 21. For the preview, clone https://github.com/Beowolve/SnapFX at tag
`v0.11.0` and run `./gradlew :snapfx-core:publishToMavenLocal` in that checkout.
Use `gradlew.bat` on Windows. Return to this directory.

- Gradle distribution (build.gradle.kts) — run `./gradlew run` or `.\gradlew.bat run` on Windows.
- Maven distribution (pom.xml) — run `mvn compile javafx:run` with Maven 3.9 and JDK 21.

Drag Console by its header to the right of Editor. Both panels should remain visible.
When running from the source repository, use the repository Gradle wrapper with
`-p examples/editor` or use Maven directly.
