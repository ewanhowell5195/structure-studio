package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.StructureStudio;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobMixin {
  @Inject(method = "checkDespawn", at = @At("HEAD"), cancellable = true)
  private void structureStudio$keep(CallbackInfo ci) {
    if (StructureStudio.keepsMob((Mob) (Object) this)) ci.cancel();
  }
}
