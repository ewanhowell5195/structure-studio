package com.ewanhowell.structurestudio;

import com.ewanhowell.structurestudio.editor.EntityEditor;
import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionResult;

public class StructureStudioFabric implements ModInitializer {
  @Override
  public void onInitialize() {
    Registry.register(BuiltInRegistries.CHUNK_GENERATOR, StructureStudio.id("structures"), StructureStudioGenerator.CODEC);
    Registry.register(BuiltInRegistries.MENU, StructureStudio.id("entity_editor"), Platform.ENTITY_EDITOR);
    for (Network.ToClient<?> payload : Network.TO_CLIENT) toClient(payload);
    for (Network.ToServer<?> payload : Network.TO_SERVER) toServer(payload);
    ServerLevelEvents.LOAD.register((server, level) -> StructureStudio.levelLoad(level));
    ServerLifecycleEvents.SERVER_STARTED.register(StructureStudio::serverStarted);
    CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> StudioCommands.register(dispatcher, environment));
    ServerLifecycleEvents.SERVER_STARTING.register(Cleanup::aboutToStart);
    ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> StructureStudio.playerLoggedIn(handler.player));
    ServerTickEvents.END_SERVER_TICK.register(UnsavedTracker::tick);
    ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> UnsavedTracker.chunkLoaded(chunk));
    ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> UnsavedTracker.entityLeft(entity));
    UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
      UnsavedTracker.touchEntity(entity);
      return InteractionResult.PASS;
    });
    AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
      UnsavedTracker.touchEntity(entity);
      return InteractionResult.PASS;
    });
    UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
      UnsavedTracker.touch(level, hit.getBlockPos());
      return InteractionResult.PASS;
    });
    UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> EntityEditor.tryOpen(player, hand, entity) ? InteractionResult.SUCCESS : InteractionResult.PASS);
  }

  private static <T extends CustomPacketPayload> void toClient(Network.ToClient<T> payload) {
    PayloadTypeRegistry.clientboundPlay().register(payload.type(), payload.codec());
  }

  private static <T extends CustomPacketPayload> void toServer(Network.ToServer<T> payload) {
    PayloadTypeRegistry.serverboundPlay().register(payload.type(), payload.codec());
    ServerPlayNetworking.registerGlobalReceiver(payload.type(), (value, context) -> payload.handler().accept(value, context.player()));
  }
}
