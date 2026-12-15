plugins {
    id("uxm.paper-plugin") apply false
    alias(libs.plugins.paperweight) apply false
}

allprojects {
    group = "com.uxplima"
    version = project.findProperty("projectVersion")?.toString() ?: "0.0.1-SNAPSHOT"
}

subprojects {
    tasks.withType<JavaCompile>().configureEach { options.compilerArgs.add("-Xlint:-classfile") }
}
