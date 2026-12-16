// Only the opt-in report build instruments tests. Both tools are self-contained.
val versionCatalog = extensions.getByType<VersionCatalogsExtension>().named("libs")
val jacocoVersion = versionCatalog.findVersion("jacoco").get().requiredVersion
val agent = configurations.create("coverageAgent") { isTransitive = false }
val cli = configurations.create("coverageCli") { isTransitive = false }
dependencies {
    add(agent.name, "org.jacoco:org.jacoco.agent:$jacocoVersion:runtime")
    add(cli.name, "org.jacoco:org.jacoco.cli:$jacocoVersion:nodeps")
}

val coverageDir = layout.buildDirectory.dir("reports/coverage").get().asFile
val core = project(":snapfx-core")
val suites = listOf(core, project(":snapfx-demo"))
val executionData = suites.map { suite ->
    val data = coverageDir.resolve("${suite.name}.exec")
    suite.tasks.withType<Test>().matching { it.name == "test" }.configureEach {
        inputs.files(agent)
        outputs.file(data)
        jvmArgumentProviders.add(CommandLineArgumentProvider {
            listOf("-javaagent:${agent.singleFile}=destfile=$data,append=false,includes=org.snapfx.*")
        })
    }
    data
}

tasks.register<JavaExec>("jacocoTestReport") {
    group = "verification"
    description = "Report core line and branch coverage across core and demo tests."
    dependsOn(suites.map { "${it.path}:test" })
    classpath = cli
    mainClass.set("org.jacoco.cli.internal.Main")
    args("report")
    args(executionData)
    args("--name", "SnapFX Core", "--encoding", "UTF-8")
    args("--classfiles", core.layout.buildDirectory.dir("classes/java/main").get().asFile)
    args("--sourcefiles", core.file("src/main/java"))
    args("--html", coverageDir.resolve("html"), "--xml", coverageDir.resolve("core.xml"))
}
