import net.minecrell.pluginyml.bukkit.BukkitPluginDescription
import org.gradle.language.jvm.tasks.ProcessResources

plugins {
    java
    `java-library`
    idea
    id("com.gradleup.shadow") version "9.0.0"
    id("net.minecrell.plugin-yml.bukkit") version "0.6.0"
    id("xyz.jpenilla.run-paper") version "3.1.0"
    id("io.freefair.lombok") version "9.5.0"
    `maven-publish`
    signing
    id("com.gradleup.nmcp.aggregation") version "1.1.0"
}

group = "io.github.pylonmc"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/") {
        name = "papermc"
    }
    maven("https://repo.xenondevs.xyz/releases") {
        name = "InvUI"
    }
    maven("https://repo.codemc.io/repository/maven-releases/") {
        name = "CodeMC"
    }
}

val rebarVersion = providers.gradleProperty("rebar.version").get()
val minecraftVersion = providers.gradleProperty("minecraft.version").get()

dependencies {
    compileOnly("io.papermc.paper:paper-api:$minecraftVersion.build.+")
    compileOnly("io.github.pylonmc:rebar:$rebarVersion")

    implementation("org.bstats:bstats-bukkit:2.2.1")
}

idea {
    module {
        isDownloadJavadoc = true
        isDownloadSources = true
    }
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
    withSourcesJar()
    withJavadocJar()
}

tasks.shadowJar {
    mergeServiceFiles()

    archiveBaseName = project.name
    archiveClassifier = null

    relocate("org.bstats", "io.github.pylonmc.pylon.bstats")
}

bukkit {
    name = "Pylon"
    main = "io.github.pylonmc.pylon.Pylon"
    version = project.version.toString()
    apiVersion = minecraftVersion
    depend = listOf("Rebar")
    load = BukkitPluginDescription.PluginLoadOrder.STARTUP
}

val startupTest = sourceSets.create("startupTest")
configurations[startupTest.compileOnlyConfigurationName]
    .extendsFrom(configurations.getByName("compileOnly"))
val startupTestJar = tasks.register<Jar>("startupTestJar") {
    from(startupTest.output)
    archiveClassifier.set("startup-test")
}
tasks.named<ProcessResources>(startupTest.processResourcesTaskName) {
    filesMatching("plugin.yml") {
        expand("minecraftVersion" to minecraftVersion)
    }
}

tasks.runServer {
    val runFolder = project.projectDir.resolve("run")
    val startupTestResultFile = runFolder.resolve("startup-test-result")
    val startupTestScenario = providers.gradleProperty("startupTestScenario").orElse("enabled")

    runDirectory(runFolder)

    downloadPlugins {
        github("pylonmc", "rebar", rebarVersion, "rebar-$rebarVersion.jar")
    }

    pluginJars(startupTestJar.flatMap { it.archiveFile })

    maxHeapSize = "2G"
    minecraftVersion(minecraftVersion)
    systemProperty("com.mojang.eula.agree", true)
    doFirst {
        if (!System.getenv("NO_DELETE_RUN").toBoolean()) {
            runFolder.deleteRecursively()
        }
        runFolder.mkdirs()
        runFolder.resolve("eula.txt").writeText("eula=true")
        startupTestResultFile.delete()

        val scenario = startupTestScenario.get()
        val invalidConfig = when (scenario) {
            "enabled" -> null
            "invalid-key" -> "talismans:\n  bartering-trigger-sound:\n    sound: 'not a valid key!'\n"
            "invalid-number" -> "oil-scale: not-a-number\n"
            "invalid-enum" -> "talismans:\n  bartering-trigger-sound:\n    source: invalid\n"
            else -> throw GradleException("Unknown startup test scenario: $scenario")
        }
        if (invalidConfig != null) {
            val configFile = runFolder.resolve("plugins/Pylon/config.yml")
            configFile.parentFile.mkdirs()
            configFile.writeText(invalidConfig)
        }
        runFolder.resolve("startup-test-expected").writeText((scenario == "enabled").toString())
    }
    doLast {
        if (!startupTestResultFile.exists()) {
            throw GradleException("Startup test plugin did not report Pylon's enabled state")
        }
        val expected = runFolder.resolve("startup-test-expected").readText().toBoolean()
        val actual = startupTestResultFile.readText().toBoolean()
        if (actual != expected) {
            throw GradleException("Pylon enabled state was $actual; expected $expected for scenario ${startupTestScenario.get()}")
        }
    }
}

tasks.withType<Jar> {
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifactId = project.name

            from(components["java"])

            pom {
                name = project.name
                description = "The base addon for Rebar."
                url = "https://github.com/pylonmc/pylon"
                licenses {
                    license {
                        name = "GNU Lesser General Public License Version 3"
                        url = "https://www.gnu.org/licenses/lgpl-3.0.txt"
                    }
                }
                developers {
                    developer {
                        id = "PylonMC"
                        name = "PylonMC"
                        organizationUrl = "https://github.com/pylonmc"
                    }
                }
                scm {
                    connection = "scm:git:git://github.com/pylonmc/pylon.git"
                    developerConnection = "scm:git:ssh://github.com:pylonmc/pylon.git"
                    url = "https://github.com/pylonmc/pylon"
                }
            }
        }
    }
}

signing {
    useInMemoryPgpKeys(System.getenv("SIGNING_KEY"), System.getenv("SIGNING_PASSWORD"))

    sign(publishing.publications["maven"])
}

tasks.withType(Sign::class) {
    onlyIf {
        System.getenv("SIGNING_KEY") != null && System.getenv("SIGNING_PASSWORD") != null
    }
}

nmcpAggregation {
    centralPortal {
        username = System.getenv("SONATYPE_USERNAME")
        password = System.getenv("SONATYPE_PASSWORD")
        publishingType = "AUTOMATIC"
    }
    publishAllProjectsProbablyBreakingProjectIsolation()
}
