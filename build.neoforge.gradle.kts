plugins {
	`java-library`
	id("net.neoforged.moddev")
}

@Suppress("UNCHECKED_CAST")
val info = (groovy.json.JsonSlurper().parse(rootProject.file("versions.json")) as Map<String, Map<String, Any>>).getValue(sc.current.version)
val javaVersion = info["java"] as Int
val modVersion = property("mod_version") as String

version = "$modVersion+${sc.current.version}"
group = "com.configurabledaysnights"
base.archivesName = "configurable-days-and-nights-neoforge"

java {
	toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
}

tasks.withType<JavaCompile>().configureEach {
	options.encoding = "UTF-8"
	options.release = javaVersion
}

sourceSets.main {
	java.exclude("**/fabric/**", "**/forge/**")
}

neoForge {
	version = info["neoforge"] as String
	runs {
		register("client") {
			client()
			gameDirectory = file("run")
		}
		register("server") {
			server()
			gameDirectory = file("run")
			programArgument("--nogui")
		}
	}
	mods.register("configurabledaysnights") { sourceSet(sourceSets.main.get()) }
}

tasks.processResources {
	val values = mapOf("version" to modVersion, "range" to info["range"], "neoforge" to info["neoforge_range"], "java" to javaVersion,
		"mixins" to "\"neoforge.ServerLevelMixin\"",
		"clientMixins" to "\"client.ScreenMixin\"")
	inputs.properties(values)
	filesMatching(listOf("META-INF/neoforge.mods.toml", "*.mixins.json")) { expand(values) }
	exclude("fabric.mod.json", "META-INF/mods.toml", "pack.mcmeta", "assets/**")
}

tasks.named("createMinecraftArtifacts") { dependsOn("stonecutterGenerate") }

tasks.register<Copy>("collect") {
	group = "build"
	from(tasks.jar)
	into(rootProject.layout.buildDirectory.dir("jars"))
}
