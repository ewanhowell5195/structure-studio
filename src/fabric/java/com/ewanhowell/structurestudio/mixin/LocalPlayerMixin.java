package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.client.EntityHandles;
//? if >=1.21.2 {
import net.minecraft.client.player.ClientInput;
//?} else {
/*import net.minecraft.client.player.Input;
*///?}
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
  //? if >=1.21.2 {
  @Shadow
  public ClientInput input;

  //? if >=1.21.4 {
  @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;tick()V", shift = At.Shift.AFTER))
  //?} else {
  /*@Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;tick(ZF)V", shift = At.Shift.AFTER))
  *///?}
  //?} else {
  /*@Shadow
  public Input input;

  @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/Input;tick(ZF)V", shift = At.Shift.AFTER))
  *///?}
  private void structureStudio$movementInput(CallbackInfo ci) {
    EntityHandles.blockFlight(input);
  }
}
