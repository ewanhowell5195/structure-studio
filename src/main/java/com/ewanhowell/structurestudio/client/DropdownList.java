package com.ewanhowell.structurestudio.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

final class DropdownList {
  record Row(String label, String count, Supplier<ItemStack> icon, Runnable pick) {}

  private static final int ICON_ROW_HEIGHT = 17;
  private static final int ROW_HEIGHT = 14;
  private static final int ICON_WIDTH = 19;
  private static final int PADDING = 5;

  private final Font font;
  private final AbstractWidget anchor;
  private final List<Row> rows;
  private final String typed;
  private final Scrollbar scrollbar = new Scrollbar();
  private final int rowHeight;
  private final int x;
  private final int y;
  private final int width;
  private final int height;
  private int selected;
  private double lastMouseX = Double.NaN;
  private double lastMouseY = Double.NaN;

  DropdownList(Font font, AbstractWidget anchor, List<Row> rows, String typed, int selected, int rowsWanted, int top, int bottom, int right) {
    this.font = font;
    this.anchor = anchor;
    this.rows = rows;
    this.typed = typed;
    this.selected = selected;
    boolean icons = rows.stream().anyMatch(row -> row.icon() != null);
    rowHeight = icons ? ICON_ROW_HEIGHT : ROW_HEIGHT;
    int below = (bottom - anchor.getY() - anchor.getHeight() - 2) / rowHeight;
    int above = (anchor.getY() - 2 - top) / rowHeight;
    boolean down = below >= Math.min(rows.size(), rowsWanted) || below >= above;
    int shown = Math.min(rows.size(), down ? below : above);
    height = shown * rowHeight;
    y = down ? anchor.getY() + anchor.getHeight() + 1 : anchor.getY() - 1 - height;
    boolean scrolls = shown < rows.size();
    int widest = rows.stream().mapToInt(row -> font.width(row.label()) + (row.icon() == null ? 0 : ICON_WIDTH) + (row.count().isEmpty() ? 0 : font.width(row.count()) + 8)).max().orElse(0) + PADDING * 2 + (scrolls ? Scrollbar.WIDTH + 1 : 0);
    x = anchor.getX() + 1;
    width = Widgets.clamp(widest, anchor.getWidth() - 2, right - x);
    scrollbar.layout(x + width - Scrollbar.WIDTH, y, y + height, rows.size() * rowHeight);
    reveal();
  }

  AbstractWidget anchor() {
    return anchor;
  }

  boolean contains(double mouseX, double mouseY) {
    return mouseX >= x - 1 && mouseX <= x + width && mouseY >= y - 1 && mouseY <= y + height;
  }

  Runnable click(double mouseX, double mouseY, int button) {
    if (scrollbar.press(mouseX, mouseY, button)) return null;
    int row = rowAt(mouseX, mouseY);
    return row < 0 ? null : rows.get(row).pick();
  }

  boolean drag(double mouseY) {
    return scrollbar.drag(mouseY);
  }

  void release() {
    scrollbar.release();
  }

  void scroll(double amount) {
    scrollbar.scrollBy(-(int) (amount * rowHeight * 2));
  }

  void move(int by) {
    selected = Widgets.clamp(selected + by, 0, rows.size() - 1);
    reveal();
  }

  Runnable selected() {
    return selected < 0 ? null : rows.get(selected).pick();
  }

  void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    int hovered = rowAt(mouseX, mouseY);
    if (hovered >= 0 && (mouseX != lastMouseX || mouseY != lastMouseY)) selected = hovered;
    lastMouseX = mouseX;
    lastMouseY = mouseY;
    //? if >=1.21.6 {
    graphics.nextStratum();
    //?} else {
    /*graphics.pose().pushPose();
    graphics.pose().translate(0, 0, 400);
    *///?}
    graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFFA0A0A0);
    graphics.fill(x, y, x + width, y + height, 0xFF000000);
    graphics.enableScissor(x, y, x + width, y + height);
    int right = x + width - (scrollbar.shown() ? Scrollbar.WIDTH + 1 : 0);
    for (int i = scrollbar.scroll() / rowHeight; i < rows.size(); i++) {
      int rowY = y + i * rowHeight - scrollbar.scroll();
      if (rowY >= y + height) break;
      Row row = rows.get(i);
      if (i == selected) graphics.fill(x, rowY, right, rowY + rowHeight, 0xFF404040);
      int labelX = x + PADDING;
      if (row.icon() != null) {
        //? if >=26.1 {
        graphics.item(row.icon().get(), x + 2, rowY);
        //?} else {
        /*graphics.renderItem(row.icon().get(), x + 2, rowY);
        *///?}
        labelX = x + 2 + ICON_WIDTH;
      }
      int textY = rowY + (rowHeight - 8) / 2;
      int countWidth = font.width(row.count());
      label(graphics, Widgets.fittedEnd(font, row.label(), right - labelX - (countWidth == 0 ? PADDING : countWidth + 8)), labelX, textY);
      graphics.text(font, row.count(), right - 4 - countWidth, textY, 0xFFA0A0A0);
    }
    graphics.disableScissor();
    scrollbar.render(graphics);
    //? if <1.21.6 {
    /*graphics.pose().popPose();
    *///?}
  }

  private void label(GuiGraphicsExtractor graphics, String label, int labelX, int textY) {
    int at = typed.isEmpty() ? -1 : label.indexOf(typed);
    if (at < 0) {
      graphics.text(font, label, labelX, textY, 0xFFFFFFFF);
      return;
    }
    String before = label.substring(0, at);
    graphics.text(font, before, labelX, textY, 0xFFFFFFFF);
    graphics.text(font, typed, labelX + font.width(before), textY, 0xFFFFFF55);
    graphics.text(font, label.substring(at + typed.length()), labelX + font.width(before + typed), textY, 0xFFFFFFFF);
  }

  private int rowAt(double mouseX, double mouseY) {
    if (mouseX < x || mouseX >= x + width || mouseY < y || mouseY >= y + height) return -1;
    return (int) (mouseY - y + scrollbar.scroll()) / rowHeight;
  }

  private void reveal() {
    if (selected < 0) return;
    int top = selected * rowHeight - scrollbar.scroll();
    if (top < 0) scrollbar.scrollBy(top);
    else if (top + rowHeight > height) scrollbar.scrollBy(top + rowHeight - height);
  }
}
