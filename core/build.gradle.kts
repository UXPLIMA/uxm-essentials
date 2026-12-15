plugins {
    id("uxm.java")
}

dependencies {
    api(project(":api"))
}

class RepositoryRootArgument(
    @get:Internal val root: File,
) : CommandLineArgumentProvider {
    override fun asArguments(): Iterable<String> = listOf("-Duxm.repositoryRoot=${root.absolutePath}")
}

tasks.test {
    jvmArgumentProviders.add(RepositoryRootArgument(rootDir))
    inputs
        .files(fileTree(rootDir) { include("*/src/main/java/**/*.java") })
        .withPropertyName("allMainSources")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    inputs
        .files(
            fileTree(rootDir) { include("docs/user/*.md") },
            rootDir.resolve("bukkit-adapter/src/main/resources/messages/messages_en.conf"),
        ).withPropertyName("referenceInputs")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

tasks.register<Test>("generateReference") {
    description = "Writes the command, permission and placeholder reference under docs/user from the catalogues."
    group = "documentation"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    useJUnitPlatform()
    filter { includeTestsMatching("com.uxplima.uxmessentials.docs.ReferencePagesTest") }
    jvmArgumentProviders.add(RepositoryRootArgument(rootDir))
    systemProperty("uxm.writeReference", "true")
    outputs.upToDateWhen { false }
}

tasks.register<JavaExec>("guardBench") {
    description = "Times guard protection checks against a naive scan of every region."
    group = "verification"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.uxplima.uxmessentials.guard.GuardBench")
}
