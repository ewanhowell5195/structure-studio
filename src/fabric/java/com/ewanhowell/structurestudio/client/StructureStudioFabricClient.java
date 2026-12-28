package com.ewanhowell.structurestudio.client;

import com.ewanhowell.structurestudio.Network;
//? if >=26.4 {
import com.ewanhowell.structurestudio.StructureStudio;
import com.ewanhowell.structurestudio.editor.EntityEditorMenu;
//?} else {
/*import com.ewanhowell.structurestudio.Platform;
*///?}
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
//? if >=1.21.9 {
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
//?} else {
/*import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
*///?}
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
//? if >=26.4 {
import net.minecraft.client.core.registries.BuiltInClientRegistries;
//?}
import net.minecraft.client.gui.screens.MenuScreens;
//? if <26.4 {
/*import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
*///?}
//? if >=26.4 {
import net.minecraft.core.Registry;
//?}
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//? if <26.4 {
/*import net.minecraft.world.level.block.entity.BlockEntityTypes;
*///?}

public class StructureStudioFabricClient implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    for (Network.ToClient<?> payload : Network.TO_CLIENT) receive(payload);
    //? if >=26.4 {
    Registry.register(BuiltInClientRegistries.MENU_SCREEN, StructureStudio.id("entity_editor"), (MenuScreens.ScreenConstructor<EntityEditorMenu, EntityEditorScreen>) EntityEditorScreen::new);
    //?} else {
    /*BlockEntityRenderers.register(BlockEntityTypes.STRUCTURE_BLOCK, StructureStudioClient.LabelledStructureBlockRenderer::new);
    MenuScreens.register(Platform.entityEditor(), EntityEditorScreen::new);
    *///?}
    ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> StructureStudioClient.loggingOut());
    ClientTickEvents.END_CLIENT_TICK.register(client -> StructureStudioClient.tick());
    //? if >=1.21.9 {
    LevelRenderEvents.AFTER_SOLID_FEATURES.register(context -> StructureStudioClient.afterBlockEntities());
    //?} else {
    /*WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> StructureStudioClient.afterBlockEntities());
    *///?}
    ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
      //? if >=26.4 {
      ScreenEvents.beforeExtract(screen).register((rendered, graphics) -> LootTabs.beginRender(rendered));
      ScreenEvents.afterExtract(screen).register((rendered, graphics) -> LootTabs.endRender(rendered));
      //?} else {
      /*ScreenEvents.beforeExtract(screen).register((rendered, graphics, mouseX, mouseY, partialTick) -> LootTabs.beginRender(rendered));
      ScreenEvents.afterExtract(screen).register((rendered, graphics, mouseX, mouseY, partialTick) -> LootTabs.endRender(rendered));
      *///?}
    });
  }

  private static <T extends CustomPacketPayload> void receive(Network.ToClient<T> payload) {
    ClientPlayNetworking.registerGlobalReceiver(payload.type(), (value, context) -> payload.handler().accept(value));
  }
}
