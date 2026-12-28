package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PersistentEntitySectionManager.class)
public abstract class PersistentEntitySectionManagerMixin {
  @Inject(method = "addEntity", at = @At("HEAD"))
  private void structureStudio$added(EntityAccess access, boolean loadedFromDisk, CallbackInfoReturnable<Boolean> cir) {
    if (!loadedFromDisk && access instanceof Entity entity) UnsavedTracker.touchEntity(entity);
  }
}
