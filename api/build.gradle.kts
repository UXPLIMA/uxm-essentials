plugins {
    id("uxm.library")
}

uxplima {
    // The repository's licence; written into the published POM.
    license = "GPL-3.0-only"
}

// Published for plugins that build on uxmEssentials, under the coordinates the API has always had.
publishing.publications.named<MavenPublication>("maven") {
    groupId = "com.uxplima.uxmessentials"
    artifactId = "uxmessentials-${project.name}"
    pom { description = "uxmEssentials developer API" }
}
