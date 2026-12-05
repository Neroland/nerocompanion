import za.co.neroland.gradle.nerolandNode

// A NeoForge node (:neoforge:<mc>). Everything shared - ModDevGradle, common/ source, Maven publishing, Neroland
// Core, Sentry JarJar, JEI/EMI, unit tests, neoforge.mods.toml tokens, runs, ecjCheck - is za.co.neroland.neoforge;
// this file holds what NeroCompanion does differently.
//
// 26.2 note: until NeoForge 26.2 is on the public Maven, self-build the 26.2.x branch
// (`./gradlew :neoforge:publishToMavenLocal`) and set neo_version_26.2 to the version it prints.
plugins {
    id("za.co.neroland.neoforge")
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
sourceSets.test.get().compileClasspath += creaturesSpi.output
sourceSets.test.get().runtimeClasspath += creaturesSpi.output

// Optional siblings, compileOnly against their public APIs; never shipped or required. -PwithNeroEconomy runs
// NeroEconomy in the dev client.
dependencies {
    listOf("neroeconomy", "nerocolonies", "nerofactions", "nerologistics", "nerosecurity", "nerospace").forEach {
        node.siblingCompileOnly(it, rootProject.property("${it}_version").toString())
    }
    if (project.hasProperty("withNeroEconomy")) {
        runtimeOnly(node.siblingNotation("neroeconomy", rootProject.property("neroeconomy_version").toString()))
    }
}

tasks.named<Test>("test") {
    // Minecraft 1.20.2's registries refuse to initialise without a game bootstrap, which these plain-JVM tests
    // do not run. The suites that build registry keys or blocks run on every other cell.
    if (node.mc == "1.20.2") {
        filter {
            excludeTestsMatching("za.co.neroland.nerocompanion.compat.FacadeIsolationTest")
            excludeTestsMatching("za.co.neroland.nerocompanion.entity.CompanionRecordTest")
            excludeTestsMatching("za.co.neroland.nerocompanion.map.CompanionMapAlertsTest")
            excludeTestsMatching("za.co.neroland.nerocompanion.map.CompanionMapLayerProviderTest")
        }
    }
}
