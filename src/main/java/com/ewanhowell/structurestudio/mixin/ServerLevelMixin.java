package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
  @Inject(method = "tick", at = @At("HEAD"))
  private void structureStudio$tickStart(BooleanSupplier hasTimeLeft, CallbackInfo info) {
    UnsavedTracker.levelTicking(true);
  }

  @Inject(method = "tick", at = @At("RETURN"))
  private void structureStudio$tickEnd(BooleanSupplier hasTimeLeft, CallbackInfo info) {
    UnsavedTracker.levelTicking(false);
  }

  @Inject(method = "addWorldGenChunkEntities", at = @At("HEAD"))
  private void structureStudio$generating(Stream<Entity> entities, CallbackInfo info) {
    UnsavedTracker.generating(true);
  }

  @Inject(method = "addWorldGenChunkEntities", at = @At("RETURN"))
  private void structureStudio$generated(Stream<Entity> entities, CallbackInfo info) {
    UnsavedTracker.generating(false);
  }
}
