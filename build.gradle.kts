import io.papermc.hangarpublishplugin.model.Platforms

plugins {
    kotlin("jvm") version "2.3.20"
    id("com.gradleup.shadow") version "9.4.1"
    id("xyz.jpenilla.run-paper") version "2.3.1"
    id("io.papermc.hangar-publish-plugin") version "0.1.4"
    jacoco
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        freeCompilerArgs.add("-Xskip-prerelease-check")
    }
}

jacoco {
    toolVersion = "0.8.15"
}

group = property("group")!!
version = property("version")!!

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/") { name = "papermc-repo" }
    maven("https://oss.sonatype.org/content/groups/public/") { name = "sonatype" }
    maven("https://jitpack.io") { name = "jitpack" }
    maven("https://maven.enginehub.org/repo/")
    maven("https://repo.dmulloy2.net/repository/public/") { name = "protocollib-repo" }
    maven("https://repo.oraxen.com/releases") { name = "oraxen-repo" }
    maven("https://repo.nexomc.com/releases") { name = "nexo-repo" }
    maven("https://repo.codemc.io/repository/maven-public/") { name = "codemc-repo" }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:${property("paperVersion")}")
    compileOnly("com.sk89q.worldguard:worldguard-bukkit:${property("worldGuardVersion")}")
    compileOnly("net.dmulloy2:ProtocolLib:5.4.0")
    compileOnly("beer.devs:itemsadder-api:${property("itemsAdderVersion")}")
    compileOnly("com.github.GriefPrevention:GriefPrevention:${property("griefPreventionVersion")}")
    // Custom item provider abstraction (ItemsAdder/Oraxen/Nexo/Native); brings in item-nbt-api
    implementation("com.github.badbabywentaway:Integrare:${property("integrareVersion")}")
    implementation("org.jetbrains.kotlin:kotlin-stdlib:${property("kotlinVersion")}")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:${property("coroutinesVersion")}")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-jdk8:${property("coroutinesVersion")}")

    // Database dependencies for structure tracking
    implementation("org.jetbrains.exposed:exposed-core:0.48.0")
    implementation("org.jetbrains.exposed:exposed-dao:0.48.0")
    implementation("org.jetbrains.exposed:exposed-jdbc:0.48.0")
    implementation("org.xerial:sqlite-jdbc:3.45.1.0")

    // Unit testing framework
    testImplementation("org.jetbrains.kotlin:kotlin-test:${property("kotlinVersion")}")
    testImplementation("io.mockk:mockk:1.13.14")
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")

    // MockBukkit for Paper API testing
    testImplementation("com.github.seeseemelk:MockBukkit-v1.20:3.9.0")

    // AssertJ for fluent assertions
    testImplementation("org.assertj:assertj-core:3.25.1")
}
    hangarPublish {
        publications.register("plugin") {
            version.set(project.version.toString())
            channel.set("Release")
            id.set("CharmedChars")
            // Published releases keep a RELEASE_NOTES_<version>.md alongside VERSION.md; fall back if one's missing.
            changelog.set(
                layout.projectDirectory.file("RELEASE_NOTES_${project.version}.md").asFile
                    .takeIf { it.exists() }?.readText()
                    ?: "See VERSION.md for the full changelog."
            )
            apiKey.set(providers.environmentVariable("HANGAR_API_TOKEN"))
            // Keeps the Hangar project's main page in sync with HANGAR_SHOWCASE.md.
            // Needs the "edit_page" permission on the API key, in addition to "create_version".
            pages {
                resourcePage(provider { file("HANGAR_SHOWCASE.md").readText() })
            }
            platforms {
                register(Platforms.PAPER) {
                    // External link instead of a direct upload - the shaded jar (SQLite JDBC's
                    // bundled natives, Kotlin/coroutines, Integrare) exceeds Hangar's upload
                    // size limit. The GitHub release must already have this asset attached
                    // (via `gh release upload`) before this runs.
                    url.set("https://github.com/badbabywentaway/CharmedChars/releases/download/v${project.version}/CharmedChars-${project.version}.jar")
                    platformVersions.set(providers.gradleProperty("minecraftVersions").map { it.split(",") })
                }
            }
        }
    }

    tasks.processResources {
        val props = mapOf("version" to project.version)
        inputs.properties(props)
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") {
            expand(props)
        }
    }

    tasks.jar {
        enabled = false
    }

    tasks.shadowJar {
        archiveBaseName.set("CharmedChars")
        archiveClassifier.set("")
        archiveVersion.set(project.version.toString())

        // Explicitly include dependencies from runtimeClasspath
        configurations = listOf(project.configurations.runtimeClasspath.get())

        // Relocate Kotlin and coroutines to avoid conflicts with other plugins
        relocate("kotlin", "org.stephanosbad.charmedchars.kotlin")
        relocate("kotlinx.coroutines", "org.stephanosbad.charmedchars.kotlinx.coroutines")

        relocate("de.tr7zw.changeme.nbtapi", "org.stephanosbad.charmedchars.nbtapi")

        // NOTE: Do NOT relocate Exposed or SQLite!
        // - SQLite JDBC contains native libraries (.so/.dll/.dylib) that break when relocated
        // - Exposed uses reflection and needs original package names
        // These are kept at their original paths to avoid UnsatisfiedLinkError

        // Merge service files to preserve ServiceLoader functionality (JDBC drivers)
        mergeServiceFiles()

        // Output location
        destinationDirectory.set(layout.buildDirectory.dir("libs"))
    }

    tasks.build { dependsOn(tasks.shadowJar) }
    tasks.runServer { minecraftVersion("26.3") }

    tasks.test {
        useJUnitPlatform()
        // MockK's bundled ByteBuddy predates Java 25 class files; without this, mocks of final classes silently don't intercept
        systemProperty("net.bytebuddy.experimental", "true")
        // -PupdateGolden rewrites the setup snapshots in src/test/golden instead of comparing
        systemProperty("golden.update", providers.gradleProperty("updateGolden").isPresent.toString())
        inputs.dir("src/test/golden").withPathSensitivity(PathSensitivity.RELATIVE)
        finalizedBy(tasks.jacocoTestReport)
    }

    // JaCoCo test coverage reporting
    tasks.jacocoTestReport {
        dependsOn(tasks.test)
        reports {
            xml.required.set(true)
            html.required.set(true)
            csv.required.set(false)
        }
        classDirectories.setFrom(
            files(classDirectories.files.map {
                fileTree(it) {
                    // Exclude generated classes and data classes
                    exclude("**/*\$*.class")
                }
            })
        )
    }

    tasks.jacocoTestCoverageVerification {
        violationRules {
            rule {
                limit {
                    minimum = "0.80".toBigDecimal()
                }
            }
        }
    }

    // Version management task
    tasks.register("version") {
        group = "versioning"
        description = "Display current plugin version"
        doLast {
            println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
            println("  CharmedChars - Version Info")
            println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
            println("  Version: ${project.version}")
            println("  Group: ${project.group}")
            println("  Name: ${project.name}")
            println("  Minecraft: 26.3")
            println("  Kotlin: ${property("kotlinVersion")}")
            println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
            println("  See VERSION.md for full changelog")
            println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        }
    }

    // Build with version info task
    tasks.register("buildWithVersion") {
        group = "build"
        description = "Build plugin and display version information"
        dependsOn(tasks.named("version"), tasks.build)
        doLast {
            println("\n✓ Build completed successfully!")
            println("  Output: ${tasks.shadowJar.get().archiveFile.get().asFile.absolutePath}")
        }
    }