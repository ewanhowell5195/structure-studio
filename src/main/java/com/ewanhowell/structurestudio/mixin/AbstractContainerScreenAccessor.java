package com.ewanhowell.structurestudio.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
  @Accessor("topPos")
  int structureStudio$topPos();

  @Accessor("imageHeight")
  int structureStudio$imageHeight();
}
