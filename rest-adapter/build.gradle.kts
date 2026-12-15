plugins {
    id("uxm.paper-plugin")
}

uxplima {
    slug = "uxmessentials"
}

dependencies {
    compileOnly(project(":bukkit-api"))
    compileOnly(project(":api"))
    compileOnly(libs.gson)
    compileOnly(uxm.configurate.hocon)
    testImplementation(libs.bundles.adventure)
    testImplementation(project(":bukkit-api"))
    testImplementation(uxm.paper.api)
    testImplementation(libs.gson)
}

tasks.shadowJar {
    archiveBaseName = "uxmEssentials-rest"
}
