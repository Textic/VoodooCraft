pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "FabricMC" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.1"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        fun match(mc: String, loader: String, buildscript: String) {
            version("$mc-$loader", mc).buildscript(buildscript)
        }

        // 1.21.x targets (obfuscated: fabric-loom-remap, Java 21)
        match("1.21.1", "fabric", "build.fabric-remap.gradle.kts")
        match("1.21.1", "neoforge", "build.neoforge.gradle.kts")
        match("1.21.11", "fabric", "build.fabric-remap.gradle.kts")
        match("1.21.11", "neoforge", "build.neoforge.gradle.kts")

        // 26.x targets (unobfuscated: fabric-loom, Java 25)
        match("26.1.2", "fabric", "build.fabric.gradle.kts")
        match("26.1.2", "neoforge", "build.neoforge.gradle.kts")
        match("26.2", "fabric", "build.fabric.gradle.kts")
        match("26.2", "neoforge", "build.neoforge.gradle.kts")
        match("26.3", "fabric", "build.fabric.gradle.kts")
        match("26.3", "neoforge", "build.neoforge.gradle.kts")
        match("26.4", "fabric", "build.fabric.gradle.kts")
        match("26.4", "neoforge", "build.neoforge.gradle.kts")

        vcsVersion = "26.4-fabric"
    }
}

rootProject.name = "VoodooCraft"
