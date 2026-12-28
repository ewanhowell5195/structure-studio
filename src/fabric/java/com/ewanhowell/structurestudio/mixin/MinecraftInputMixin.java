package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.client.StructureStudioClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftInputMixin {
  @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
  private void structureStudio$attack(CallbackInfoReturnable<Boolean> cir) {
    if (StructureStudioClient.click(true, false)) cir.setReturnValue(false);
  }

  @Inject(method = "startUseItem", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;rightClickDelay:I", shift = At.Shift.AFTER), cancellable = true)
  private void structureStudio$use(CallbackInfo ci) {
    if (StructureStudioClient.click(false, true)) ci.cancel();
  }

  //? if >=26.1 {
  @Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
  //?} else {
  /*@Inject(method = "pickBlock", at = @At("HEAD"), cancellable = true)
  *///?}
  private void structureStudio$pick(CallbackInfo ci) {
    if (StructureStudioClient.click(false, false)) ci.cancel();
  }
}
