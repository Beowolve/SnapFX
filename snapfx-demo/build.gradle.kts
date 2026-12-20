plugins {
    application
    alias(libs.plugins.javafx)
    alias(libs.plugins.beryx.jlink)
}

val javafxModules = listOf("javafx.controls")
val javaVersion = JavaVersion.VERSION_21
val normalizedJPackageVersion = Regex("""^v?(\d+\.\d+\.\d+)""")
    .find(project.version.toString())
    ?.groupValues?.get(1)
    ?: "1.0.0"
val jpackageIconFileName = when {
    System.getProperty("os.name").lowercase().contains("win") -> "snapfx.ico"
    System.getProperty("os.name").lowercase().contains("mac") -> "snapfx.icns"
    else -> "snapfx.png"
}
val jpackageIconFile = layout.projectDirectory.file("src/main/resources/images/$jpackageIconFileName").asFile

java {
    sourceCompatibility = javaVersion
    targetCompatibility = javaVersion
    modularity.inferModulePath.set(true)
}

javafx {
    version = libs.versions.javafx.runtime.get()
    modules(*javafxModules.toTypedArray())
}

val validatedCoreJar = providers.gradleProperty("validatedCoreJar")

dependencies {
    if (validatedCoreJar.isPresent) {
        val candidate = file(validatedCoreJar.get())
        check(candidate.isFile) { "Missing validated core JAR: $candidate" }
        implementation(files(candidate))
    } else {
        implementation(project(":snapfx-core"))
    }
    implementation(libs.gson)
    implementation(libs.atlantafx.base)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.testfx.core)
    testImplementation(libs.testfx.junit5)
    testImplementation(libs.hamcrest)
    testRuntimeOnly(libs.junit.platform.launcher)
}

application {
    mainClass.set("org.snapfx.demo.MainDemo")
    mainModule.set("org.snapfx.demo")
}

tasks.register<JavaExec>("captureMainDemoScreenshot") {
    group = "documentation"
    description = "Launches MainDemo and updates docs/images/main-demo.png"

    mainClass.set("org.snapfx.demo.tools.MainDemoScreenshotGenerator")
    classpath = sourceSets.main.get().runtimeClasspath

    val outputPath = (project.findProperty("snapfxScreenshotOutput") as String?)
        ?: "docs/images/main-demo.png"
    args(rootProject.layout.projectDirectory.file(outputPath).asFile.absolutePath)
}

tasks.register<JavaExec>("captureMainDemoGif") {
    group = "documentation"
    description = "Launches MainDemo, performs scripted interactions, and updates docs/images/main-demo.gif"

    // Keep classpath launch parity with screenshot capture to ensure demo icon resources resolve consistently.
    mainClass.set("org.snapfx.demo.tools.MainDemoGifGenerator")
    classpath = sourceSets.main.get().runtimeClasspath

    val outputPath = (project.findProperty("snapfxGifOutput") as String?)
        ?: "docs/images/main-demo.gif"
    args(rootProject.layout.projectDirectory.file(outputPath).asFile.absolutePath)
}

tasks.register<JavaExec>("renderShowcase") {
    group = "documentation"
    description = "Render both showcase editions and their shared poster from recorded clips."
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("org.snapfx.demo.tools.ShowcaseFilm")
    workingDir = rootProject.projectDir
    systemProperty("java.awt.headless", "true")
    args(providers.gradleProperty("showcaseEncoder").getOrElse("ffmpeg"),
        providers.gradleProperty("showcaseVersion").getOrElse(""),
        rootProject.layout.buildDirectory.dir("showcase-render").get().asFile.absolutePath,
        providers.gradleProperty("showcaseMusic").getOrElse("window-seat"))
}

