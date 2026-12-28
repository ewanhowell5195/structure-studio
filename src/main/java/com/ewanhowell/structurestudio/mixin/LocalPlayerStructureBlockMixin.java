package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.client.StudioBlockScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerStructureBlockMixin {
  @Inject(method = "openStructureBlock", at = @At("HEAD"), cancellable = true)
  private void structureStudio$openStudioBlock(StructureBlockEntity structureBlock, CallbackInfo info) {
    if (!StudioBlockScreen.handles(structureBlock)) return;
    Minecraft.getInstance().gui.setScreen(new StudioBlockScreen(structureBlock));
    info.cancel();
  }
}
