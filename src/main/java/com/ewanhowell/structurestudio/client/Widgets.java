package com.ewanhowell.structurestudio.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;

final class Widgets {
  private Widgets() {}

  static boolean visible(AbstractWidget widget) {
    //? if >=26.4 {
    return widget.isVisible();
    //?} else {
    /*return widget.visible;
    *///?}
  }

  static void setVisible(AbstractWidget widget, boolean visible) {
    //? if >=26.4 {
    widget.setVisible(visible);
    //?} else {
    /*widget.visible = visible;
    *///?}
  }

  static String fitted(Font font, String text, int width) {
    if (font.width(text) <= width) return text;
    return font.plainSubstrByWidth(text, width - font.width("...")) + "...";
  }

  static String fittedEnd(Font font, String text, int width) {
    if (font.width(text) <= width) return text;
    return "..." + font.plainSubstrByWidth(text, width - font.width("..."), true);
  }

  static void window(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
    graphics.fill(left, top, right, bottom, 0xFF000000);
    graphics.fill(left + 1, top + 1, right - 1, bottom - 1, 0xFFFFFFFF);
    graphics.fill(left + 3, top + 3, right - 1, bottom - 1, 0xFF555555);
    graphics.fill(left + 3, top + 3, right - 3, bottom - 3, 0xFFC6C6C6);
  }

  static void frame(GuiGraphicsExtractor graphics, int width, int height) {
    graphics.fill(0, 33, width, height - 33, 0x70000000);
    graphics.fill(0, 31, width, 32, 0x33FFFFFF);
    graphics.fill(0, 32, width, 33, 0xBF000000);
    graphics.fill(0, height - 33, width, height - 32, 0xBF000000);
    graphics.fill(0, height - 32, width, height - 31, 0x33FFFFFF);
  }

  static int clamp(int value, int min, int max) {
    return value < min ? min : Math.min(value, max);
  }
}
