plugins {
	id("dev.kikugie.stonecutter")
	id("net.neoforged.moddev") version "2.0.150" apply false
	id("net.neoforged.moddev.legacyforge") version "2.0.150" apply false
}

stonecutter active "26.3-fabric"

stonecutter parameters {
	constants.match(current.project.substringAfterLast('-'), "fabric", "forge", "neoforge")
}
