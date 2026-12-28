plugins {
	id("dev.kikugie.loom-back-compat")
	id("structure-studio.mod")
}

mod {
	resourceProperties.put("loader", sc.properties["deps.fabric_loader"])
}

loom {
	mods {
		register(sc.properties["mod.id"]) {
			sourceSet(sourceSets.main.get())
		}
	}
}

dependencies {
	minecraft("com.mojang:minecraft:${sc.current.version}")
	loomx.applyMojangMappings()
	modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
	modImplementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
}
