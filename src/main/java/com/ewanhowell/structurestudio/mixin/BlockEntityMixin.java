package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntity.class)
public abstract class BlockEntityMixin {
  @Shadow
  protected Level level;

  @Shadow
  @Final
  protected BlockPos worldPosition;

  @Inject(method = "setChanged()V", at = @At("HEAD"))
  private void structureStudio$changed(CallbackInfo info) {
    if (level != null && !level.isClientSide()) UnsavedTracker.touch(level, worldPosition);
  }
}
