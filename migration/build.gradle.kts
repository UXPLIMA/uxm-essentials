plugins {
    id("uxm.java")
}

dependencies {
    implementation(project(":core"))
    api(project(":api"))

    compileOnly(libs.configurate.yaml)
    compileOnly(libs.slf4j.api)
    compileOnly(libs.h2)

    testImplementation(libs.configurate.yaml)
    testImplementation(libs.h2)
    testImplementation(libs.sqlite.jdbc)
}

tasks.named<Test>("test") {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}
