import org.jooq.meta.jaxb.Logging

plugins {
    id("uxm.java")
    alias(libs.plugins.jooq.codegen)
}

dependencies {
    implementation(project(":core"))
    api(project(":api"))

    compileOnly(libs.bundles.db)
    compileOnly(libs.bundles.db.mysql)
    compileOnly(libs.bundles.db.pg)
    compileOnly(libs.caffeine)
    compileOnly(libs.gson)
    compileOnly(libs.slf4j.api)

    compileOnly(libs.jakarta.xml.bind)
    testCompileOnly(libs.jakarta.xml.bind)

    jooqCodegen(libs.jooq.meta.ext)

    implementation(uxm.uxmlib.common) { isTransitive = false }
    implementation(uxm.uxmlib.storage) { isTransitive = false }

    testImplementation(libs.bundles.db)
    testImplementation(libs.bundles.db.mysql)
    testImplementation(libs.bundles.db.pg)
    testImplementation(libs.gson)
    testImplementation(uxm.uxmlib.storage.testing)
}

jooq {
    configuration {
        logging = Logging.WARN
        generator {
            database {
                name = "org.jooq.meta.extensions.ddl.DDLDatabase"
                properties {
                    property {
                        key = "scripts"
                        value = layout.buildDirectory
                            .dir("ddl")
                            .get()
                            .asFile.path + "/*.sql"
                    }
                    property {
                        key = "sort"
                        value = "flyway"
                    }
                    property {
                        key = "defaultNameCase"
                        value = "lower"
                    }
                }
            }
            generate {
                isRecords = true
                isFluentSetters = true
                isJavaTimeTypes = true
            }
            target {
                packageName = "com.uxplima.uxmessentials.persistence.jooq"
                directory =
                    layout.buildDirectory
                        .dir("generated-src/jooq/main")
                        .get()
                        .asFile.path
            }
        }
    }
}

sourceSets {
    main {
        java {
            srcDir(layout.buildDirectory.dir("generated-src/jooq/main"))
        }
    }
}

val bareMigrations =
    tasks.register<Sync>("bareMigrations") {
        from("src/main/resources/db/migration")
        from("src/main/resources/db/vendor/postgresql")
        include("*.sql")
        into(layout.buildDirectory.dir("ddl"))
        filter { line -> line.replace("\${prefix}", "") }
    }

tasks.named("jooqCodegen") {
    dependsOn(bareMigrations)
    inputs.files(bareMigrations)
}

tasks.named<JavaCompile>("compileJava") {
    dependsOn(tasks.named("jooqCodegen"))
}

spotless {
    java {
        targetExclude("build/generated-src/**")
    }
}

tasks.named<Test>("test") {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

val realDatabaseTests =
    listOf("mysql", "mariadb", "postgresql").map { backend ->
        tasks.register<Test>("${backend}Test") {
            description = "Runs the repository tests on $backend in a container."
            group = "verification"
            testClassesDirs = sourceSets["test"].output.classesDirs
            classpath = sourceSets["test"].runtimeClasspath
            useJUnitPlatform { includeTags("real-database") }
            systemProperty("uxm.backend", backend)
            systemProperty("uxm.requireDocker", providers.gradleProperty("uxm.requireDocker").getOrElse("false"))
            jvmArgs("--enable-native-access=ALL-UNNAMED")
            shouldRunAfter(tasks.named("test"))
        }
    }

tasks.register("realDatabaseTest") {
    description = "Runs the repository tests on MySQL, MariaDB and PostgreSQL in containers."
    group = "verification"
    dependsOn(realDatabaseTests)
}
