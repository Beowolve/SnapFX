plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

repositories {
    mavenLocal { content { includeGroup("org.snapfx") } }
    mavenCentral()
}

java { toolchain.languageVersion.set(JavaLanguageVersion.of(21)) }

javafx {
    version = "21.0.13.1"
    modules("javafx.controls", "javafx.fxml")
}

val snapfxVersion = providers.gradleProperty("snapfxVersion").orElse("0.11.0")
dependencies {
    implementation("org.snapfx:snapfx-core:${snapfxVersion.get()}")
}

application {
    mainModule.set("example")
    mainClass.set("example.CounterApp")
}
