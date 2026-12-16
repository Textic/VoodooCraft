plugins {
    id("dev.kikugie.stonecutter")
    id("net.fabricmc.fabric-loom-remap") version "1.20.2" apply false
    id("net.fabricmc.fabric-loom") version "1.20.2" apply false
    id("net.neoforged.moddev") version "2.0.150" apply false
}

stonecutter active "26.4-fabric" /* [SC] DO NOT EDIT */

stonecutter parameters {
    val loader = node.metadata.project.substringAfterLast('-')
    constants {
        match(loader, "fabric", "neoforge")
    }
}

tasks.register("chiseledBuild") {
    group = "stonecutter"
    description = "Builds all 12 Minecraft version/loader targets and collects JARs into build/libs/all/."
    dependsOn(subprojects.map { "${it.path}:build" })
}
