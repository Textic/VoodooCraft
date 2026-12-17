plugins {
    id("net.fabricmc.fabric-loom")
    `java-library`
}

val modId = property("mod.id") as String
val modName = property("mod.name") as String
val modVersion = property("mod.version") as String
val modGroup = property("mod.group") as String
val modLicense = property("mod.license") as String
val modAuthors = property("mod.authors") as String
val modDescription = property("mod.description") as String
val mcVersion = stonecutter.current.version
val javaVersion = (property("java_version") as String).toInt()

group = modGroup
version = "$modVersion+${stonecutter.current.project}"

base {
    archivesName.set(modId)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaVersion))
    }
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
    withSourcesJar()
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/") { name = "FabricMC" }
}

dependencies {
    minecraft("com.mojang:minecraft:$mcVersion")
    implementation("net.fabricmc:fabric-loader:${property("deps.fabric_loader")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("deps.fabric_api")}")

    testImplementation(platform("org.junit:junit-bom:${property("deps.junit")}"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(javaVersion)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

val expandProps = mapOf(
    "mod_id" to modId,
    "mod_name" to modName,
    "mod_version" to "$modVersion+$mcVersion",
    "mod_license" to modLicense,
    "mod_authors" to modAuthors,
    "mod_description" to modDescription,
    "minecraft_version" to mcVersion,
    "minecraft_version_range" to (property("deps.minecraft_range") as String),
    "fabric_loader_version" to (property("deps.fabric_loader") as String),
    "java_version" to javaVersion.toString(),
)

tasks.processResources {
    inputs.properties(expandProps)

    // Fabric builds must exclude NeoForge metadata
    exclude("META-INF/neoforge.mods.toml")

    filesMatching(listOf("fabric.mod.json", "voodoocraft.mixins.json")) {
        expand(expandProps)
    }
}

tasks.jar {
    from(rootProject.file("LICENSE")) {
        rename { "${it}_$modId" }
    }
}

val collectJar = tasks.register<Copy>("collectJar") {
    group = "build"
    description = "Copies the final unobfuscated Fabric mod JAR into root build/libs/all/."
    dependsOn(tasks.jar)
    from(tasks.jar.flatMap { it.archiveFile })
    into(rootProject.layout.buildDirectory.dir("libs/all"))
    rename { "$modId-$modVersion+${stonecutter.current.project}.jar" }
}

tasks.build {
    dependsOn(collectJar)
}
