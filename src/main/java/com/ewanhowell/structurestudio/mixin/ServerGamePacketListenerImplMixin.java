package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.Relocation;
import com.ewanhowell.structurestudio.StructureStudioGenerator;
import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.protocol.game.ServerboundSetStructureBlockPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
  @Shadow
  public ServerPlayer player;

  @Unique
  private BlockPos structureStudio$oldOffset;

  @Unique
  private Vec3i structureStudio$oldSize;

  @Inject(method = "handleSetStructureBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;canUseGameMasterBlocks()Z"))
  private void structureStudio$remember(ServerboundSetStructureBlockPacket packet, CallbackInfo info) {
    if (player.level().getBlockEntity(packet.getPos()) instanceof StructureBlockEntity blockEntity) {
      structureStudio$oldOffset = blockEntity.getStructurePos();
      structureStudio$oldSize = blockEntity.getStructureSize();
    } else {
      structureStudio$oldOffset = null;
      structureStudio$oldSize = null;
    }
  }

  @Inject(method = "handleSetStructureBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/StructureBlockEntity;hasStructureName()Z", ordinal = 0), cancellable = true)
  private void structureStudio$relocate(ServerboundSetStructureBlockPacket packet, CallbackInfo info) {
    if (structureStudio$oldOffset == null || !(player.level().getBlockEntity(packet.getPos()) instanceof StructureBlockEntity blockEntity)) return;
    if (StructureStudioGenerator.AUTHOR.equals(((StructureBlockEntityAccessor) blockEntity).structureStudio$author())) blockEntity.setStructureSize(StructureStudioGenerator.keepOversized(structureStudio$oldSize, blockEntity.getStructureSize()));
    StructureBlockEntity moved = Relocation.edited(player, blockEntity, structureStudio$oldOffset, structureStudio$oldSize);
    if (moved == null) return;
    Relocation.finish(player, packet, moved);
    info.cancel();
  }

  @Inject(method = "handleSetStructureBlock", at = @At("TAIL"))
  private void structureStudio$updated(ServerboundSetStructureBlockPacket packet, CallbackInfo info) {
    if (player.level().getBlockEntity(packet.getPos()) instanceof StructureBlockEntity blockEntity) UnsavedTracker.structureBlockUpdated(player.level(), blockEntity);
  }
}
