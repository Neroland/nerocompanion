import za.co.neroland.gradle.nerolandNode

// A MinecraftForge node (:forge:<mc>). Everything shared - ForgeGradle, JarJar, the legacy renamer, common/ source,
// Maven publishing, Neroland Core, Sentry, JEI/EMI, mods.toml tokens, runs, ecjCheck - is za.co.neroland.forge; this
// file holds what NeroCompanion does differently.
plugins {
    id("za.co.neroland.forge")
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

// Optional siblings, compileOnly against their public APIs; never shipped or required.
dependencies {
    listOf("neroeconomy", "nerocolonies", "nerofactions", "nerologistics", "nerosecurity", "nerospace").forEach {
        node.siblingCompileOnly(it, rootProject.property("${it}_version").toString())
    }
}
