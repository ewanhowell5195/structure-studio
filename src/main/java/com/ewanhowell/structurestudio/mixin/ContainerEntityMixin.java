package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.StructureStudio;
import com.ewanhowell.structurestudio.loot.LootTargets;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ContainerEntity.class)
public interface ContainerEntityMixin {
  @Inject(method = "unpackChestVehicleLootTable", at = @At("HEAD"), cancellable = true)
  private void structureStudio$keepLootTable(Player player, CallbackInfo info) {
    if (StructureStudio.generator(((ContainerEntity) this).level()) != null) info.cancel();
  }

  @Inject(method = "setChestVehicleItem", at = @At("HEAD"))
  private void structureStudio$itemsReplaceLoot(int slot, ItemStack stack, CallbackInfo info) {
    LootTargets.itemPlaced((ContainerEntity) this, slot, stack);
  }
}
