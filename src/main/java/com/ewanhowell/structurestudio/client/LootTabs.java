package com.ewanhowell.structurestudio.client;

import com.ewanhowell.structurestudio.loot.ClientLootState;
import com.ewanhowell.structurestudio.mixin.AbstractContainerScreenAccessor;
import com.ewanhowell.structurestudio.loot.LootPayloads;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class LootTabs {
  public interface Host {
    void structureStudio$beginBackground(GuiGraphicsExtractor graphics);

    void structureStudio$endBackground(GuiGraphicsExtractor graphics);

    LootTabs structureStudio$lootTabs();
  }

  private enum Mode { CONTAINER, LOOT }

  private static final int MAX_MATCHES = 6;
  private static final int MATCH_HEIGHT = 12;
  public static final int PANEL_HEIGHT = 68;

  private static int realHeight = -1;

  private final AbstractContainerMenu menu;
  private final Font font = Minecraft.getInstance().font;
  private Mode mode = Mode.CONTAINER;
  private LootPayloads.Info lastInfo;
  private String savedTable = "";
  private long savedSeed;
  private boolean savedActive;
  private String tableText = "";
  private String seedText = "";
  private long previewSeed = randomSeed();
  private List<String> matches = List.of();
  private PageTabs tabs;
  private Button rerollButton;
  private EditBox tableBox;
  private FilteredEditBox seedBox;
  private IntConsumer shift = offset -> {};

  private LootTabs(AbstractContainerMenu menu) {
    this.menu = menu;
  }

  public static LootTabs create(AbstractContainerMenu menu) {
    return ClientLootState.info(menu.containerId) == null ? null : new LootTabs(menu);
  }

  public static void beginRender(Screen screen) {
    if (!(screen instanceof AbstractContainerScreen<?> container) || ClientLootState.info(container.getMenu().containerId) == null) return;
    realHeight = screen.height;
    screen.height = 2 * ((AbstractContainerScreenAccessor) container).structureStudio$topPos() + ((AbstractContainerScreenAccessor) container).structureStudio$imageHeight();
  }

  public static void endRender(Screen screen) {
    if (realHeight < 0) return;
    screen.height = realHeight;
    realHeight = -1;
  }

  public void build(int left, int top, int width, Consumer<AbstractWidget> add, IntConsumer shift) {
    this.shift = shift;
    tabs = new PageTabs(left + 4, top - PageTabs.HEIGHT / 2, width - 8, List.of(Component.translatable("structure_studio.loot.container"), Component.translatable("structure_studio.loot.loot_table")), index -> setMode(Mode.values()[index]));
    add.accept(tabs);
    tableBox = new EditBox(font, left + 8, top + PageTabs.HEIGHT / 2 + 17, width - 16, 16, Component.translatable("structure_studio.loot.table"));
    tableBox.setMaxLength(256);
    tableBox.setValue(tableText);
    tableBox.setResponder(text -> {
      tableText = text;
      updateMatches();
      changed();
    });
    seedBox = new FilteredEditBox(font, left + 8, top + PageTabs.HEIGHT / 2 + 48, 100, 16, Component.translatable("structure_studio.loot.seed"));
    seedBox.setMaxLength(20);
    seedBox.setFilter(text -> text.isEmpty() || text.equals("-") || parseSeed(text) != null);
    seedBox.setHint(Component.translatable("structure_studio.loot.random").withStyle(ChatFormatting.DARK_GRAY));
    seedBox.setValue(seedText);
    seedBox.setResponder(text -> {
      seedText = text;
      changed();
    });
    rerollButton = Button.builder(Component.translatable("structure_studio.loot.reroll"), button -> {
      previewSeed = randomSeed();
      requestPreview();
    }).bounds(left + 112, top + PageTabs.HEIGHT / 2 + 46, width - 120, 20).build();
    for (AbstractWidget widget : List.of(tableBox, seedBox, rerollButton)) add.accept(widget);
    updateVisibility();
  }

  public void tick() {
    LootPayloads.Info info = ClientLootState.info(menu.containerId);
    if (info == null || info.equals(lastInfo)) return;
    boolean first = lastInfo == null;
    if (!first && lastInfo.active() && !info.active()) mode = Mode.CONTAINER;
    lastInfo = info;
    savedTable = info.table();
    savedSeed = info.seed();
    savedActive = info.active();
    if (first) {
      mode = info.active() ? Mode.LOOT : Mode.CONTAINER;
      tableText = savedTable;
      seedText = savedSeed == 0 ? "" : Long.toString(savedSeed);
      if (tableBox != null) {
        tableBox.setValue(tableText);
        seedBox.setValue(seedText);
      }
      if (mode == Mode.LOOT) requestPreview();
    }
    if (tabs != null) updateVisibility();
  }

  public boolean lootOpen() {
    return mode == Mode.LOOT;
  }

  public ItemStack displayed(Slot slot) {
    if (mode != Mode.LOOT || slot.container instanceof Inventory) return slot.getItem();
    List<ItemStack> preview = ClientLootState.preview(menu.containerId);
    int index = slot.getContainerSlot();
    return index >= 0 && index < preview.size() ? preview.get(index) : ItemStack.EMPTY;
  }

  public boolean hidesSlot(Slot slot) {
    return mode == Mode.LOOT && slot.container instanceof Inventory;
  }

  public int chestBottom() {
    int bottom = 0;
    for (Slot slot : menu.slots) if (!(slot.container instanceof Inventory)) bottom = Math.max(bottom, slot.y + 17);
    return bottom;
  }

  public void renderWindow(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
    graphics.fill(x0 + 1, y0, x1 - 1, y1, 0xFF000000);
    graphics.fill(x0, y0 + 1, x1, y1 - 1, 0xFF000000);
    graphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFFC6C6C6);
    graphics.fill(x0 + 1, y0 + 1, x1 - 2, y0 + 3, 0xFFFFFFFF);
    graphics.fill(x0 + 1, y0 + 1, x0 + 3, y1 - 2, 0xFFFFFFFF);
    graphics.fill(x0 + 2, y1 - 3, x1 - 1, y1 - 1, 0xFF555555);
    graphics.fill(x1 - 3, y0 + 2, x1 - 1, y1 - 1, 0xFF555555);
    String table = tableText.trim();
    tableBox.setTextColor(table.isEmpty() || ClientLootState.tables().contains(table) ? 0xFFE0E0E0 : 0xFFFF5555);
  }

  public void renderLabels(GuiGraphicsExtractor graphics) {
    graphics.text(font, Component.translatable("structure_studio.loot.table"), 8, 6 - PANEL_HEIGHT, 0xFF404040, false);
    graphics.text(font, Component.translatable("structure_studio.loot.seed"), 8, 37 - PANEL_HEIGHT, 0xFF404040, false);
  }

  public void renderOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    if (!matchesShown()) return;
    //? if >=1.21.6 {
    graphics.nextStratum();
    //?} else {
    /*graphics.pose().pushPose();
    graphics.pose().translate(0, 0, 400);
    *///?}
    int x = tableBox.getX();
    int y = tableBox.getY() + tableBox.getHeight() + 1;
    int width = tableBox.getWidth();
    graphics.fill(x, y, x + width, y + matches.size() * MATCH_HEIGHT + 2, 0xF0000000);
    for (int i = 0; i < matches.size(); i++) {
      int rowY = y + 1 + i * MATCH_HEIGHT;
      boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= rowY && mouseY < rowY + MATCH_HEIGHT;
      if (hovered) graphics.fill(x, rowY, x + width, rowY + MATCH_HEIGHT, 0xFF303030);
      graphics.text(font, font.plainSubstrByWidth(matches.get(i), width - 6), x + 3, rowY + 2, hovered ? 0xFFFFFF55 : 0xFFE0E0E0);
    }
    //? if <1.21.6 {
    /*graphics.pose().popPose();
    *///?}
  }

  public boolean mouseClicked(double mouseX, double mouseY) {
    if (!matchesShown()) return false;
    int x = tableBox.getX();
    int y = tableBox.getY() + tableBox.getHeight() + 2;
    if (mouseX < x || mouseX >= x + tableBox.getWidth() || mouseY < y || mouseY >= y + matches.size() * MATCH_HEIGHT) return false;
    pick(matches.get((int) (mouseY - y) / MATCH_HEIGHT));
    return true;
  }

  public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
    if (mode != Mode.LOOT || keyCode == InputConstants.KEY_ESCAPE) return false;
    EditBox focused = tableBox.isFocused() ? tableBox : seedBox.isFocused() ? seedBox : null;
    if (focused == null) return false;
    boolean accept = keyCode == InputConstants.KEY_TAB || keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER;
    if (accept && focused == tableBox && matchesShown()) pick(matches.getFirst());
    //? if >=26.4 {
    else focused.keyPressed(new KeyEvent(keyCode, scanCode, modifiers, false));
    //?} else if >=1.21.9 {
    /*else focused.keyPressed(new KeyEvent(keyCode, scanCode, modifiers));
    *///?} else {
    /*else focused.keyPressed(keyCode, scanCode, modifiers);
    *///?}
    return true;
  }

  public void forget() {
    ClientLootState.forget(menu.containerId);
  }

  private void setMode(Mode next) {
    mode = next;
    if (next == Mode.CONTAINER && savedActive) {
      ClientPlatform.sendToServer(new LootPayloads.Set(menu.containerId, "", 0));
      savedActive = false;
    }
    if (next == Mode.LOOT) {
      apply();
      requestPreview();
    }
    updateVisibility();
  }

  private void changed() {
    if (mode != Mode.LOOT) return;
    apply();
    requestPreview();
    updateVisibility();
  }

  private void apply() {
    String table = tableText.trim();
    Long seed = seed();
    if (seed == null || !ClientLootState.tables().contains(table)) return;
    if (savedActive && table.equals(savedTable) && seed == savedSeed) return;
    ClientPlatform.sendToServer(new LootPayloads.Set(menu.containerId, table, seed));
    savedActive = true;
    savedTable = table;
    savedSeed = seed;
  }

  private void updateVisibility() {
    boolean loot = mode == Mode.LOOT;
    tabs.select(mode.ordinal());
    for (AbstractWidget widget : List.of(tableBox, seedBox, rerollButton)) Widgets.setVisible(widget, loot);
    shift.accept((loot ? PANEL_HEIGHT : 0) + PageTabs.HEIGHT / 2);
    if (!loot) {
      tableBox.setFocused(false);
      seedBox.setFocused(false);
    }
    rerollButton.active = loot && seedText.isEmpty() && ClientLootState.tables().contains(tableText.trim());
    updateMatches();
  }

  private void updateMatches() {
    String typed = tableText.trim();
    if (tableBox == null || !tableBox.isFocused() || mode != Mode.LOOT || typed.isEmpty()) {
      matches = List.of();
      return;
    }
    List<String> starts = new ArrayList<>();
    List<String> contains = new ArrayList<>();
    for (String id : ClientLootState.tables()) {
      if (id.equals(typed)) continue;
      String path = id.substring(id.indexOf(':') + 1);
      if (id.startsWith(typed) || path.startsWith(typed)) starts.add(id);
      else if (id.contains(typed)) contains.add(id);
    }
    starts.addAll(contains);
    matches = starts.subList(0, Math.min(MAX_MATCHES, starts.size()));
  }

  private boolean matchesShown() {
    updateMatches();
    return !matches.isEmpty();
  }

  private void pick(String id) {
    tableBox.setValue(id);
    tableBox.moveCursorToEnd(false);
    matches = List.of();
  }

  private void requestPreview() {
    String table = tableText.trim();
    if (!ClientLootState.tables().contains(table)) {
      ClientLootState.clearPreview(menu.containerId);
      return;
    }
    Long typed = seed();
    long seed = typed != null && typed != 0 ? typed : previewSeed;
    ClientPlatform.sendToServer(new LootPayloads.Roll(menu.containerId, table, seed));
  }

  private Long seed() {
    return seedText.isEmpty() || seedText.equals("-") ? Long.valueOf(0) : parseSeed(seedText);
  }

  private static long randomSeed() {
    long seed = 0;
    while (seed == 0) seed = ThreadLocalRandom.current().nextLong();
    return seed;
  }

  private static Long parseSeed(String text) {
    try {
      return Long.parseLong(text);
    } catch (NumberFormatException exception) {
      return null;
    }
  }
}