tasks.register<JavaExec>("captureDockingPreview") {
    group = "documentation"
    description = "Moves the real pointer to record a documentation scenario. Press Escape to cancel."
    systemProperty("user.language", "en")
    systemProperty("user.country", "US")
    mainClass.set("org.snapfx.demo.tools.DockingPreview")
    val runtime = sourceSets.test.get().runtimeClasspath
    val fx = runtime.filter { it.name.startsWith("javafx-") && it.extension == "jar" }
    classpath = runtime.minus(fx)
    jvmArgs("--module-path", fx.asPath, "--add-modules", javafxModules.joinToString(","))
    args(rootProject.layout.buildDirectory.dir("docking-preview").get().asFile.absolutePath,
        providers.gradleProperty("mediaScenario").getOrElse("Docking"),
        providers.gradleProperty("mediaMode").getOrElse("video"))
}

tasks.register<JavaExec>("runSimpleExample") {
    group = "application"
    description = "Runs SimpleExample via module launch (includes JavaFX runtime + snapfx.css)"

    mainModule.set("org.snapfx.demo")
    mainClass.set("org.snapfx.demo.SimpleExample")
    classpath = sourceSets.main.get().runtimeClasspath
}

tasks.register<Zip>("packageJPackageImageZip") {
    group = "distribution"
    description = "Creates a ZIP archive from the jpackage app image for demo distribution testing."
    dependsOn("jpackageImage")

    val appImageDir = layout.buildDirectory.dir("jpackage")
    from(appImageDir)
    archiveBaseName.set("snapfx-demo-jpackage-image")
    archiveVersion.set(project.version.toString())
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
}

jlink {
    options = listOf("--strip-debug", "--compress=zip-6", "--no-header-files", "--no-man-pages")
    launcher {
        name = "snapfx-demo"
    }
    jpackage {
        appVersion = normalizedJPackageVersion
        imageName = "SnapFX-Demo"
        installerName = "SnapFX-Demo"
        skipInstaller = true
        if (jpackageIconFile.exists()) {
            icon = jpackageIconFile.absolutePath
        }
    }
}

// Compile the published fragments with the demo's existing JavaFX and AtlantaFX dependencies.
val guideSnippets = tasks.register("generateGuideSnippets") {
    val guides = rootProject.fileTree("website/docs") { include("*.md") }
    val template = rootProject.file("website/tests/GuideSnippets.java.template")
    val output = layout.buildDirectory.dir("generated/guideSnippets")
    inputs.files(guides, template)
    outputs.dir(output)
    doLast {
        val fence = Regex("(?ms)^```java[^\\r\\n]*\\R(.*?)^```")
        val methods = guides.sortedBy { it.name }.flatMap { guide ->
            val name = guide.nameWithoutExtension.replace("-", "_")
            fence.findAll(guide.readText()).filterNot { it.groupValues[1].trimStart().startsWith("module ") }.mapIndexed { index, match ->
                val body = match.groupValues[1].trim().prependIndent("        ")
                "    void ${name}_$index() throws Exception {\n$body\n    }"
            }.toList()
        }
        check(methods.isNotEmpty()) { "No Java snippets found in website/docs" }
        val target = output.get().file("MyApp.java").asFile
        target.parentFile.mkdirs()
        target.writeText(template.readText().replace("    // SNIPPETS", methods.joinToString("\n\n")))
    }
}

sourceSets.test { java.srcDir(guideSnippets) }

tasks.test {
    if (validatedCoreJar.isPresent) {
        systemProperty("validatedCoreJar", file(validatedCoreJar.get()).canonicalPath)
    }
    useJUnitPlatform()

    // Keep project/tests on classpath, but load JavaFX as named modules to avoid
    // "Unsupported JavaFX configuration: classes were loaded from 'unnamed module'".
    val javafxJars = classpath.filter { file ->
        file.name.startsWith("javafx-") && file.name.endsWith(".jar")
    }
    if (!javafxJars.isEmpty) {
        classpath = classpath.minus(javafxJars)
        jvmArgs(
            "--module-path", javafxJars.asPath,
            "--add-modules", javafxModules.joinToString(","),
            // TestFX reflects into JavaFX internals during setup/cleanup.
            "--add-exports", "javafx.graphics/com.sun.javafx.application=ALL-UNNAMED",
            "--add-opens", "javafx.graphics/com.sun.javafx.application=ALL-UNNAMED",
            "--add-exports", "javafx.graphics/com.sun.glass.ui=ALL-UNNAMED"
        )
    }
}
