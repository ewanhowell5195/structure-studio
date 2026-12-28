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

import java.util.List;
import java.util.function.IntConsumer;

final class PageTabs extends AbstractWidget {
  static final int HEIGHT = 16;

  private final List<Component> labels;
  private final IntConsumer onSelect;
  private final int[] edges;
  private int selected;

  PageTabs(int x, int y, int width, List<Component> labels, IntConsumer onSelect) {
    super(x, y, width, HEIGHT, Component.empty());
    this.labels = labels;
    this.onSelect = onSelect;
    Font font = Minecraft.getInstance().font;
    int textWidth = 0;
    for (Component label : labels) textWidth += font.width(label);
    int spare = width - textWidth;
    edges = new int[labels.size() + 1];
    edges[0] = x;
    for (int i = 0; i < labels.size(); i++) edges[i + 1] = i == labels.size() - 1 ? x + width : edges[i] + font.width(labels.get(i)) + spare / labels.size();
  }

  void select(int index) {
    selected = index;
    setMessage(labels.get(index));
  }

  private int tabAt(double mouseX, double mouseY) {
    if (mouseY < getY() || mouseY >= getY() + height) return -1;
    for (int i = 0; i < labels.size(); i++) if (mouseX >= edges[i] && mouseX < edges[i + 1]) return i;
    return -1;
  }

  @Override
  //? if >=1.21.9 {
  public void onClick(MouseButtonEvent event, boolean doubleClick) {
    int index = tabAt(event.x(), event.y());
  //?} else {
  /*public void onClick(double mouseX, double mouseY) {
    int index = tabAt(mouseX, mouseY);
  *///?}
    if (index < 0 || index == selected) return;
    select(index);
    onSelect.accept(index);
  }

  @Override
  //? if >=26.4 {
  protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
    int hovered = isHovered() ? tabAt(graphics.mouseX(), graphics.mouseY()) : -1;
  //?} else if >=26.1 {
  /*protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    int hovered = isHovered() ? tabAt(mouseX, mouseY) : -1;
  *///?} else {
  /*protected void renderWidget(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    int hovered = isHovered() ? tabAt(mouseX, mouseY) : -1;
  *///?}
    Font font = Minecraft.getInstance().font;
    int top = getY();
    int bottom = top + height;
    for (int i = 0; i < labels.size(); i++) {
      int left = edges[i];
      int right = edges[i + 1];
      String label = Widgets.fitted(font, labels.get(i).getString(), right - left - 6);
      int x = left + (right - left - font.width(label)) / 2;
      if (i == selected) {
        graphics.fill(left + 1, top, right - 1, top + 1, 0xFF000000);
        graphics.fill(left, top + 1, left + 1, bottom + 1, 0xFF000000);
        graphics.fill(right - 1, top + 1, right, bottom + 1, 0xFF000000);
        graphics.fill(right - 1, bottom + 1, right, bottom + 3, 0xFFFFFFFF);
        graphics.fill(left + 1, top + 1, right - 1, bottom + 3, 0xFFC6C6C6);
        graphics.fill(left + 1, top + 1, right - 1, top + 3, 0xFFFFFFFF);
        graphics.fill(left + 1, top + 3, left + 3, bottom + 3, 0xFFFFFFFF);
        graphics.fill(right - 3, top + 3, right - 1, bottom + 1, 0xFF555555);
        graphics.text(font, label, x, top + 6, 0xFF404040, false);
      } else {
        int tabTop = top + 3;
        graphics.fill(left + 1, tabTop, right - 1, tabTop + 1, 0xFF000000);
        graphics.fill(left, tabTop + 1, left + 1, bottom, 0xFF000000);
        graphics.fill(right - 1, tabTop + 1, right, bottom, 0xFF000000);
        graphics.fill(left + 1, tabTop + 1, right - 1, bottom, i == hovered ? 0xFFA0A0A0 : 0xFF8B8B8B);
        graphics.fill(left + 1, tabTop + 1, right - 1, tabTop + 2, 0xFFFFFFFF);
        graphics.fill(left + 1, tabTop + 2, left + 2, bottom, 0xFFFFFFFF);
        graphics.fill(right - 2, tabTop + 2, right - 1, bottom, 0xFF555555);
        graphics.text(font, label, x, top + 7, 0xFFFFFFFF, true);
      }
    }
  }

  @Override
  protected void updateWidgetNarration(NarrationElementOutput output) {
    defaultButtonNarrationText(output);
  }
}
