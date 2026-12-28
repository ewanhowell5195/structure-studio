package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.client.StructureStudioClient;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$WorldTab")
public class CreateWorldCustomizeMixin {
  @Redirect(method = "*", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/Button;active:Z", opcode = Opcodes.PUTFIELD))
  private void structureStudio$allowCustomize(Button button, boolean active, WorldCreationUiState state) {
    button.active = active || StructureStudioClient.isStudioWorld(state.getSettings());
  }
}
