package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.client.StructureStudioClient;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = {"net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$GameTab", "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$WorldTab"})
public class CreateWorldTabsMixin {
  @Redirect(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/worldselection/WorldCreationUiState;isDebug()Z"))
  private static boolean structureStudio$lockLikeDebug(WorldCreationUiState state) {
    return state.isDebug() || StructureStudioClient.isStudioWorld(state.getSettings());
  }

  @Redirect(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/worldselection/WorldCreationUiState;isHardcore()Z"), require = 0)
  private static boolean structureStudio$lockDifficulty(WorldCreationUiState state) {
    return state.isHardcore() || StructureStudioClient.isStudioWorld(state.getSettings());
  }
}
