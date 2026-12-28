package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.client.LootTabs;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=26.4 {
import net.minecraft.client.gui.components.inventory.SlotWidget;
//?}
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
//? if <26.4 {
/*import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
*///?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen implements LootTabs.Host {
  @Shadow
  protected int leftPos;
  @Shadow
  protected int topPos;
  //? if >=26.1 {
  @Shadow
  @Final
  protected int imageWidth;
  @Shadow
  @Final
  protected int imageHeight;
  //?} else {
  /*@Shadow
  protected int imageWidth;
  @Shadow
  protected int imageHeight;
  *///?}
  @Shadow
  protected int titleLabelX;
  @Shadow
  protected int titleLabelY;
  @Shadow
  @Final
  protected AbstractContainerMenu menu;

  @Unique
  private LootTabs structureStudio$tabs;
  @Unique
  private int structureStudio$baseTop;
  @Unique
  private boolean structureStudio$scissored;

  protected AbstractContainerScreenMixin(Component title) {
    super(title);
  }

  //? if >=26.4 {
  @Shadow
  protected abstract void extractLabels(GuiGraphicsExtractor graphics);

  @Shadow
  protected abstract void updateSlotWidgets();
  //?} else if >=26.1 {
  /*@Shadow
  protected abstract void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY);
  *///?} else {
  /*@Shadow
  protected abstract void renderBg(GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY);

  @Shadow
  protected abstract void renderLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY);
  *///?}

  @Unique
  private void structureStudio$build() {
    structureStudio$tabs.tick();
    structureStudio$baseTop = topPos;
    //? if >=26.4 {
    structureStudio$tabs.build(leftPos, topPos, imageWidth, widget -> addRenderableWidget(widget), offset -> {
      topPos = structureStudio$baseTop + offset;
      updateSlotWidgets();
    });
    //?} else {
    /*structureStudio$tabs.build(leftPos, topPos, imageWidth, widget -> addRenderableWidget(widget), offset -> topPos = structureStudio$baseTop + offset);
    *///?}
  }

  @Override
  public LootTabs structureStudio$lootTabs() {
    return structureStudio$tabs;
  }

  @Inject(method = "init", at = @At("TAIL"))
  private void structureStudio$init(CallbackInfo info) {
    if (structureStudio$tabs == null) structureStudio$tabs = LootTabs.create(menu);
    if (structureStudio$tabs != null) structureStudio$build();
  }

  @Inject(method = "tick", at = @At("TAIL"))
  private void structureStudio$tick(CallbackInfo info) {
    if (structureStudio$tabs == null && (structureStudio$tabs = LootTabs.create(menu)) != null) structureStudio$build();
    if (structureStudio$tabs != null) structureStudio$tabs.tick();
  }

  @Inject(method = "removed", at = @At("HEAD"))
  private void structureStudio$removed(CallbackInfo info) {
    if (structureStudio$tabs != null) structureStudio$tabs.forget();
  }

  //? if <26.1 {
  /*@Redirect(method = "renderBackground", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderBg(Lnet/minecraft/client/gui/GuiGraphicsExtractor;FII)V"))
  private void structureStudio$renderBg(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
    structureStudio$beginBackground(graphics);
    renderBg(graphics, partialTick, mouseX, mouseY);
    structureStudio$endBackground(graphics);
  }
  *///?}

  @Override
  public void structureStudio$beginBackground(GuiGraphicsExtractor graphics) {
    if (structureStudio$scissored || structureStudio$tabs == null || !structureStudio$tabs.lootOpen()) return;
    int bottom = topPos + structureStudio$tabs.chestBottom();
    structureStudio$tabs.renderWindow(graphics, leftPos, topPos - LootTabs.PANEL_HEIGHT, leftPos + imageWidth, bottom + 7);
    graphics.enableScissor(leftPos + 4, topPos + 4, leftPos + imageWidth - 4, bottom);
    structureStudio$scissored = true;
  }

  @Override
  public void structureStudio$endBackground(GuiGraphicsExtractor graphics) {
    if (!structureStudio$scissored) return;
    graphics.disableScissor();
    structureStudio$scissored = false;
  }

  //? if >=26.1 && <26.4 {
  /*@Redirect(method = {"extractSlots", "getHoveredSlot"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;isActive()Z"))
  *///?} else if >=1.21.2 && <26.1 {
  /*@Redirect(method = {"renderSlots", "getHoveredSlot"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;isActive()Z"))
  *///?} else if <1.21.2 {
  /*@Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;isActive()Z"))
  *///?}
  //? if <26.4 {
  /*private boolean structureStudio$slotActive(Slot slot) {
    return slot.isActive() && (structureStudio$tabs == null || !structureStudio$tabs.hidesSlot(slot));
  }
  *///?}

  //? if >=26.4 {
  @Redirect(method = "extractContents", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractLabels(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
  private void structureStudio$renderLabels(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics) {
    if (structureStudio$tabs == null || !structureStudio$tabs.lootOpen()) {
      extractLabels(graphics);
      return;
    }
  //?} else if >=26.1 {
  /*@Redirect(method = "extractContents", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractLabels(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"))
  *///?} else if >=1.21.6 {
  /*@Redirect(method = "renderContents", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderLabels(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"))
  *///?} else {
  /*@Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderLabels(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"))
  *///?}
  //? if >=26.1 && <26.4 {
  /*private void structureStudio$renderLabels(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    if (structureStudio$tabs == null || !structureStudio$tabs.lootOpen()) {
      extractLabels(graphics, mouseX, mouseY);
      return;
    }
  *///?} else if <26.1 {
  /*private void structureStudio$renderLabels(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    if (structureStudio$tabs == null || !structureStudio$tabs.lootOpen()) {
      renderLabels(graphics, mouseX, mouseY);
      return;
    }
  *///?}
    graphics.text(font, title, titleLabelX, titleLabelY, 0xFF404040, false);
    structureStudio$tabs.renderLabels(graphics);
  }

  //? if >=26.4 {
  @Inject(method = "extractRenderState", at = @At("TAIL"))
  private void structureStudio$renderOverlay(GuiGraphicsExtractor graphics, CallbackInfo info) {
    if (structureStudio$tabs != null) structureStudio$tabs.renderOverlay(graphics, graphics.mouseX(), graphics.mouseY());
  }
  //?} else if >=26.1 {
  /*@Inject(method = "extractRenderState", at = @At("TAIL"))
  private void structureStudio$renderOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
    if (structureStudio$tabs != null) structureStudio$tabs.renderOverlay(graphics, mouseX, mouseY);
  }
  *///?} else {
  /*@Inject(method = "render", at = @At("TAIL"))
  private void structureStudio$renderOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
    if (structureStudio$tabs != null) structureStudio$tabs.renderOverlay(graphics, mouseX, mouseY);
  }
  *///?}

  //? if >=26.1 && <26.4 {
  /*@Redirect(method = "extractSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;getItem()Lnet/minecraft/world/item/ItemStack;"))
  *///?} else if <26.1 {
  /*@Redirect(method = "renderSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;getItem()Lnet/minecraft/world/item/ItemStack;"))
  *///?}
  //? if <26.4 {
  /*private ItemStack structureStudio$slotItem(Slot slot) {
    return structureStudio$tabs == null ? slot.getItem() : structureStudio$tabs.displayed(slot);
  }
  *///?}

  //? if >=26.1 && <26.4 {
  /*@Redirect(method = "extractTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;getItem()Lnet/minecraft/world/item/ItemStack;"))
  *///?} else if <26.1 {
  /*@Redirect(method = "renderTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;getItem()Lnet/minecraft/world/item/ItemStack;"))
  *///?}
  //? if <26.4 {
  /*private ItemStack structureStudio$tooltipItem(Slot slot) {
    return structureStudio$tabs == null ? slot.getItem() : structureStudio$tabs.displayed(slot);
  }
  *///?}

  //? if >=26.1 && <26.4 {
  /*@Redirect(method = "extractTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;hasItem()Z"))
  *///?} else if <26.1 {
  /*@Redirect(method = "renderTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;hasItem()Z"))
  *///?}
  //? if <26.4 {
  /*private boolean structureStudio$tooltipHasItem(Slot slot) {
    return structureStudio$tabs == null ? slot.hasItem() : !structureStudio$tabs.displayed(slot).isEmpty();
  }
  *///?}

  //? if >=26.4 {
  @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
  private void structureStudio$readOnly(SlotWidget slot, int slotId, int mouseButton, ContainerInput type, CallbackInfo info) {
  //?} else if >=26.3 {
  /*@Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"), cancellable = true)
  private void structureStudio$readOnly(Slot slot, int slotId, int mouseButton, ContainerInput type, CallbackInfo info) {
  *///?} else {
  /*@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
  private void structureStudio$readOnly(Slot slot, int slotId, int mouseButton, ContainerInput type, CallbackInfo info) {
  *///?}
    if (structureStudio$tabs != null && structureStudio$tabs.lootOpen()) info.cancel();
  }

  @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
  //? if >=1.21.9 {
  private void structureStudio$mouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> info) {
    if (structureStudio$tabs != null && structureStudio$tabs.mouseClicked(event.x(), event.y())) info.setReturnValue(true);
  //?} else {
  /*private void structureStudio$mouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> info) {
    if (structureStudio$tabs != null && structureStudio$tabs.mouseClicked(mouseX, mouseY)) info.setReturnValue(true);
  *///?}
  }

  @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
  //? if >=1.21.9 {
  private void structureStudio$keyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> info) {
    if (structureStudio$tabs != null && structureStudio$tabs.keyPressed(event.key(), event.keycode(), event.modifiers())) info.setReturnValue(true);
  //?} else {
  /*private void structureStudio$keyPressed(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> info) {
    if (structureStudio$tabs != null && structureStudio$tabs.keyPressed(keyCode, scanCode, modifiers)) info.setReturnValue(true);
  *///?}
  }
}
