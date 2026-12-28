package com.ewanhowell.structurestudio.mixin;

//? if >=26.4 {
import com.ewanhowell.structurestudio.client.LootTabs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
//?} else {
/*import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
*///?}
import org.spongepowered.asm.mixin.Mixin;
//? if >=26.4 {
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
//?}

//? if >=26.4 {
@Mixin(SlotWidget.class)
//?} else {
/*@Mixin(AbstractContainerScreen.class)
*///?}
public abstract class SlotWidgetMixin {
  //? if >=26.4 {
  @Shadow
  @Final
  protected Minecraft minecraft;

  @Unique
  private LootTabs structureStudio$tabs() {
    return minecraft.gui.screen() instanceof LootTabs.Host host ? host.structureStudio$lootTabs() : null;
  }

  @Redirect(method = {"extractWidgetRenderState", "extractTooltipForNextRenderPass", "isActive"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;isActive()Z"))
  private boolean structureStudio$slotActive(Slot slot) {
    LootTabs tabs = structureStudio$tabs();
    return slot.isActive() && (tabs == null || !tabs.hidesSlot(slot));
  }

  @Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;getItem()Lnet/minecraft/world/item/ItemStack;"))
  private ItemStack structureStudio$slotItem(Slot slot) {
    LootTabs tabs = structureStudio$tabs();
    return tabs == null ? slot.getItem() : tabs.displayed(slot);
  }

  @Redirect(method = "updateTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/inventory/SlotWidget$TooltipProvider;forSlot(Lnet/minecraft/world/inventory/Slot;)Lnet/minecraft/client/gui/components/Tooltip;"))
  private Tooltip structureStudio$tooltip(SlotWidget.TooltipProvider provider, Slot slot) {
    LootTabs tabs = structureStudio$tabs();
    if (tabs == null) return provider.forSlot(slot);
    ItemStack item = tabs.displayed(slot);
    return item.isEmpty() ? provider.forEmptySlot(slot) : provider.forFilledSlot(slot, item);
  }
  //?}
}
