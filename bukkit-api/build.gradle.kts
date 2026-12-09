plugins {
    id("uxm.library")
}

dependencies {
    // The event classes hand out the views declared in :api, so a consumer needs one coordinate.
    api(project(":api"))
    compileOnly(uxm.paper.api)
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
