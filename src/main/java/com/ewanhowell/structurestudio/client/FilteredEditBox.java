package com.ewanhowell.structurestudio.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.Predicate;

public class FilteredEditBox extends EditBox {
  private Predicate<String> filter = text -> true;
  private Consumer<String> responder;
  private boolean restoring;

  public FilteredEditBox(Font font, int x, int y, int width, int height, Component message) {
    super(font, x, y, width, height, message);
    super.setResponder(this::respond);
  }

  public void setFilter(Predicate<String> filter) {
    this.filter = filter;
  }

  @Override
  public void setResponder(Consumer<String> responder) {
    this.responder = responder;
  }

  @Override
  public void setValue(String text) {
    if (filter.test(text)) super.setValue(text);
  }

  @Override
  public void insertText(String text) {
    String before = getValue();
    int cursor = getCursorPosition();
    super.insertText(text);
    if (!filter.test(getValue())) restore(before, cursor);
  }

  @Override
  public void deleteCharsToPos(int pos) {
    String before = getValue();
    int cursor = getCursorPosition();
    super.deleteCharsToPos(pos);
    if (!filter.test(getValue())) restore(before, cursor);
  }

  private void respond(String text) {
    if (!restoring && responder != null && filter.test(text)) responder.accept(text);
  }

  private void restore(String text, int cursor) {
    restoring = true;
    super.setValue(text);
    restoring = false;
    setCursorPosition(cursor);
    setHighlightPos(cursor);
  }
}
