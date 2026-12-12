import org.apache.tools.ant.filters.ReplaceTokens
import de.undercouch.gradle.tasks.download.Download

plugins {
    java

    alias(libs.plugins.download)
    alias(libs.plugins.lombok)
    alias(libs.plugins.shadow)
    alias(libs.plugins.maven.publish)
}

object Consts {
    const val JAVA_VERSION = 25

    const val LATEST_MC_VERSION = "26.4"
    const val LIVE_VERSION = "0.1.0"
    const val THIS_VERSION = "0.2.0-ALPHA1"
    const val PLUGIN_NAME = "ClaimChunk"
    const val ARCHIVES_BASE_NAME = "claimchunk"
    const val MAIN_CLASS = "com.cjburkey.claimchunk.ClaimChunk"

    // Only used if you run `gradlew installSpigot`
    const val SPIGOT_BUILD_TOOLS_URL
        = "https://hub.spigotmc.org/jenkins/job/BuildTools/lastSuccessfulBuild/artifact/target/BuildTools.jar"
    const val SPIGOT_REV = "26.1"

    // Directories
    const val TEST_SERVER_DIR = "run"
    const val OUTPUT_DIR = "OUT"

    // Readme locations
    const val README_IN = "unbuilt_readme.md"
    const val README_OUT = "README.md"
}

val SPIGOT_VERSION = libs.spigot.api.get().version;
// Tokens to replace within files
val replaceTokens = mapOf(
    "tokens" to mapOf(
        "PLUGIN_VERSION"    to Consts.THIS_VERSION,
        "JAVA_VERSION"      to Consts.JAVA_VERSION.toString(),
        "MAIN_CLASS"        to Consts.MAIN_CLASS,
        "PLUGIN_NAME"       to Consts.PLUGIN_NAME,
        "LIVE_VERSION"      to Consts.LIVE_VERSION,
        "SPIGOT_VERSION"    to SPIGOT_VERSION?.substring(0, SPIGOT_VERSION.indexOf("-").or(0)),
        "LATEST_MC_VERSION" to Consts.LATEST_MC_VERSION
    )
)

// Plugin information
group   = "com.cjburkey.claimchunk"
version = Consts.THIS_VERSION

val mainDir = layout.projectDirectory
val outputDir = mainDir.dir(Consts.OUTPUT_DIR)
val testServerPluginDir = mainDir.dir("${Consts.TEST_SERVER_DIR}/plugins")

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(Consts.JAVA_VERSION)
    }
}

