plugins {
    id("uxm.library")
}

uxplima {
    license = "MIT"
}

publishing.publications.named<MavenPublication>("maven") {
    groupId = "com.uxplima.uxmessentials"
    artifactId = "uxmessentials-${project.name}"
    pom { description = "uxmEssentials developer API" }
}
