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
        .file(rootDir.resolve("bukkit-adapter/src/main/resources/messages/messages_en.conf"))
        .withPropertyName("referenceInputs")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

tasks.register<JavaExec>("generateReference") {
    description = "Writes the command, permission and placeholder pages of the manual to build/reference."
    group = "documentation"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.uxplima.uxmessentials.docs.ReferenceWriter")
    jvmArgumentProviders.add(RepositoryRootArgument(rootDir))
    args(
        layout.buildDirectory
            .dir("reference")
            .get()
            .asFile.absolutePath,
    )
}

tasks.register<JavaExec>("guardBench") {
    description = "Times guard protection checks against a naive scan of every region."
    group = "verification"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.uxplima.uxmessentials.guard.GuardBench")
}
