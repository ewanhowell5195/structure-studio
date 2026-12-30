stonecutter active "26.4.1-fabric"

stonecutter parameters {
	val (version, loader) = current.project.split('-', limit = 2)

	properties {
		tags(version, loader)
	}

	constants {
		match(loader, "fabric", "neoforge")
	}

	replacements {
		string(current.parsed >= "26.3" && current.parsed < "26.4") {
			replace("com.mojang.blaze3d.pipeline.RenderPipeline;", "com.mojang.renderpearl.api.pipeline.RenderPipeline;")
		}
		string(current.parsed < "26.4") {
			replace("client.renderer.pipeline.RenderPipelines;", "client.renderer.RenderPipelines;")
			replace("import net.minecraft.commands.arguments.StringArgument;", "import com.mojang.brigadier.arguments.StringArgumentType;")
			replace("StringArgument.greedyString()", "StringArgumentType.greedyString()")
			replace("StringArgument.getString(", "StringArgumentType.getString(")
			replace("import net.minecraft.commands.suggestions.SuggestionContext;", "import net.minecraft.commands.SharedSuggestionProvider;")
			replace("SuggestionContext.matchesSubStr(", "SharedSuggestionProvider.matchesSubStr(")
		}
		string(current.parsed >= "1.21.11" && current.parsed < "26.4") {
			replace("Commands.hasPermission(CommandPermissionLevels.", "Commands.hasPermission(Commands.")
		}
		string(current.parsed < "26.3") {
			replace("com.mojang.renderpearl.api.pipeline.PrimitiveTopology;", "com.mojang.blaze3d.PrimitiveTopology;")
			replace("event.keycode()", "event.scancode()")
			replace(".getStructureTemplateManager()", ".getStructureManager()")
			replace("poseStack.rotate(camera.orientation)", "poseStack.mulPose(camera.orientation)")
		}

		string(current.parsed < "26.2") {
			replace("Minecraft.getInstance().gui.setScreen(", "Minecraft.getInstance().setScreen(")
			replace("minecraft.gui.setScreen(", "minecraft.setScreen(")
			replace("minecraft.gui.screen()", "minecraft.screen")
			replace(".gui.hud.setOverlayMessage(", ".gui.setOverlayMessage(")
			replace(".gui.hud.getChat()", ".gui.getChat()")
			replace(".mainCamera()", ".getMainCamera()")
			replace("block.entity.BlockEntityTypes;", "block.entity.BlockEntityType;")
			replace("BlockEntityTypes.STRUCTURE_BLOCK", "BlockEntityType.STRUCTURE_BLOCK")
			replace("world.entity.EntityTypes;", "world.entity.EntityType;")
			replace("EntityTypes.TEXT_DISPLAY", "EntityType.TEXT_DISPLAY")
		}

		string(current.parsed < "26.1") {
			replace("ChunkPos.pack(", "ChunkPos.asLong(")
			replace("chunk.pack()", "chunk.toLong()")
			replace("chunk.x(), chunk.z()", "chunk.x, chunk.z")
			replace(".addClientSystemMessage(", ".addMessage(")
			replace("LightCoordsUtil.FULL_BRIGHT", "LightTexture.FULL_BRIGHT")
			replace("import net.minecraft.util.LightCoordsUtil;", "import net.minecraft.client.renderer.LightTexture;")
			replace("renderer.state.level.CameraRenderState", "renderer.state.CameraRenderState")
			replace("ContainerInput", "ClickType")
			replace("GuiGraphicsExtractor graphics", "GuiGraphics graphics")
			replace("client.gui.GuiGraphicsExtractor;", "client.gui.GuiGraphics;")
			replace("client/gui/GuiGraphicsExtractor;", "client/gui/GuiGraphics;")
			replace("graphics.text(", "graphics.drawString(")
			replace("graphics.centeredText(", "graphics.drawCenteredString(")
			replace("RenderLevelStageEvent.AfterOpaqueFeatures", "RenderLevelStageEvent.AfterEntities")
			replace("new Matrix4f(event.getModelViewMatrix())", "event.getModelViewMatrix()")
			replace("fabric.api.menu.v1.ExtendedMenuProvider", "fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory")
			replace("fabric.api.menu.v1.ExtendedMenuType", "fabric.api.screenhandler.v1.ExtendedScreenHandlerType")
			replace("new ExtendedMenuType<>", "new ExtendedScreenHandlerType<>")
			replace("new ExtendedMenuProvider<", "new ExtendedScreenHandlerFactory<")
			replace("ServerLevelEvents", "ServerWorldEvents")
			replace("PayloadTypeRegistry.clientboundPlay()", "PayloadTypeRegistry.playS2C()")
			replace("PayloadTypeRegistry.serverboundPlay()", "PayloadTypeRegistry.playC2S()")
			replace("CHUNK_LOAD.register((level, chunk, generated) ->", "CHUNK_LOAD.register((level, chunk) ->")
			replace("ScreenEvents.beforeExtract(", "ScreenEvents.beforeRender(")
			replace("ScreenEvents.afterExtract(", "ScreenEvents.afterRender(")
			replace("v1.level.LevelRenderEvents;", "v1.world.WorldRenderEvents;")
			replace("LevelRenderEvents.AFTER_SOLID_FEATURES", "WorldRenderEvents.AFTER_ENTITIES")
		}
		string(current.parsed < "1.21.11") {
			replace("Identifier", "ResourceLocation")
			replace("dimension.identifier()", "dimension.location()")
			replace("lootTable().identifier()", "lootTable().location()")
			replace("ResourceKey::identifier", "ResourceKey::location")
			replace("camera.position()", "camera.getPosition()")
			replace("view.position()", "view.getPosition()")
			replace("camera.forwardVector()", "camera.getLookVector()")
			replace("animal.equine.AbstractHorse", "animal.horse.AbstractHorse")
			replace("npc.villager.AbstractVillager", "npc.AbstractVillager")
			replace("Commands.hasPermission(CommandPermissionLevels.", "source -> source.hasPermission(Commands.")
			replace("CycleButton.builder(choice.display(), current).withValues(values)", "CycleButton.builder(choice.display()).withValues(values).withInitialValue(current)")
		}
		string(current.parsed < "1.21.9") {
			replace("getChunkSource().sendToTrackingPlayers(", "getChunkSource().broadcast(")
			replace("isSingleplayerOwner(player.nameAndId())", "isSingleplayerOwner(player.getGameProfile())")
			replace("getWindow().handle()", "getWindow().getWindow()")
		}
		string(current.parsed >= "1.21.6" && current.parsed < "26.4") {
			replace("graphics.setTooltipForNextFrame(Component.", "graphics.setTooltipForNextFrame(font, Component.")
			replace("blitSprite(GuiPipeline.TEXTURED, ", "blitSprite(RenderPipelines.GUI_TEXTURED, ")
		}
		string(current.parsed < "1.21.6") {
			replace("graphics.setTooltipForNextFrame(Component.", "graphics.renderTooltip(font, Component.")
		}
		string(current.parsed >= "1.21.2" && current.parsed < "1.21.6") {
			replace("blitSprite(GuiPipeline.TEXTURED, ", "blitSprite(RenderType::guiTextured, ")
		}
		string(current.parsed < "1.21.5") {
			replace("TagParser.parseCompoundFully(", "TagParser.parseTag(")
			replace(".snapTo(", ".moveTo(")
			replace("number.floatValue()", "number.getAsFloat()")
			replace("number.doubleValue()", "number.getAsDouble()")
			replace("number.longValue()", "number.getAsLong()")
			replace("registryOf(value.value(),", "registryOf(value.getAsString(),")
			replace("new ClickEvent.RunCommand(command)", "new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)")
			replace("new HoverEvent.ShowText(", "new HoverEvent(HoverEvent.Action.SHOW_TEXT, ")
		}
		string(current.parsed < "1.21.2") {
			replace("level.getMinY()", "level.getMinBuildHeight()")
			replace("height.getMinY()", "height.getMinBuildHeight()")
			replace("level.getMaxY()", "level.getMaxBuildHeight() - 1")
			replace("getMinSectionY()", "getMinSection()")
			replace("getMaxSectionY()", "getMaxSection() - 1")
			replace("blitSprite(GuiPipeline.TEXTURED, ", "blitSprite(")
			replace(".markUnsaved()", ".setUnsaved(true)")
		}
	}
}