tasks {
    compileJava {
        mustRunAfter("googleFormat")

        // Disable incremental compilation (module system bs and spigot no mesh
        // well)
        options.isIncremental = false

        // Enable all compiler warnings for cleaner (hopefully) code
        options.isWarnings = true
        options.isDeprecation = true
        options.compilerArgs.addAll(arrayOf("-Xlint:all", "-Xmaxwarns", "200"))
        options.encoding = "UTF-8"
    }

    java {
        withSourcesJar()
    }

    // We don't actually include any other libraries now
    // (except smartcommanddispatcher, but we do that manually)
    shadowJar {
        mustRunAfter("googleFormat")

        // Set the jar name and version
        archiveBaseName.set(Consts.ARCHIVES_BASE_NAME)
        archiveClassifier.set("plugin")
        archiveVersion.set(project.version.toString())

        minimize()
        exclude("org/apache/log4j/**")
        exclude("*.html")

        // Imma die
        dependencies {
            exclude {
                it.moduleGroup == "org.apache"
                        || it.moduleGroup == "org.slf4j"
            }
            exclude(dependency("org.slf4j:slf4j-api"))
            exclude(dependency("org.slf4j:slf4j-simple"))
            exclude(dependency("org.apache.log4j:"))
            exclude(dependency("org.xerial:sqlite-jdbc"))
            exclude(dependency("org.jetbrains:annotations"))

        }

        relocate("com.zaxxer", "claimchunk.dependency.com.zaxxer")
        relocate("javax.persistence", "claimchunk.dependency.javax.persistence")
        relocate("javax.transaction", "claimchunk.dependency.javax.transaction")
        relocate("org.eclipse", "claimchunk.dependency.org.eclipse")
        relocate("org.osgi", "claimchunk.dependency.org.osgi")
        relocate("org.bstats", "claimchunk.dependency.org.bstats")
    }

    test {
        useJUnitPlatform()

        systemProperties = mapOf(
            "junit.jupiter.conditions.deactivate"               to "*",
            "junit.jupiter.extensions.autodetection.enabled"    to "true",
            "junit.jupiter.testinstance.lifecycle.default"      to "per_class"
        )
        jvmArgs.add("--enable-native-access=ALL-UNNAMED")

        finalizedBy("cleanTests")
    }

    clean {
        // Delete old build(s)
        project.delete(files(Consts.OUTPUT_DIR))

        // Delete old build(s) from test server plugin dir
        project.delete(
            fileTree(mainDir.dir("${Consts.TEST_SERVER_DIR}/plugins"))
                .include("claimchunk**.jar")
                .include("ClaimChunk**.jar"))
    }

    register<Delete>("cleanTests") {
        description = "Clean up test database files"

        delete(fileTree(mainDir).include("tmp/*.tmp.sqlite3"))
    }

    build {
        mustRunAfter("googleFormat", "clean")
        dependsOn("jar")
        // When the build task is run, copy the version into the testServerDir and output
        // (Also rebuild the README file)
        finalizedBy("updateReadme",
            "copyClaimChunkToOutputDir"
        )
    }

    // Replace placeholders with values in source and resource files
    processResources {
        filter<ReplaceTokens>(replaceTokens)
    }

    // Fill in readme placeholders
    register("updateReadme") {
        description = "Expands tokens in the unbuilt readme file into the main readme file"

        val inf = mainDir.file(Consts.README_IN)
        val ouf = mainDir.file(Consts.README_OUT)

        doFirst {
            closureOf<Delete> {
                inputs.file(ouf)
                delete(ouf)
            }
        }

        // Set the inputs and outputs for the operation
        inputs.file(inf)
        outputs.file(ouf)

        // Separate this because Gradle assumes, due to the `into(mainDir)`, that any other task making use of the main
        // directory is implicitly dependent on this task. Annoying, but Google AI assures me this will work.
        doLast {
            copy {
                // Copy the new readme, rename it, and expand tokens
                from(inf)
                into(mainDir)
                filter<ReplaceTokens>(replaceTokens)
                rename(Consts.README_IN, Consts.README_OUT)
            }
        }
    }

    // Clear out old Spigot versions from test server directory
    register<Delete>("deleteOldSpigotInstalls") {
        description = "Deletes (any) old Spigot server jars from the test server directory"

        delete(fileTree(mainDir.dir(Consts.TEST_SERVER_DIR)).include("spigot-*.jar"))
    }

    register<Download>("downloadSpigotBuildTools") {
        description = "Downloads the latest version of the Spigot BuildTools into TEST_SERVER_DIR/TEMP"

        src(Consts.SPIGOT_BUILD_TOOLS_URL)
        dest(mainDir.dir(Consts.TEST_SERVER_DIR).dir("TEMP").file("BuildTools.jar"))
        overwrite(true)
    }

    // Download and run Spigot BuildTools to generate a Spigot server jar in the spigot `testServerDir`
    register<JavaExec>("installSpigot") {
        description = "Downloads and executes the Spigot build tools to generate a server jar in the test server directory."

        // Delete old Spigot jar(s) and download BuildTools first
        dependsOn("deleteOldSpigotInstalls", "downloadSpigotBuildTools")

        val testServerDir = mainDir.dir(Consts.TEST_SERVER_DIR)
        val tmpDir = testServerDir.dir("TEMP")
        val tmpServerJar = tmpDir.file("spigot-${Consts.SPIGOT_REV}.jar")

        // Run the build tools jar (the manifest main class)
        mainClass.set("-jar")
        workingDir(tmpDir)
        args("BuildTools.jar", "--nogui", "--rev", Consts.SPIGOT_REV)

        doLast {
            println("Cleaning up Spigot build")
            tmpServerJar.asFile.copyTo(testServerDir.file("spigot-${Consts.SPIGOT_REV}.jar").asFile, true)
            tmpDir.asFile.deleteRecursively()
        }
    }

    // Copy from the libs dir to the plugins directory in the testServerDir
    register<Copy>("copyClaimChunkToPluginsDir") {
        dependsOn("copyClaimChunkToOutputDir")
        description = "Copies ClaimChunk from the build directory to the test server plugin directory."

        from(shadowJar)
        into(testServerPluginDir)
    }

    register<Copy>("copyClaimChunkToOutputDir") {
        mustRunAfter("clean", "build")
        description = "Copies ClaimChunk from the build directory to the output directory."

        from(shadowJar)
        into(outputDir)
    }

    register<JavaExec>("googleFormat") {
        description = "Attempts to format source files for ClaimChunk to unify programming style."

        // For now, this file is just included with the project for the sake of
        // ease of use.
        val execJarFile = mainDir.file("req/google-java-format-2.0.0-all-deps.jar")

        // Include all source Java files
        // (I don't think there's a case where I would want to avoid formatting
        // a file, but be it necessary, this is where it would be implemented)
        val includedFiles = fileTree("src") {
            include("**/*.java")
        }.files
        inputs.files(includedFiles)
        outputs.files(includedFiles)

        // Run the build tools jar (the manifest main class)
        // The JVM args are required because of Java's Project Jigsaw
        mainClass.set("-jar")
        workingDir(mainDir)
        jvmArgs("--add-exports", "jdk.compiler/com.sun.tools.javac.api=ALL-UNNAMED")
        jvmArgs("--add-exports", "jdk.compiler/com.sun.tools.javac.file=ALL-UNNAMED")
        jvmArgs("--add-exports", "jdk.compiler/com.sun.tools.javac.parser=ALL-UNNAMED")
        jvmArgs("--add-exports", "jdk.compiler/com.sun.tools.javac.tree=ALL-UNNAMED")
        jvmArgs("--add-exports", "jdk.compiler/com.sun.tools.javac.util=ALL-UNNAMED")
        args(execJarFile)
        args("--replace")
        args("--aosp")
        args(includedFiles)
    }

    named<Jar>("sourcesJar") {
        mustRunAfter("googleFormat")
    }
}


