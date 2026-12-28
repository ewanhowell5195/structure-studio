package com.ewanhowell.structurestudio.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=1.21.9 {
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public class FlatCheckbox extends AbstractWidget {
  private final Consumer<Boolean> onChange;
  private boolean selected;

  public FlatCheckbox(int x, int y, int width, Component label, Consumer<Boolean> onChange) {
    super(x, y, width, 12, label);
    this.onChange = onChange;
  }

  public void setSelected(boolean selected) {
    this.selected = selected;
  }

  @Override
  //? if >=1.21.9 {
  public void onClick(MouseButtonEvent event, boolean doubleClick) {
  //?} else {
  /*public void onClick(double mouseX, double mouseY) {
  *///?}
    selected = !selected;
    onChange.accept(selected);
  }

  @Override
  //? if >=26.4 {
  protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
  //?} else if >=26.1 {
  /*protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
  *///?} else {
  /*protected void renderWidget(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
  *///?}
    int x = getX();
    int y = getY() + 1;
    graphics.fill(x, y, x + 10, y + 10, 0xFF373737);
    graphics.fill(x + 1, y + 1, x + 10, y + 10, 0xFFFFFFFF);
    graphics.fill(x + 1, y + 1, x + 9, y + 9, isHovered() || isFocused() ? 0xFFA8A8A8 : 0xFF8B8B8B);
    if (selected) graphics.fill(x + 3, y + 3, x + 7, y + 7, 0xFF2A2A2A);
    Font font = Minecraft.getInstance().font;
    graphics.text(font, Widgets.fitted(font, getMessage().getString(), width - 14), x + 14, y + 1, 0xFF404040, false);
  }

  @Override
  protected void updateWidgetNarration(NarrationElementOutput output) {
    defaultButtonNarrationText(output);
  }
}
