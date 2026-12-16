plugins {
    java
    alias(libs.plugins.jgitver)
    alias(libs.plugins.javafx)
}

group = "org.snapfx"
val javafxModules = listOf("javafx.controls")
val javaVersion = JavaVersion.VERSION_21

jgitver {
    strategy("CONFIGURABLE")
    autoIncrementPatch(true)
    useDistance(true)
    useGitCommitID(true)
    gitCommitIDLength(7)
    nonQualifierBranches("main,master")
    regexVersionTag("v(.*)")
}

repositories {
    mavenCentral()
}

providers.gradleProperty("releaseTag").orNull?.let { tag ->
    check(tag == "v${project.version}") {
        "Release tag $tag does not match Gradle version ${project.version}. Check annotated tags and Git history."
    }
}

allprojects {
    group = rootProject.group
    version = rootProject.version
}

subprojects {
    repositories {
        mavenCentral()
    }
}

if (providers.gradleProperty("coverage").isPresent) {
    apply(from = "gradle/coverage.gradle.kts")
}

java {
    sourceCompatibility = javaVersion
    targetCompatibility = javaVersion
    modularity.inferModulePath.set(true)
}

// JavaFX Configuration
javafx {
    version = libs.versions.javafx.runtime.get()
    modules(*javafxModules.toTypedArray())
}
