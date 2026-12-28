package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.client.StructureVoids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StructureVoidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StructureVoidBlock.class)
public abstract class StructureVoidBlockMixin {
  @Unique
  private static final VoxelShape structureStudio$HELD_SHAPE = Block.box(4, 4, 4, 12, 12, 12);

  @Inject(method = "getShape", at = @At("HEAD"), cancellable = true)
  private void structureStudio$shape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> info) {
    if (level instanceof Level world && world.isClientSide() && StructureVoids.shown(pos)) return;
    info.setReturnValue(context.isHoldingItem(Items.STRUCTURE_VOID) ? structureStudio$HELD_SHAPE : Shapes.empty());
  }
}
