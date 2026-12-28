package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.client.Markers;
import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelMixin {
  @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("HEAD"))
  private void structureStudio$before(BlockPos pos, BlockState state, int flags, int recursionLeft, CallbackInfoReturnable<Boolean> info, @Share("old") LocalRef<BlockState> old) {
    Level level = (Level) (Object) this;
    if (level.isClientSide() || !UnsavedTracker.active(level)) return;
    UnsavedTracker.beforeBlockChange((ServerLevel) level, pos);
    old.set(level.getBlockState(pos));
  }

  @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("RETURN"))
  private void structureStudio$after(BlockPos pos, BlockState state, int flags, int recursionLeft, CallbackInfoReturnable<Boolean> info, @Share("old") LocalRef<BlockState> old) {
    if (info.getReturnValueZ() && old.get() != null) UnsavedTracker.blockChanged((Level) (Object) this, pos, old.get(), state);
    if (info.getReturnValueZ() && ((Level) (Object) this).isClientSide()) Markers.blockChanged(pos, state);
  }
}
