package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.StructureStudio;
import net.minecraft.core.BlockPos;
//? if >=1.21.2 {
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
//?} else {
/*import net.minecraft.world.level.Level;
*///?}
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FlowingFluid.class)
public class FlowingFluidMixin {
  @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
  //? if >=1.21.2 {
  private void structureStudio$noFlow(ServerLevel level, BlockPos pos, BlockState blockState, FluidState state, CallbackInfo info) {
  //?} else {
  /*private void structureStudio$noFlow(Level level, BlockPos pos, FluidState state, CallbackInfo info) {
  *///?}
    if (StructureStudio.generator(level) != null) info.cancel();
  }
}
