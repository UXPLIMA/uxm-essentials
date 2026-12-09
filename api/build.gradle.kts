plugins {
    id("uxm.library")
}

uxplima {
    // MIT, unlike the GPL plugin: a plugin of any licence may compile against the API. See LICENSE in this folder.
    license = "MIT"
}

// Published for plugins that build on uxmEssentials, under the coordinates the API has always had.
publishing.publications.named<MavenPublication>("maven") {
    groupId = "com.uxplima.uxmessentials"
    artifactId = "uxmessentials-${project.name}"
    pom { description = "uxmEssentials developer API" }
}
