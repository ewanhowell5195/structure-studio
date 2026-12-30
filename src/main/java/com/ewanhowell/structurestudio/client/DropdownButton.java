package com.ewanhowell.structurestudio.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=26.4 {
import net.minecraft.client.gui.GuiPipeline;
//?} else if >=1.21.6 {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
*///?} else if >=1.21.2 {
/*import net.minecraft.client.renderer.RenderType;
*///?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

final class DropdownButton extends Button {
  private static final Identifier SPRITE = Identifier.withDefaultNamespace("widget/button");
  private static final Identifier HIGHLIGHTED = Identifier.withDefaultNamespace("widget/button_highlighted");

  private final Font font;

  DropdownButton(Font font, int x, int width, int height, Component label, OnPress onPress) {
    super(x, 0, width, height, label, onPress, DEFAULT_NARRATION);
    this.font = font;
  }

  @Override
  //? if >=26.4 {
  protected void extractContents(GuiGraphicsExtractor graphics) {
  //?} else if >=26.1 {
  /*protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
  *///?} else if >=1.21.11 {
  /*protected void renderContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
  *///?} else {
  /*protected void renderWidget(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
  *///?}
    //? if >=26.4 {
    boolean highlighted = isHighlighted();
    //?} else {
    /*boolean highlighted = isHoveredOrFocused();
    *///?}
    graphics.blitSprite(GuiPipeline.TEXTURED, highlighted ? HIGHLIGHTED : SPRITE, getX(), getY(), width, height);
    graphics.text(font, getMessage(), getX() + 5, getY() + (height - 8) / 2, 0xFFFFFFFF);
    int arrow = getX() + width - 11;
    for (int i = 0; i < 3; i++) graphics.fill(arrow + i, getY() + height / 2 - 1 + i, arrow + 5 - i, getY() + height / 2 + i, 0xFFFFFFFF);
  }
}
