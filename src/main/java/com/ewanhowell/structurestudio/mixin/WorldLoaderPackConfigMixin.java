package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.client.WorldStructures;
import com.mojang.datafixers.util.Pair;
import net.minecraft.server.WorldLoader;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.world.level.WorldDataConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldLoader.PackConfig.class)
public class WorldLoaderPackConfigMixin {
  @Inject(method = "createResourceManager", at = @At("RETURN"))
  private void structureStudio$remember(CallbackInfoReturnable<Pair<WorldDataConfiguration, CloseableResourceManager>> info) {
    WorldStructures.remember(info.getReturnValue().getFirst(), info.getReturnValue().getSecond());
  }
}
