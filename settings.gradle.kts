import groovy.json.JsonSlurper

pluginManagement {
	repositories {
		mavenCentral()
		gradlePluginPortal()
		maven("https://maven.fabricmc.net/") { name = "Fabric" }
		maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
		maven("https://maven.kikugie.dev/releases") { name = "KikuGie" }
		maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
	}
}

plugins {
	id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
	id("dev.kikugie.stonecutter") version "0.10"
	id("dev.kikugie.loom-back-compat") version "0.4.3"
}

rootProject.name = "configurable-days-and-nights"

// Every version and loader comes from versions.json. MC=1.20.1,26.4.1 builds only those.
@Suppress("UNCHECKED_CAST")
val matrix = JsonSlurper().parse(file("versions.json")) as Map<String, Map<String, Any>>
val only = System.getenv("MC")?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

stonecutter {
	create(rootProject) {
		for ((minecraft, info) in matrix) {
			if (only.isNotEmpty() && minecraft !in only && minecraft != "26.3") continue
			for (loader in listOf("fabric", "forge", "neoforge")) {
				if (loader !in info) continue
				version("$minecraft-$loader", minecraft).buildscript = "build.$loader.gradle.kts"
			}
		}
		vcsVersion = "26.3-fabric"
	}
}
