package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StructureBlockEntity.class)
public abstract class StructureBlockEntityMixin {
  @Inject(method = "saveStructure(Z)Z", at = @At("RETURN"))
  private void structureStudio$saved(boolean writeToDisk, CallbackInfoReturnable<Boolean> info) {
    if (writeToDisk && info.getReturnValueZ()) UnsavedTracker.saved((StructureBlockEntity) (Object) this);
  }
}
