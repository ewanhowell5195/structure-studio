package com.ewanhowell.structurestudio.editor;

import com.ewanhowell.structurestudio.Platform;
import com.ewanhowell.structurestudio.StructureStudio;
import com.ewanhowell.structurestudio.StudioWorldPayload;
import com.ewanhowell.structurestudio.loot.LootTargets;
import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;

public final class EntityEditor {
  public static boolean tryOpen(Player player, InteractionHand hand, Entity target) {
    if (hand != InteractionHand.MAIN_HAND || target instanceof ContainerEntity && !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty() || target instanceof Player) return false;
    if (player.level().isClientSide()) return StudioWorldPayload.clientInStudioWorld && StructureStudio.gamemaster(player) && !player.isSpectator();
    if (!(player instanceof ServerPlayer serverPlayer) || !LootTargets.canEdit(serverPlayer) || !Platform.canSend(serverPlayer, EditorPayloads.Snapshot.TYPE)) return false;
    Platform.openEntityEditor(serverPlayer, target);
    return true;
  }

  public static void apply(EditorPayloads.Apply payload, ServerPlayer player) {
    if (LootTargets.canEdit(player) && player.containerMenu instanceof EntityEditorMenu menu && menu.containerId == payload.containerId()) menu.apply(payload.tag());
  }

  public static boolean movable(Entity entity) {
    return !(entity instanceof Player) && !(entity instanceof ItemEntity) && !(entity instanceof Display) && entity.isAlive() && !entity.isPassenger();
  }

  public static void move(EditorPayloads.Move payload, ServerPlayer player) {
    if (!LootTargets.canEdit(player)) return;
    Entity entity = StructureStudio.level(player).getEntity(payload.entityId());
    if (entity == null || !movable(entity) || entity.distanceToSqr(player) > 64 * 64 || payload.pos().distanceToSqr(entity.position()) > 64 * 64) return;
    UnsavedTracker.touchEntity(entity);
    if (payload.rotated()) {
      entity.setYRot(Mth.wrapDegrees(payload.yaw()));
      entity.setYHeadRot(entity.getYRot());
      entity.setYBodyRot(entity.getYRot());
    } else {
      entity.snapTo(payload.pos().x, payload.pos().y, payload.pos().z, entity.getYRot(), entity.getXRot());
    }
    UnsavedTracker.touchEntity(entity);
  }
}
