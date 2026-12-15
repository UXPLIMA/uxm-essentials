plugins {
    id("uxm.paper-plugin")
}

uxplima {
    slug = "uxmessentials"
}

dependencies {
    implementation(project(":core"))
    implementation(uxm.uxmlib.common) { isTransitive = false }
    compileOnly(project(":api"))
    compileOnly(libs.jda)
    compileOnly(uxm.configurate.hocon)
}

tasks.shadowJar {
    archiveBaseName = "uxmEssentials-discord"
    dependencies { exclude(project(":api")) }
}
