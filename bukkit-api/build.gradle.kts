plugins {
    id("uxm.library")
}

dependencies {
    // The event classes hand out the views declared in :api, so a consumer needs one coordinate.
    api(project(":api"))
    compileOnly(uxm.paper.api)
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
