import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.fabricmc.loom.api.fabricapi.FabricApiExtension
import za.co.neroland.gradle.nerolandNode

// A Fabric node (:fabric:<mc>). Everything shared - Loom (loom-remap on obfuscated lines), common/ source, Maven
// publishing, Neroland Core, Sentry, JEI/EMI, fabric.mod.json tokens, the access widener, runs, ecjCheck - is
// za.co.neroland.fabric; this file holds what NeroCompanion does differently.
plugins {
    id("za.co.neroland.fabric")
}

val node = nerolandNode

// NeroCreatures SPI - OPTIONAL, compile time only. NeroCompanion implements NeroCreatures' CompanionPetHooks
// (compat/creatures/CompanionPetHooksImpl, listed in META-INF/services); NeroCreatures looks it up with
// ServiceLoader only when NeroCompanion is installed. The interface compiles from a stub source set,
// common/src/creatures-spi/java, on the main compile classpath but not in sourceSets.main.output, so it is never
// packaged and the build needs no NeroCreatures artifact.
val creaturesSpi = sourceSets.create("creaturesSpi") {
    java.srcDir("${rootProject.projectDir}/common/src/creatures-spi/java")
    compileClasspath = configurations["compileClasspath"]
}
sourceSets.main.get().compileClasspath += creaturesSpi.output

// Optional siblings, compileOnly against their public APIs; never shipped or required. -PwithNeroEconomy runs
// NeroEconomy in the dev client.
dependencies {
    listOf("neroeconomy", "nerocolonies", "nerofactions", "nerologistics", "nerosecurity", "nerospace").forEach {
        node.siblingCompileOnly(it, rootProject.property("${it}_version").toString())
    }
    if (project.hasProperty("withNeroEconomy")) {
        add(if (node.obfuscated) "modRuntimeOnly" else "runtimeOnly",
                node.siblingNotation("neroeconomy", rootProject.property("neroeconomy_version").toString()))
    }
}

// Client game test harness (Fabric API fabric-client-gametest-api-v1) - the 26.3 Fabric cell only. A separate
// `gametest` source set (fabric/src/gametest) that Loom runs as a second mod in `runClientGameTest`; it never
// reaches the shipped jar. Server game tests are off so `check`/`build` never launch a game.
if (node.mc == "26.3") {
    (project.extensions.getByName("fabricApi") as FabricApiExtension).configureTests {
        createSourceSet.set(true)
        modId.set("nerocompanion_uitest")
        enableGameTests.set(false)
        enableClientGameTests.set(true)
    }
    sourceSets.named("gametest") { compileClasspath += creaturesSpi.output }
}

// ------------------------------------------------------------------------------------------------------------
// Gallery capture (DEV ONLY, LOCAL ONLY, Fabric 26.4.1 cell only). A Fabric client game test in its own `gametest`
// source set (fabric/src/gallery) opens the game, builds the gallery scene and writes 1920x1080 PNGs to art/gallery/.
//   ./gradlew :fabric:26.4.1:captureGallery        (see art/gallery/README.md)
// It opens a game window, so it is opt-in: nothing here is a dependency of build/check/assemble/publish, and the
// gametest source set is never packed into `jar`.
// ------------------------------------------------------------------------------------------------------------
if (nerolandNode.mc == "26.4.1") {
    val galleryBranchDir = project.parent!!.projectDir
    (project.extensions.getByName("fabricApi") as FabricApiExtension).configureTests {
        createSourceSet.set(true)
        modId.set("nerocompanion_gallery")
        enableGameTests.set(false)
        enableClientGameTests.set(true)
        eula.set(true)
        clearRunDirectory.set(false) // never let Loom delete a run dir; this one is runs/gallery (ignored)
    }
    sourceSets.maybeCreate("gametest").apply {
        java.setSrcDirs(listOf("$galleryBranchDir/src/gallery/java"))
        resources.setSrcDirs(listOf("$galleryBranchDir/src/gallery/resources"))
    }
    val galleryRunDir = "runs/gallery"
    extensions.getByType<LoomGradleExtensionAPI>().runs.matching { it.name == "clientGameTest" }.configureEach {
        runDir(galleryRunDir)
        property("neroland.gallery.outDir", rootProject.file("art/gallery").absolutePath)
    }
    // Capture runs must not report to Sentry: seed the run dir's mod configs with telemetry off.
    val prepareGalleryRun = tasks.register("prepareGalleryRun") {
        doLast {
            val cfgDir = file("$galleryRunDir/config")
            cfgDir.mkdirs()
            listOf("nerocompanion", "nerolandcore").forEach { id ->
                val f = File(cfgDir, "$id.properties")
                var text = if (f.exists()) f.readText(Charsets.UTF_8) else ""
                text = if (text.contains("telemetryEnabled="))
                    text.replace(Regex("""(?m)^telemetryEnabled=.*$"""), "telemetryEnabled=false")
                else
                    text + "telemetryEnabled=false\n"
                f.writeText(text, Charsets.UTF_8)
            }
            // OpenGL for the capture: the Vulkan backend loses the device on some drivers when a screen opens.
            val options = file("$galleryRunDir/options.txt")
            val backend = "preferredGraphicsBackend:\"opengl\""
            val lines = if (options.exists()) options.readLines(Charsets.UTF_8) else emptyList()
            options.writeText((lines.filterNot { it.startsWith("preferredGraphicsBackend:") } + backend)
                .joinToString("\n", postfix = "\n"), Charsets.UTF_8)
        }
    }
    tasks.matching { it.name == "runClientGameTest" }.configureEach { dependsOn(prepareGalleryRun) }
    tasks.register("captureGallery") {
        group = "gallery"
        description = "Opens the game (Fabric 26.4.1) and captures the gallery images into art/gallery/. Local only."
        dependsOn(prepareGalleryRun, "runClientGameTest")
    }
    val captureGalleryPath = "${project.path}:captureGallery"
    gradle.taskGraph.whenReady {
        if (hasTask(captureGalleryPath)) {
            tasks.named<JavaExec>("runClientGameTest").configure {
                systemProperty("neroland.gallery.capture", "true")
            }
        }
    }

    // The Nero Mods Demo exhibit, through the real world list, picker and demo world; same rules as captureGallery.
    //   ./gradlew :fabric:26.4.1:captureDemo          (shots go to build/demo-capture/, listed in demo_shots.json)
    val demoOutDir = layout.buildDirectory.dir("demo-capture")
    tasks.register("captureDemo") {
        group = "gallery"
        description = "Opens the game (Fabric 26.4.1), builds the Nero Mods Demo world and screenshots it. Local only."
        dependsOn(prepareGalleryRun, "runClientGameTest")
    }
    val captureDemoPath = "${project.path}:captureDemo"
    gradle.taskGraph.whenReady {
        if (hasTask(captureDemoPath)) {
            tasks.named<JavaExec>("runClientGameTest").configure {
                systemProperty("neroland.demo.capture", "true")
                systemProperty("neroland.demo.outDir", demoOutDir.get().asFile.absolutePath)
            }
        }
    }
}
