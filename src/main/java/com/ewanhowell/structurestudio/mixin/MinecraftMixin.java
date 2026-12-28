package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.client.EntityHandles;
import com.ewanhowell.structurestudio.client.ResizeHandles;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
  @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
  private void structureStudio$holdHandle(boolean leftClick, CallbackInfo info) {
    if (ResizeHandles.dragging() || EntityHandles.dragging()) info.cancel();
  }
}
