package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.StructureStudio;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RandomizableContainer.class)
public interface RandomizableContainerMixin {
  @Inject(method = "unpackLootTable", at = @At("HEAD"), cancellable = true)
  private void structureStudio$keepLootTable(Player player, CallbackInfo info) {
    if (StructureStudio.generator(((RandomizableContainer) this).getLevel()) != null) info.cancel();
  }
}
