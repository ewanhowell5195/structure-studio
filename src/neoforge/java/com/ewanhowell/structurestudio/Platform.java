package com.ewanhowell.structurestudio;

import com.ewanhowell.structurestudio.editor.EntityEditorMenu;
//? if >=26.4 {
import net.minecraft.network.RegistryFriendlyByteBuf;
//?}
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
//? if >=26.4 {
import net.minecraft.world.inventory.AbstractContainerMenu;
//?}
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.network.PacketDistributor;

public final class Platform {
  private static final String EPOCH_KEY = "structure_studio_epoch";

  public static void send(ServerPlayer player, CustomPacketPayload payload) {
    PacketDistributor.sendToPlayer(player, payload);
  }

  public static boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
    return player.connection.hasChannel(type);
  }

  public static MenuType<EntityEditorMenu> entityEditor() {
    return StructureStudioNeoForge.ENTITY_EDITOR.get();
  }

  public static void openEntityEditor(ServerPlayer player, Entity target) {
    EntityEditorMenu.OpenData data = EntityEditorMenu.OpenData.of(target);
    //? if >=26.4 {
    player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new EntityEditorMenu(containerId, inventory, target, data), target.getDisplayName()) {
      @Override
      public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        EntityEditorMenu.OpenData.STREAM_CODEC.encode(buffer, data);
      }
    });
    //?} else {
    /*player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new EntityEditorMenu(containerId, inventory, target, data), target.getDisplayName()), buf -> EntityEditorMenu.OpenData.STREAM_CODEC.encode(buf, data));
    *///?}
  }

  public static int epoch(ServerPlayer player) {
    return Nbt.getInt(player.getPersistentData(), EPOCH_KEY);
  }

  public static void epoch(ServerPlayer player, int epoch) {
    player.getPersistentData().putInt(EPOCH_KEY, epoch);
  }
}
