package com.ewanhowell.structurestudio.mixin;

//? if >=26.1 {
import com.ewanhowell.structurestudio.client.LootTabs;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?}
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

@Mixin(Screen.class)
public abstract class ScreenBackgroundMixin {
  //? if >=26.4 {
  @Inject(method = "extractBackground", at = @At("TAIL"))
  private void structureStudio$beginBackground(GuiGraphicsExtractor graphics, CallbackInfo info) {
    if ((Object) this instanceof LootTabs.Host host) host.structureStudio$beginBackground(graphics);
  }

  @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", shift = At.Shift.AFTER))
  private void structureStudio$endBackground(GuiGraphicsExtractor graphics, CallbackInfo info) {
    if ((Object) this instanceof LootTabs.Host host) host.structureStudio$endBackground(graphics);
  }
  //?} else if >=26.1 {
  /*@Inject(method = "extractBackground", at = @At("TAIL"))
  private void structureStudio$beginBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
    if ((Object) this instanceof LootTabs.Host host) host.structureStudio$beginBackground(graphics);
  }

  @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", shift = At.Shift.AFTER))
  private void structureStudio$endBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
    if ((Object) this instanceof LootTabs.Host host) host.structureStudio$endBackground(graphics);
  }
  *///?}
}
