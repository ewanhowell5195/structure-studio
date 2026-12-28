package com.ewanhowell.structurestudio.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=26.4 {
import net.minecraft.client.gui.GuiPipeline;
//?} else if >=1.21.6 {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
*///?} else if >=1.21.2 {
/*import net.minecraft.client.renderer.RenderType;
*///?}
import net.minecraft.resources.Identifier;

final class Scrollbar {
  static final int WIDTH = 6;
  private static final int MIN_THUMB_HEIGHT = 32;
  private static final Identifier TRACK = Identifier.withDefaultNamespace("widget/scroller_background");
  private static final Identifier THUMB = Identifier.withDefaultNamespace("widget/scroller");

  private int x;
  private int top;
  private int height;
  private int contentHeight;
  private int scroll;
  private boolean dragging;
  private double grabOffset;

  void layout(int x, int top, int bottom, int contentHeight) {
    this.x = x;
    this.top = top;
    this.height = bottom - top;
    this.contentHeight = contentHeight;
    scrollTo(scroll);
  }

  int scroll() {
    return scroll;
  }

  boolean shown() {
    return maxScroll() > 0;
  }

  void scrollBy(int amount) {
    scrollTo(scroll + amount);
  }

  boolean press(double mouseX, double mouseY, int button) {
    if (button != InputConstants.MOUSE_BUTTON_LEFT || !shown() || mouseX < x || mouseX >= x + WIDTH || mouseY < top || mouseY >= top + height) return false;
    int thumbY = thumbY();
    grabOffset = mouseY >= thumbY && mouseY < thumbY + thumbHeight() ? mouseY - thumbY : thumbHeight() / 2.0;
    dragging = true;
    return drag(mouseY);
  }

  boolean drag(double mouseY) {
    if (!dragging) return false;
    scrollTo((int) Math.round((mouseY - top - grabOffset) * maxScroll() / (height - thumbHeight())));
    return true;
  }

  void release() {
    dragging = false;
  }

  void render(GuiGraphicsExtractor graphics) {
    if (!shown()) return;
    renderTrack(graphics, x, top, WIDTH, height);
    graphics.blitSprite(GuiPipeline.TEXTURED, THUMB, x, thumbY(), WIDTH, thumbHeight());
  }

  static void renderTrack(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
    graphics.blitSprite(GuiPipeline.TEXTURED, TRACK, x, y, width, height);
  }

  private void scrollTo(int value) {
    scroll = Widgets.clamp(value, 0, maxScroll());
  }

  private int maxScroll() {
    return Math.max(0, contentHeight - height);
  }

  private int thumbHeight() {
    return Widgets.clamp(height * height / contentHeight, MIN_THUMB_HEIGHT, height - 8);
  }

  private int thumbY() {
    return top + (height - thumbHeight()) * scroll / maxScroll();
  }
}
