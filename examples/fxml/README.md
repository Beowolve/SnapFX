# FXML counter

Use JDK 21. Clone https://github.com/Beowolve/SnapFX at tag `v0.11.0` and run
`./gradlew :snapfx-core:publishToMavenLocal` there once. From the extracted
project run `./gradlew run` or `.\gradlew.bat run` on Windows.

Increment the count, close Counter with its header button and select Restore counter.
The new FXML controller reads the same count from the application model.
The repository checkout uses the root wrapper with `-p examples/fxml`.
