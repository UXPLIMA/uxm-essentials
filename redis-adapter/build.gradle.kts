plugins {
    id("uxm.paper-plugin")
}

uxplima {
    slug = "uxmessentials"
}

dependencies {
    compileOnly(project(":core"))
    implementation(uxm.uxmlib.redis)
    implementation(libs.lettuce)
}

tasks.shadowJar {
    archiveBaseName = "uxmEssentials-redis"
    relocate("io.netty", "com.uxplima.uxmessentials.libs.netty")
    relocate("reactor", "com.uxplima.uxmessentials.libs.reactor")
    relocate("org.reactivestreams", "com.uxplima.uxmessentials.libs.reactivestreams")
}
