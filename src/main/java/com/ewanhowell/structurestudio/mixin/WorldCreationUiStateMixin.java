package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.client.SaveFolderScreen;
import com.ewanhowell.structurestudio.client.StructureStudioClient;
import net.minecraft.client.gui.screens.worldselection.PresetEditor;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.world.Difficulty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldCreationUiState.class)
public abstract class WorldCreationUiStateMixin {
  @Shadow
  public abstract WorldCreationContext getSettings();

  @Unique
  private boolean structureStudio$selected() {
    return StructureStudioClient.isStudioWorld(getSettings());
  }

  @Inject(method = "getGameMode", at = @At("HEAD"), cancellable = true)
  private void structureStudio$creative(CallbackInfoReturnable<WorldCreationUiState.SelectedGameMode> info) {
    if (structureStudio$selected()) info.setReturnValue(WorldCreationUiState.SelectedGameMode.CREATIVE);
  }

  @Inject(method = "getDifficulty", at = @At("HEAD"), cancellable = true)
  private void structureStudio$normal(CallbackInfoReturnable<Difficulty> info) {
    if (structureStudio$selected()) info.setReturnValue(Difficulty.NORMAL);
  }

  @Inject(method = "isAllowCommands", at = @At("HEAD"), cancellable = true)
  private void structureStudio$commands(CallbackInfoReturnable<Boolean> info) {
    if (structureStudio$selected()) info.setReturnValue(true);
  }

  @Inject(method = {"isGenerateStructures", "isBonusChest"}, at = @At("HEAD"), cancellable = true)
  private void structureStudio$noExtras(CallbackInfoReturnable<Boolean> info) {
    if (structureStudio$selected()) info.setReturnValue(false);
  }

  @Inject(method = "getPresetEditor", at = @At("HEAD"), cancellable = true)
  private void structureStudio$saveFolder(CallbackInfoReturnable<PresetEditor> info) {
    if (structureStudio$selected()) info.setReturnValue(SaveFolderScreen::forNewWorld);
  }
}
