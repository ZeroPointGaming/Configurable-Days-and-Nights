plugins {
	`java-library`
	id("net.neoforged.moddev.legacyforge")
}

@Suppress("UNCHECKED_CAST")
val info = (groovy.json.JsonSlurper().parse(rootProject.file("versions.json")) as Map<String, Map<String, Any>>).getValue(sc.current.version)
val javaVersion = info["java"] as Int
val modVersion = property("mod_version") as String

version = "$modVersion+${sc.current.version}"
group = "com.configurabledaysnights"
base.archivesName = "configurable-days-and-nights-forge"

java {
	toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
}

tasks.withType<JavaCompile>().configureEach {
	options.encoding = "UTF-8"
	options.release = javaVersion
}

sourceSets.main {
	java.exclude("**/fabric/**", "**/neoforge/**")
}

legacyForge {
	// -PneoForge=47.1.106 runs the same code on NeoForge 1.20.1, which still loads Forge mods.
	val neoForge = findProperty("neoForge")
	if (neoForge != null) enable { neoForgeVersion = "${sc.current.version}-$neoForge" }
	else version = "${sc.current.version}-${info["forge"]}"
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

mixin {
	add(sourceSets.main.get(), "configurabledaysnights.refmap.json")
	config("configurabledaysnights.mixins.json")
}

dependencies {
	annotationProcessor("org.spongepowered:mixin:0.8.5:processor")
}

tasks.processResources {
	val values = mapOf("version" to modVersion, "range" to info["range"], "java" to javaVersion,
		"mixins" to "\"forge.MinecraftServerMixin\", \"forge.PlayerListMixin\", \"forge.ServerLevelMixin\"",
		"clientMixins" to "\"client.ScreenMixin\"")
	inputs.properties(values)
	filesMatching(listOf("META-INF/mods.toml", "*.mixins.json")) { expand(values) }
	// Forge renames the game's methods, and the refmap tells the mixins the new names.
	filesMatching("*.mixins.json") {
		filter { it.replace("\"required\": true,", "\"required\": true, \"refmap\": \"configurabledaysnights.refmap.json\",") }
	}
	exclude("fabric.mod.json", "META-INF/neoforge.mods.toml", "assets/**")
}

tasks.jar {
	manifest.attributes("MixinConfigs" to "configurabledaysnights.mixins.json")
}

tasks.named("createMinecraftArtifacts") { dependsOn("stonecutterGenerate") }

tasks.register<Copy>("collect") {
	group = "build"
	from(tasks.named("reobfJar"))
	into(rootProject.layout.buildDirectory.dir("jars"))
}
