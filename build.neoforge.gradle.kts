import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
	id("net.neoforged.moddev") version "2.0.149"
	id("structure-studio.mod")
}

mod {
	resourceProperties.put("neoforge", sc.properties.getOrNull("mod.neoforge_min") ?: sc.properties["deps.neoforge"])
}

neoForge {
	version = sc.properties["deps.neoforge"]

	runs {
		register("server") {
			server()
			gameDirectory = file("run")
			programArgument("--nogui")
		}
		register("client") {
			client()
			gameDirectory = file("run")
		}
	}

	mods {
		register(sc.properties["mod.id"]) {
			sourceSet(sourceSets.main.get())
		}
	}
}

tasks.named("createMinecraftArtifacts") {
	dependsOn("stonecutterGenerate")
	usesService(StonecutterTaskMutexService.create(gradle, name))
}
