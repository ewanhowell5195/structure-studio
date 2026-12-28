package com.ewanhowell.structurestudio;

import com.ewanhowell.structurestudio.editor.EntityEditorMenu;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

public final class Platform {
  static final MenuType<EntityEditorMenu> ENTITY_EDITOR = new ExtendedMenuType<>((containerId, inventory, data) -> new EntityEditorMenu(containerId, inventory, null, data), EntityEditorMenu.OpenData.STREAM_CODEC);
  private static final AttachmentType<Integer> EPOCH = AttachmentRegistry.<Integer>builder().persistent(Codec.INT).buildAndRegister(StructureStudio.id("epoch"));

  public static void send(ServerPlayer player, CustomPacketPayload payload) {
    ServerPlayNetworking.send(player, payload);
  }

  public static boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
    return ServerPlayNetworking.canSend(player, type);
  }

  public static MenuType<EntityEditorMenu> entityEditor() {
    return ENTITY_EDITOR;
  }

  public static void openEntityEditor(ServerPlayer player, Entity target) {
    EntityEditorMenu.OpenData data = EntityEditorMenu.OpenData.of(target);
    player.openMenu(new ExtendedMenuProvider<EntityEditorMenu.OpenData>() {
      @Override
      public EntityEditorMenu.OpenData getScreenOpeningData(ServerPlayer opener) {
        return data;
      }

      @Override
      public Component getDisplayName() {
        return target.getDisplayName();
      }

      @Override
      public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
        return new EntityEditorMenu(containerId, inventory, target, data);
      }
    });
  }

  public static int epoch(ServerPlayer player) {
    return player.getAttachedOrElse(EPOCH, 0);
  }

  public static void epoch(ServerPlayer player, int epoch) {
    player.setAttached(EPOCH, epoch);
  }
}
