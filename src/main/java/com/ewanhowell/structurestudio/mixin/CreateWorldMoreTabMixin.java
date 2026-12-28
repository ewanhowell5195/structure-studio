package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.client.StructureStudioClient;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$MoreTab")
public class CreateWorldMoreTabMixin {
  @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/layouts/GridLayout$RowHelper;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;", ordinal = 0))
  private LayoutElement structureStudio$lockGameRules(GridLayout.RowHelper helper, LayoutElement element, @Local(argsOnly = true) CreateWorldScreen screen) {
    LayoutElement added = helper.addChild(element);
    if (added instanceof AbstractWidget button) screen.getUiState().addListener(state -> button.active = !StructureStudioClient.isStudioWorld(state.getSettings()));
    return added;
  }
}
