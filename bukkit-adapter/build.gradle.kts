plugins {
    id("uxm.paper-plugin")
    id("io.papermc.paperweight.userdev")
}

uxplima {
    slug = "uxmessentials"
}

repositories {
    maven("https://repo.codemc.io/repository/maven-public/")
    maven("https://jitpack.io")
    maven("https://repo.extendedclip.com/releases/")
    maven("https://repo.mikeprimm.com/")
    maven("https://repo.opencollab.dev/main/")
}

dependencies {
    implementation(project(":core"))
    implementation(project(":persistence-adapter"))
    implementation(project(":migration"))
    api(project(":api"))
    api(project(":bukkit-api"))

    paperweight.paperDevBundle(uxm.versions.paper.get())
    compileOnly(libs.bundles.adventure)
    compileOnly(libs.luckperms.api)

    compileOnly(libs.treasury.api)
    compileOnly(libs.vault.api)
    compileOnly(libs.hook.lands)
    compileOnly(libs.hook.griefprevention)
    compileOnly(libs.hook.simpleclaimsystem)
    compileOnly(libs.hook.rclaim)
    compileOnly(uxm.placeholderapi)
    compileOnly(libs.miniplaceholders)
    compileOnly(libs.squaremap.api)
    compileOnly(libs.dynmap.api)
    compileOnly(libs.dynmap.core.api)
    compileOnly(libs.floodgate.api)

    compileOnly(libs.configurate.yaml)
    compileOnly(libs.gson)
    compileOnly(libs.bundles.db)
    compileOnly(libs.bundles.db.mysql)
    compileOnly(libs.bundles.db.pg)

    implementation(uxm.configurate.hocon)
    implementation(libs.caffeine)
    implementation(libs.hikari)
    implementation(uxm.bstats.bukkit)
    implementation(uxm.uxmlib.common)
    implementation(uxm.uxmlib.command)
    implementation(uxm.uxmlib.gui)
    implementation(uxm.uxmlib.bedrock)
    implementation(uxm.uxmlib.item)
    implementation(uxm.uxmlib.menu)
    implementation(uxm.uxmlib.hud)
    implementation(uxm.uxmlib.condition)
    implementation(uxm.uxmlib.integration)
    implementation(uxm.uxmlib.nametags)
    implementation(uxm.uxmlib.packet)
    implementation(uxm.uxmlib.pipeline)
    implementation(uxm.uxmlib.update)
    implementation(uxm.uxmlib.board) { isTransitive = false }
    implementation(uxm.uxmlib.storage) { isTransitive = false }

    testImplementation(uxm.archunit.junit)
    testImplementation(uxm.mockbukkit)
    testImplementation(libs.vault.api)
    testImplementation(uxm.placeholderapi)
    testImplementation(libs.geyser.base.api) { isTransitive = false }
    testImplementation(libs.cumulus) { isTransitive = false }
    testRuntimeOnly(libs.configurate.yaml)
    testRuntimeOnly(libs.gson)
    testRuntimeOnly(libs.bundles.db)
    testRuntimeOnly(libs.slf4j.jdk14)
}

paperweight {
    addServerDependencyTo.set(listOf(configurations.compileOnly.get()))
}

tasks.shadowJar {
    archiveBaseName = "uxmEssentials"
    manifest { attributes("paperweight-mappings-namespace" to "mojang") }
}

tasks.runServer {
    jvmArgs("-Xmx4G")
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
        .files(fileTree(rootDir) { include("*/src/main/resources/**/*.conf") })
        .withPropertyName("allShippedConfigs")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
