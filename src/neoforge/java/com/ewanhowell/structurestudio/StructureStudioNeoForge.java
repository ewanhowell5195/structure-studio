package com.ewanhowell.structurestudio;

import com.ewanhowell.structurestudio.editor.EntityEditor;
import com.ewanhowell.structurestudio.editor.EntityEditorMenu;
import com.ewanhowell.structurestudio.loot.LootTargets;
import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.MobDespawnEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(StructureStudio.ID)
public class StructureStudioNeoForge {
  private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, StructureStudio.ID);
  private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, StructureStudio.ID);
  static final DeferredHolder<MenuType<?>, MenuType<EntityEditorMenu>> ENTITY_EDITOR = MENUS.register("entity_editor", () -> IMenuTypeExtension.create((containerId, inventory, buf) -> new EntityEditorMenu(containerId, inventory, null, EntityEditorMenu.OpenData.STREAM_CODEC.decode(buf))));

  static {
    GENERATORS.register("structures", () -> StructureStudioGenerator.CODEC);
  }

  public StructureStudioNeoForge(IEventBus bus) {
    GENERATORS.register(bus);
    MENUS.register(bus);
    bus.addListener(StructureStudioNeoForge::registerPayloads);
    NeoForge.EVENT_BUS.addListener((LevelEvent.Load event) -> StructureStudio.levelLoad(event.getLevel()));
    NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> StructureStudio.serverStarted(event.getServer()));
    NeoForge.EVENT_BUS.addListener((EntityTickEvent.Pre event) -> {
      if (StructureStudio.skipsTick(event.getEntity())) event.setCanceled(true);
    });
    NeoForge.EVENT_BUS.addListener((MobDespawnEvent event) -> {
      if (StructureStudio.keepsMob(event.getEntity())) event.setResult(MobDespawnEvent.Result.DENY);
    });
    NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> StudioCommands.register(event.getDispatcher(), event.getCommandSelection()));
    NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> Cleanup.aboutToStart(event.getServer()));
    NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
      if (event.getEntity() instanceof ServerPlayer player) StructureStudio.playerLoggedIn(player);
    });
    NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> UnsavedTracker.tick(event.getServer()));
    NeoForge.EVENT_BUS.addListener((ChunkEvent.Load event) -> {
      if (event.getChunk() instanceof LevelChunk chunk) UnsavedTracker.chunkLoaded(chunk);
    });
    NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
      if (!event.loadedFromDisk()) UnsavedTracker.touchEntity(event.getEntity());
    });
    NeoForge.EVENT_BUS.addListener((EntityLeaveLevelEvent event) -> UnsavedTracker.entityLeft(event.getEntity()));
    NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract event) -> UnsavedTracker.touchEntity(event.getTarget()));
    //? if <26.2 {
    /*NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteractSpecific event) -> UnsavedTracker.touchEntity(event.getTarget()));
    *///?}
    NeoForge.EVENT_BUS.addListener((AttackEntityEvent event) -> UnsavedTracker.touchEntity(event.getTarget()));
    NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> UnsavedTracker.touch(event.getLevel(), event.getPos()));
    NeoForge.EVENT_BUS.addListener((PlayerContainerEvent.Open event) -> {
      if (event.getEntity() instanceof ServerPlayer player) LootTargets.containerOpened(player, event.getContainer());
    });
    NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract event) -> {
      if (EntityEditor.tryOpen(event.getEntity(), event.getHand(), event.getTarget())) {
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
      }
    });
    //? if <26.2 {
    /*NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteractSpecific event) -> {
      if (EntityEditor.tryOpen(event.getEntity(), event.getHand(), event.getTarget())) {
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
      }
    });
    *///?}
  }

  private static void registerPayloads(RegisterPayloadHandlersEvent event) {
    PayloadRegistrar registrar = event.registrar(Network.VERSION).optional();
    for (Network.ToClient<?> payload : Network.TO_CLIENT) toClient(registrar, payload);
    for (Network.ToServer<?> payload : Network.TO_SERVER) toServer(registrar, payload);
  }

  private static <T extends CustomPacketPayload> void toClient(PayloadRegistrar registrar, Network.ToClient<T> payload) {
    registrar.playToClient(payload.type(), payload.codec(), (value, context) -> payload.handler().accept(value));
  }

  private static <T extends CustomPacketPayload> void toServer(PayloadRegistrar registrar, Network.ToServer<T> payload) {
    registrar.playToServer(payload.type(), payload.codec(), (value, context) -> payload.handler().accept(value, (ServerPlayer) context.player()));
  }
}
