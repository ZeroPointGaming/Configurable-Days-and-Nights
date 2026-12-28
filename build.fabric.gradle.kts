plugins {
	`java-library`
	id("dev.kikugie.loom-back-compat")
}

@Suppress("UNCHECKED_CAST")
val info = (groovy.json.JsonSlurper().parse(rootProject.file("versions.json")) as Map<String, Map<String, Any>>).getValue(sc.current.version)
val javaVersion = info["java"] as Int
val modVersion = property("mod_version") as String
val newOptionsScreen = sc.current.parsed >= "26.3"

version = "$modVersion+${sc.current.version}"
group = "com.configurabledaysnights"
base.archivesName = "configurable-days-and-nights-fabric"

java {
	toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
}

tasks.withType<JavaCompile>().configureEach {
	options.encoding = "UTF-8"
	options.release = javaVersion
}

sourceSets.main {
	java.exclude("**/forge/**", "**/neoforge/**", "**/platform/LevelClock.java")
	// 26.3 rebuilt the World Options screen, so the button is added another way there.
	if (newOptionsScreen) java.exclude("**/mixin/client/**", "**/client/LengthButton.java")
	else java.exclude("**/mixin/fabric/WorldOptionsScreenMixin.java")
}

dependencies {
	minecraft("com.mojang:minecraft:${sc.current.version}")
	if (sc.current.parsed < "26.1") {
		mappings(loom.officialMojangMappings())
	}
	modImplementation("net.fabricmc:fabric-loader:${property("fabric_loader")}")
}

tasks.processResources {
	val values = mapOf("version" to modVersion, "minecraft" to info["fabric"], "java" to javaVersion,
		"mixins" to "\"fabric.CommandsMixin\", \"fabric.ServerClockManagerMixin\"",
		"clientMixins" to if (newOptionsScreen) "\"fabric.WorldOptionsScreenMixin\"" else "\"client.ScreenMixin\"")
	inputs.properties(values)
	filesMatching(listOf("fabric.mod.json", "*.mixins.json")) { expand(values) }
	exclude("META-INF/*.toml", "pack.mcmeta", "configurabledaysnights.png")
}

tasks.register<Copy>("collect") {
	group = "build"
	from(loomx.modJar)
	into(rootProject.layout.buildDirectory.dir("jars"))
}
