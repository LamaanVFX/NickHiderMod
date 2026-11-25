@file:Suppress("UnstableApiUsage")

import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.ornithemc.ploceus.api.PloceusGradleExtensionApi

plugins {
    java
    id("org.jetbrains.kotlin.jvm") version "2.4.20"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20"
    id("net.fabricmc.fabric-loom-remap") version "1.17-SNAPSHOT"
    id("ploceus") version "1.17.4"
}

val loaderVersion = property("loader.version") as String
val oneconfigVersion = property("oneconfig.version") as String
val kotlinVersion = property("kotlin.version") as String
val fabricLanguageKotlinVersion = property("flk.version") as String
val modId = property("mod.id") as String
val modName = property("mod.name") as String
val modVersion = property("mod.version") as String

group = property("mod.group") as String
version = "$modVersion+1.8.9-ornithe"
base { archivesName.set("$modId-1.8.9-ornithe") }

repositories {
    // Maven Central provides the complete LWJGL STB native classifier set used by OneConfig.
    exclusiveContent {
        forRepository { mavenCentral() }
        filter { includeGroup("org.lwjgl") }
    }
    mavenCentral()
    maven("https://maven.fabricmc.net/")
    maven("https://maven.ornithemc.net/releases")
    maven("https://repo.polyfrost.org/releases")
    maven("https://repo.polyfrost.org/snapshots")
    maven("https://maven.cloverclient.com/releases") {
        content { includeGroup("pl.tomgirl") }
    }
    maven("https://redirector.kotlinlang.org/maven/compose-dev") {
        content { includeGroupAndSubgroups("org.jetbrains") }
    }
    google()
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_25)
    }
}

java {
    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(25)
    }
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}

val ploceus = extensions.getByType<PloceusGradleExtensionApi>().apply {
    setIntermediaryGeneration(2)
}
val loom = extensions.getByType<LoomGradleExtensionAPI>()
loom.mixin {
    // Generate the refmap so legacy 1.8.9 annotation string targets resolve at runtime.
    useLegacyMixinAp = true
    defaultRefmapName.set("mixins.$modId.refmap.json")
}
loom.runs.configureEach {
    runDir("../../run/ornithe")
}
loom.runs.named("client") {
    client()
}

configurations.configureEach {
    exclude(group = "org.lwjgl.lwjgl")
}

dependencies {
    minecraft("com.mojang:minecraft:1.8.9")
    mappings(ploceus.layeredMappings {
        mappings("net.ornithemc:feather-gen2:1.8.9+build.2:v2") {
            containsUnpick()
        }
    })

    modImplementation("net.fabricmc:fabric-loader:$loaderVersion")
    runtimeOnly("net.fabricmc:fabric-language-kotlin:$fabricLanguageKotlinVersion")

    modImplementation("org.polyfrost.oneconfig:1.8.9-ornithe:$oneconfigVersion") {
        exclude(group = "net.fabricmc", module = "fabric-language-kotlin")
    }
    listOf(
        "commands", "config", "config-impl", "hud", "notifications",
        "poly-compose", "utils", "internal", "ui", "events"
    ).forEach { module ->
        implementation("org.polyfrost.oneconfig:$module:$oneconfigVersion")
    }

    implementation("org.jetbrains.kotlin:kotlin-stdlib:$kotlinVersion")
    compileOnly("io.github.llamalad7:mixinextras-common:0.5.4")
    annotationProcessor("io.github.llamalad7:mixinextras-common:0.5.4")
}

tasks.withType<ProcessResources>().configureEach {
    inputs.property("version", project.version)
    inputs.property("modName", modName)
    filesMatching("fabric.mod.json") {
        expand(
            mapOf(
                "version" to project.version,
                "mod_name" to modName,
                "mod_id" to modId,
            ),
        )
    }
}

tasks.jar {
    manifest.attributes(
        "Implementation-Title" to modName,
        "Implementation-Version" to project.version,
        "Minecraft-Version" to "1.8.9",
        "Mod-Loader" to "Ornithe",
    )
}
