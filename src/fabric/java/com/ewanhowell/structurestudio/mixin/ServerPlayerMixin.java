package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.loot.LootTargets;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalInt;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
  @Inject(method = "openMenu", at = @At("RETURN"))
  private void structureStudio$opened(MenuProvider provider, CallbackInfoReturnable<OptionalInt> cir) {
    ServerPlayer player = (ServerPlayer) (Object) this;
    if (cir.getReturnValue().isPresent()) LootTargets.containerOpened(player, player.containerMenu);
  }
}
