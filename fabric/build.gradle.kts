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
