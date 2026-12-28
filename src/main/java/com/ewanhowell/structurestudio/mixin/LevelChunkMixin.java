package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {
  @Inject(method = "postProcessGeneration", at = @At("HEAD"))
  private void structureStudio$generating(CallbackInfo info) {
    UnsavedTracker.generating(true);
  }

  @Inject(method = "postProcessGeneration", at = @At("RETURN"))
  private void structureStudio$generated(CallbackInfo info) {
    UnsavedTracker.generating(false);
  }
}
