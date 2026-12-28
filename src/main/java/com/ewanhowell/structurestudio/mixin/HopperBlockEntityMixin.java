package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.loot.LootTargets;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HopperBlockEntity.class)
public class HopperBlockEntityMixin {
  @Inject(method = "setItem", at = @At("HEAD"))
  private void structureStudio$itemsReplaceLoot(int slot, ItemStack stack, CallbackInfo info) {
    LootTargets.itemPlaced((HopperBlockEntity) (Object) this, slot, stack);
  }
}
