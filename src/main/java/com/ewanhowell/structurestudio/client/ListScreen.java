package com.ewanhowell.structurestudio.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9 {
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

public class ListScreen extends Screen {
  public record Row(Component label, Component detail, Component button, Runnable action) {}

  public record Action(Component label, Runnable action) {}

  private static final int ROW_HEIGHT = 22;
  private static final int MAX_WIDTH = 400;

  private final List<Component> before;
  private final List<Row> rows;
  private final List<Component> after;
  private final List<Action> actions;
  private final boolean framed;
  private final List<Button> rowButtons = new ArrayList<>();
  private final Scrollbar scrollbar = new Scrollbar();
  private List<FormattedCharSequence> beforeLines = List.of();
  private List<FormattedCharSequence> afterLines = List.of();
  private int listWidth;
  private int listTop;
  private int listBottom;

  public ListScreen(Component title, List<Component> before, List<Row> rows, List<Component> after, List<Action> actions) {
    this(title, before, rows, after, actions, false);
  }

  public ListScreen(Component title, List<Component> before, List<Row> rows, List<Component> after, List<Action> actions, boolean framed) {
    super(title);
    this.before = before;
    this.rows = rows;
    this.after = after;
    this.actions = actions;
    this.framed = framed;
  }

  @Override
  protected void init() {
    listWidth = Math.min(width - 40, MAX_WIDTH);
    beforeLines = wrap(before);
    afterLines = wrap(after);
    int actionsY = height - (framed ? 26 : 28);
    listTop = beforeTop() + beforeLines.size() * 10 + (beforeLines.isEmpty() ? 0 : 6);
    listBottom = Math.min(listTop + rows.size() * ROW_HEIGHT, actionsY - 8 - afterLines.size() * 10 - (afterLines.isEmpty() ? 0 : 6));
    rowButtons.clear();
    for (Row row : rows) rowButtons.add(row.action() == null ? null : addRenderableWidget(Button.builder(row.button(), button -> row.action().run()).bounds(width / 2 + listWidth / 2 - 70, 0, 70, 20).build()));
    int total = actions.size() * 110 + (actions.size() - 1) * 6;
    int x = width / 2 - total / 2;
    for (Action action : actions) {
      addRenderableWidget(Button.builder(action.label(), button -> action.action().run()).bounds(x, actionsY, 110, 20).build());
      x += 116;
    }
    scrollbar.layout(width / 2 + listWidth / 2 + 4, listTop, listBottom, rows.size() * ROW_HEIGHT);
    layoutRows();
  }

  private int beforeTop() {
    return framed ? 42 : 32;
  }

  private List<FormattedCharSequence> wrap(List<Component> lines) {
    List<FormattedCharSequence> out = new ArrayList<>();
    for (Component line : lines) out.addAll(font.split(line, listWidth));
    return out;
  }

  private void layoutRows() {
    for (int i = 0; i < rowButtons.size(); i++) {
      Button button = rowButtons.get(i);
      if (button == null) continue;
      int y = listTop + i * ROW_HEIGHT - scrollbar.scroll();
      button.setY(y + 1);
      Widgets.setVisible(button, y >= listTop && y + ROW_HEIGHT <= listBottom);
    }
  }

  @Override
  //? if >=26.4 {
  public void extractBackground(GuiGraphicsExtractor graphics) {
    super.extractBackground(graphics);
  //?} else if >=26.1 {
  /*public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    super.extractBackground(graphics, mouseX, mouseY, partialTick);
  *///?} else {
  /*public void renderBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    super.renderBackground(graphics, mouseX, mouseY, partialTick);
  *///?}
    if (framed) Widgets.frame(graphics, width, height);
  }

  //? if >=1.21.9 {
  @Override
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    return press(event.x(), event.y(), event.button()) || super.mouseClicked(event, doubleClick);
  }

  @Override
  public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
    if (scrollbar.drag(event.y())) {
      layoutRows();
      return true;
    }
    return super.mouseDragged(event, dragX, dragY);
  }

  @Override
  public boolean mouseReleased(MouseButtonEvent event) {
    scrollbar.release();
    return super.mouseReleased(event);
  }
  //?} else {
  /*@Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    return press(mouseX, mouseY, button) || super.mouseClicked(mouseX, mouseY, button);
  }

  @Override
  public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
    if (scrollbar.drag(mouseY)) {
      layoutRows();
      return true;
    }
    return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
  }

  @Override
  public boolean mouseReleased(double mouseX, double mouseY, int button) {
    scrollbar.release();
    return super.mouseReleased(mouseX, mouseY, button);
  }
  *///?}

  private boolean press(double mouseX, double mouseY, int button) {
    if (!scrollbar.press(mouseX, mouseY, button)) return false;
    layoutRows();
    return true;
  }

  @Override
  public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
    scrollbar.scrollBy(-(int) (scrollY * ROW_HEIGHT));
    layoutRows();
    return true;
  }

  @Override
  //? if >=26.4 {
  public void extractRenderState(GuiGraphicsExtractor graphics) {
    super.extractRenderState(graphics);
  //?} else if >=26.1 {
  /*public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    super.extractRenderState(graphics, mouseX, mouseY, partialTick);
  *///?} else {
  /*public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    super.render(graphics, mouseX, mouseY, partialTick);
  *///?}
    graphics.centeredText(font, title, width / 2, 14, 0xFFFFFFFF);
    int left = width / 2 - listWidth / 2;
    int y = beforeTop();
    for (FormattedCharSequence line : beforeLines) {
      graphics.text(font, line, left, y, 0xFFFFFFFF);
      y += 10;
    }
    for (int i = 0; i < rows.size(); i++) {
      int rowY = listTop + i * ROW_HEIGHT - scrollbar.scroll();
      if (rowY < listTop || rowY + ROW_HEIGHT > listBottom) continue;
      Row row = rows.get(i);
      Component label = row.label();
      String detail = row.detail().getString();
      int room = listWidth - (row.action() == null ? font.width(row.button()) + 10 : 80);
      TextColor color = label.getStyle().getColor();
      graphics.text(font, Widgets.fitted(font, label.getString(), room), left, rowY + (detail.isEmpty() ? 7 : 2), color == null ? 0xFFFFFFFF : 0xFF000000 | color.getValue());
      graphics.text(font, Widgets.fitted(font, detail, room), left, rowY + 12, 0xFFAAAAAA);
      if (row.action() == null) graphics.text(font, row.button(), left + listWidth - font.width(row.button()), rowY + 7, 0xFFFFFFFF);
    }
    scrollbar.render(graphics);
    y = listBottom + (afterLines.isEmpty() ? 0 : 6);
    for (FormattedCharSequence line : afterLines) {
      graphics.text(font, line, left, y, 0xFFFFFFFF);
      y += 10;
    }
  }
}