// -- DEPENDENCIES -- //


// Extra repos for Bukkit/Spigot stuff
repositories {
    mavenCentral()
    maven("https://oss.sonatype.org/content/repositories/snapshots/")
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    maven("https://maven.enginehub.org/repo/")
    maven("https://repo.mikeprimm.com")
    maven("https://papermc.io/repo/repository/maven-public/")
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")
    maven("https://eldonexus.de/repository/maven-public")
    maven("https://hub.spigotmc.org/nexus/content/groups/public/")
    maven("https://jitpack.io")
    maven("https://repo.codemc.io/pop4959")
}

dependencies {
    // Things needed to compile the plugin
    compileOnly(libs.jetbrains.annotations)
    compileOnly(libs.spigot.api)
    compileOnly(libs.vault.api)
    compileOnly(libs.worldedit.core)
    compileOnly(libs.worldguard.bukkit)
    compileOnly(libs.placeholder.api)
    compileOnly(libs.lwcx)

    // We need these during runtime!
    implementation(libs.sqlite.jdbc)
    implementation(libs.persistence.api)
    implementation(libs.transaction.api)
    implementation(libs.q2o)
    implementation(libs.bstats)

    testImplementation(libs.slf4j)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform)
}


// -- Publishing! -- //


// https://vanniktech.github.io/gradle-maven-publish-plugin/central/
mavenPublishing {
    // publishing to https://central.sonatype.com/
    publishToMavenCentral()

    signAllPublications()

    coordinates("com.cjburkey.claimchunk", Consts.ARCHIVES_BASE_NAME, Consts.THIS_VERSION)

    pom {
        name.set(Consts.PLUGIN_NAME)
        description.set("Spigot/Paper plugin allowing players to claim chunks")
        inceptionYear.set("2017")
        url.set("https://github.com/cjburkey01/ClaimChunk")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://github.com/cjburkey01/ClaimChunk/blob/main/LICENSE")
                distribution.set("https://github.com/cjburkey01/ClaimChunk/blob/main/LICENSE")
            }
        }
        developers {
            developer {
                id.set("cjburkey01")
                name.set("CJ Burkey")
                url.set("https://github.com/cjburkey01/")
            }
            developer {
                id.set("Goldmensch")
                name.set("Goldmensch")
                url.set("https://github.com/Goldmensch")
            }
            developer {
                id.set("DeathsGun")
                name.set("DeathsGun")
                url.set("https://github.com/DeathsGun")
            }
            developer {
                id.set("T0biii")
                name.set("T0biii")
                url.set("https://github.com/T0biii")
            }
            developer {
                id.set("Geolykt")
                name.set("Geolykt")
                url.set("https://github.com/Geolykt")
            }
            developer {
                id.set("JustDoom")
                name.set("JustDoom")
                url.set("https://github.com/JustDoom")
            }
            developer {
                id.set("AlexFF000")
                name.set("AlexFF000")
                url.set("https://github.com/AlexFF000")
            }
            developer {
                id.set("18PatZ")
                name.set("18PatZ")
                url.set("https://github.com/18PatZ")
            }
        }
        scm {
            url.set("https://github.com/cjburkey01/ClaimChunk")
            connection.set("scm:git:git://github.com/cjburkey01/ClaimChunk.git")
            developerConnection.set("scm:git:ssh://git@github.com/cjburkey01/ClaimChunk.git")
        }
    }
}
