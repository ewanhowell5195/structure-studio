package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.StructureStudio;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateBaseMixin {
  @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
  private void structureStudio$alwaysSurvive(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> info) {
    if (level instanceof Level world && StructureStudio.generator(world) != null) info.setReturnValue(true);
  }
}
