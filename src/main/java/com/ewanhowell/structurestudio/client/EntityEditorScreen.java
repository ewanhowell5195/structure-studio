package com.ewanhowell.structurestudio.client;

import com.ewanhowell.structurestudio.Nbt;
import com.ewanhowell.structurestudio.editor.EditorPayloads;
import com.ewanhowell.structurestudio.editor.EntityEditorMenu;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
//? if >=26.4 {
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
//?}
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.HolderLookup;
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
//? if >=1.21.5 {
import net.minecraft.nbt.NbtOps;
//?}
import net.minecraft.nbt.SnbtPrinterTagVisitor;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
//? if >=1.21.5 {
import net.minecraft.network.chat.ComponentSerialization;
//?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
//? if >=26.4 {
import java.util.Optional;
//?}
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class EntityEditorScreen extends AbstractContainerScreen<EntityEditorMenu> {
  private enum Page { GENERAL, EQUIPMENT, TYPE, NBT }

  private static final float DEFAULT_DROP_CHANCE = 0.085F;
  private static final Component YOUR_INVENTORY = Component.translatable("structure_studio.entity.your_inventory");
  private static final int PAD = 6;
  private static final int FIELD_WIDTH = 90;
  private static final int TAGS_WIDTH = 130;
  private static final int NBT_ERROR_X = 114;

  private record PropertyRow(int y, int height, Component heading, Component label, String key, AbstractWidget widget, int widgetOffset) {}

  private final List<Page> pages = new ArrayList<>();
  private final Map<Page, List<AbstractWidget>> widgets = new EnumMap<>(Page.class);
  private PageTabs tabs;
  private final List<Runnable> refreshers = new ArrayList<>();
  private final Map<String, Consumer<CompoundTag>> pending = new LinkedHashMap<>();
  private final List<EntityOptions.Flag> generalFlags;
  private final boolean hasAge;
  private final List<EntityOptions.Group> groups;
  private final List<PropertyRow> rows = new ArrayList<>();
  private final Scrollbar scrollbar = new Scrollbar();
  private int propertiesHeight;
  private int ageY;
  private int generalHeight;
  private GuiEventListener lastFocused;
  private Page page = Page.GENERAL;
  private int seenVersion;
  private int pendingTicks;
  private boolean refreshing;
  private MultiLineEditBox nbtBox;
  private boolean nbtEdited;
  private String nbtError;
  private EditBox nameBox;

  public EntityEditorScreen(EntityEditorMenu menu, Inventory inventory, Component title) {
    //? if >=26.1 {
    super(menu, inventory, title, EntityEditorMenu.WIDTH, menu.height);
    //?} else {
    /*super(menu, inventory, title);
    imageWidth = EntityEditorMenu.WIDTH;
    imageHeight = menu.height;
    *///?}
    seenVersion = menu.snapshotVersion;
    Entity entity = inventory.player.level().getEntity(menu.entityId);
    generalFlags = EntityOptions.general(entity, menu.snapshot);
    hasAge = EntityOptions.hasAge(entity, menu.snapshot);
    groups = EntityOptions.properties(entity, menu.typeId, menu.snapshot, inventory.player.level().registryAccess());
    pages.add(Page.GENERAL);
    if (menu.hasEquipment || menu.inventorySize > 0) pages.add(Page.EQUIPMENT);
    if (!groups.isEmpty()) pages.add(Page.TYPE);
    pages.add(Page.NBT);
  }

  public static void snapshot(EditorPayloads.Snapshot payload) {
    if (Minecraft.getInstance().player.containerMenu instanceof EntityEditorMenu menu && menu.containerId == payload.containerId()) {
      menu.snapshot = payload.tag();
      menu.snapshotVersion++;
    }
  }

  private static Component tabLabel(Page tab) {
    return Component.translatable("structure_studio.entity.tab." + tab.name().toLowerCase(Locale.ROOT));
  }

  @Override
  protected void init() {
    super.init();
    widgets.clear();
    refreshers.clear();
    tabs = addRenderableWidget(new PageTabs(leftPos + 4, topPos, imageWidth - 8, pages.stream().map(EntityEditorScreen::tabLabel).toList(), index -> setPage(pages.get(index))));
    buildGeneral();
    if (menu.hasEquipment && menu.isMob) buildEquipment();
    buildProperties();
    buildNbt();
    refresh();
    setPage(page);
  }

  private <T extends AbstractWidget> T add(Page target, T widget) {
    widgets.computeIfAbsent(target, key -> new ArrayList<>()).add(widget);
    if (target == Page.TYPE) return addWidget(widget);
    return addRenderableWidget(widget);
  }

  private void refreshUnlessEditing(EditBox box, String key, Supplier<String> value) {
    refreshers.add(() -> {
      if (!box.isFocused() && !pending.containsKey(key)) box.setValue(value.get());
    });
  }

  private void buildGeneral() {
    nameBox = add(Page.GENERAL, new EditBox(font, leftPos + 8, topPos + EntityEditorMenu.TOP + 19, imageWidth - 16, 16, Component.translatable("structure_studio.entity.name")));
    nameBox.setMaxLength(256);
    nameBox.setResponder(text -> queue("name", tag -> {
      if (text.isEmpty()) tag.remove("CustomName");
      else writeName(tag, Component.literal(text));
    }));
    refreshUnlessEditing(nameBox, "name", () -> {
      Component name = readName(menu.snapshot);
      return name == null ? "" : name.getString();
    });
    int flagsY = topPos + EntityEditorMenu.TOP + 44;
    for (int i = 0; i < generalFlags.size(); i++) addFlag(Page.GENERAL, generalFlags.get(i), leftPos + 8 + i % 2 * 110, flagsY + i / 2 * 15, 104);
    int flagRows = (generalFlags.size() + 1) / 2;
    generalHeight = (flagRows > 0 ? flagsY + flagRows * 15 - 3 : flagsY - 9) - topPos + 8;
    if (!hasAge) return;
    ageY = flagsY + flagRows * 15 + 6;
    generalHeight = ageY + 18 - topPos + 8;
    numberBox(Page.GENERAL, "Age", SaveKeys.Kind.INT, leftPos + 40, ageY, 60);
    Button baby = add(Page.GENERAL, Button.builder(Component.translatable("structure_studio.entity.baby"), pressed -> apply(tag -> tag.putInt("Age", AgeableMob.BABY_START_AGE))).bounds(leftPos + 106, ageY - 2, 54, 20).build());
    Button adult = add(Page.GENERAL, Button.builder(Component.translatable("structure_studio.entity.adult"), pressed -> apply(tag -> tag.putInt("Age", 0))).bounds(leftPos + 164, ageY - 2, 54, 20).build());
    refreshers.add(() -> {
      int age = Nbt.getInt(menu.snapshot, "Age");
      baby.active = age != AgeableMob.BABY_START_AGE;
      adult.active = age < 0;
    });
  }

  private FlatCheckbox addFlag(Page target, EntityOptions.Flag flag, int x, int y, int width) {
    FlatCheckbox checkbox = add(target, new FlatCheckbox(x, y, width, flag.label(), value -> apply(tag -> flag.set().accept(tag, value))));
    checkbox.setTooltip(Tooltip.create(Component.literal(flag.key())));
    refreshers.add(() -> checkbox.setSelected(flag.get().test(menu.snapshot)));
    return checkbox;
  }

  private EditBox numberBox(Page target, String key, SaveKeys.Kind kind, int x, int y, int width) {
    FilteredEditBox box = add(target, new FilteredEditBox(font, x, y, width, 16, Component.literal(key)));
    box.setMaxLength(40);
    box.setTooltip(Tooltip.create(Component.literal(key)));
    box.setFilter(text -> NumberFields.allowed(kind, text));
    box.setResponder(text -> {
      if (NumberFields.complete(kind, text)) queue(key, tag -> NumberFields.put(tag, key, kind, text));
    });
    refreshUnlessEditing(box, key, () -> NumberFields.format(menu.snapshot.get(key), kind));
    return box;
  }

  private EditBox textBox(Page target, String key, int x, int y, int width) {
    EditBox box = add(target, new EditBox(font, x, y, width, 16, Component.literal(key)));
    box.setMaxLength(1024);
    box.setTooltip(Tooltip.create(Component.literal(key)));
    box.setResponder(text -> queue(key, tag -> tag.putString(key, text)));
    refreshUnlessEditing(box, key, () -> Nbt.getString(menu.snapshot, key));
    return box;
  }

  private EditBox tagsBox(Page target, String key, int x, int y, int width) {
    EditBox box = add(target, new EditBox(font, x, y, width, 16, Component.translatable("structure_studio.entity.tags")));
    box.setMaxLength(1024);
    box.setTooltip(Tooltip.create(Component.translatable("structure_studio.entity.tags.tooltip")));
    box.setResponder(text -> queue(key, tag -> {
      ListTag list = new ListTag();
      Arrays.stream(text.split("[,\\s]+")).filter(entry -> !entry.isEmpty()).distinct().forEach(entry -> list.add(StringTag.valueOf(entry)));
      if (list.isEmpty()) tag.remove(key);
      else tag.put(key, list);
    }));
    refreshUnlessEditing(box, key, () -> {
      ListTag list = Nbt.getList(menu.snapshot, key, Tag.TAG_STRING);
      List<String> names = new ArrayList<>();
      for (int i = 0; i < list.size(); i++) names.add(Nbt.getString(list, i));
      return String.join(", ", names);
    });
    return box;
  }

  private void buildEquipment() {
    for (int i = 0; i < EntityEditorMenu.EQUIPMENT_SLOTS.length; i++) {
      if (EntityEditorMenu.EQUIPMENT_SLOTS[i] == EquipmentSlot.BODY && !menu.hasBody) continue;
      int index = i;
      String key = "drop" + i;
      FilteredEditBox box = add(Page.EQUIPMENT, new FilteredEditBox(font, leftPos + EntityEditorMenu.equipmentX(i) + 20, topPos + EntityEditorMenu.equipmentY(i), 40, 16, Component.translatable("structure_studio.entity.drop_chance")));
      box.setMaxLength(6);
      box.setTooltip(Tooltip.create(Component.translatable("structure_studio.entity.drop_chance")));
      box.setFilter(text -> text.matches("\\d{0,3}(\\.\\d?)?"));
      box.setResponder(text -> {
        if (text.isEmpty() || text.equals(".")) return;
        float chance = Float.parseFloat(text) / 100;
        queue(key, tag -> setDropChance(tag, index, chance));
      });
      refreshUnlessEditing(box, key, () -> {
        float percent = getDropChance(menu.snapshot, index) * 100;
        return percent == Math.round(percent) ? Integer.toString(Math.round(percent)) : String.format(Locale.ROOT, "%.1f", percent);
      });
    }
  }

  private int propertiesWidth() {
    return imageWidth - PAD * 2 - Scrollbar.WIDTH - 2;
  }

  private void buildProperties() {
    rows.clear();
    int x = leftPos + PAD;
    int width = propertiesWidth();
    int y = 0;
    for (EntityOptions.Group group : groups) {
      rows.add(new PropertyRow(y, 14, group.heading(), null, null, null, 0));
      y += 14;
      for (EntityOptions.Option option : group.options()) {
        switch (option) {
          case EntityOptions.Choice choice -> {
            List<String> values = new ArrayList<>(choice.values());
            String current = choice.get().apply(menu.snapshot);
            if (!values.contains(current)) values.add(current);
            CycleButton<String> button = add(Page.TYPE, CycleButton.builder(choice.display(), current).withValues(values).create(x, 0, width, 20, choice.label(), (pressed, value) -> apply(tag -> choice.set().accept(tag, value))));
            button.setTooltip(Tooltip.create(Component.literal(choice.key())));
            refreshers.add(() -> {
              String value = choice.get().apply(menu.snapshot);
              if (values.contains(value)) button.setValue(value);
            });
            rows.add(new PropertyRow(y, 22, null, null, choice.key(), button, 1));
            y += 22;
          }
          case EntityOptions.Flag flag -> {
            rows.add(new PropertyRow(y, 14, null, null, flag.key(), addFlag(Page.TYPE, flag, x, 0, width), 1));
            y += 14;
          }
          case EntityOptions.Numeric numeric -> {
            rows.add(new PropertyRow(y, 18, null, numeric.label(), numeric.key(), numberBox(Page.TYPE, numeric.key(), numeric.kind(), x + width - FIELD_WIDTH, 0, FIELD_WIDTH), 1));
            y += 18;
          }
          case EntityOptions.Text text -> {
            rows.add(new PropertyRow(y, 18, null, text.label(), text.key(), textBox(Page.TYPE, text.key(), x + width - FIELD_WIDTH, 0, FIELD_WIDTH), 1));
            y += 18;
          }
          case EntityOptions.TagList tags -> {
            rows.add(new PropertyRow(y, 18, null, tags.label(), tags.key(), tagsBox(Page.TYPE, tags.key(), x + width - TAGS_WIDTH, 0, TAGS_WIDTH), 1));
            y += 18;
          }
        }
      }
      y += 4;
    }
    propertiesHeight = y;
  }

  private int viewTop() {
    return topPos + EntityEditorMenu.TOP + PAD;
  }

  private int viewBottom() {
    return topPos + pageHeight() - PAD;
  }

  private int pageHeight() {
    return switch (page) {
      case GENERAL -> generalHeight;
      case TYPE -> Math.min(imageHeight, EntityEditorMenu.TOP + PAD * 2 + propertiesHeight);
      default -> imageHeight;
    };
  }

  private int rowTop(PropertyRow row) {
    return viewTop() + row.y() - scrollbar.scroll();
  }

  private boolean inView(PropertyRow row) {
    int top = rowTop(row);
    return top < viewBottom() && top + row.height() > viewTop();
  }

  private void layoutProperties() {
    scrollbar.layout(leftPos + imageWidth - PAD - Scrollbar.WIDTH, viewTop(), viewBottom(), propertiesHeight);
    for (PropertyRow row : rows) {
      AbstractWidget widget = row.widget();
      if (widget == null) continue;
      widget.setY(rowTop(row) + row.widgetOffset());
      Widgets.setVisible(widget, page == Page.TYPE && inView(row));
      if (!Widgets.visible(widget) && widget.isFocused()) {
        widget.setFocused(false);
        if (getFocused() == widget) setFocused(null);
      }
    }
  }

  private List<String> nbtErrorLines() {
    int width = imageWidth - NBT_ERROR_X - PAD;
    if (font.width(nbtError) <= width) return List.of(nbtError);
    String first = font.plainSubstrByWidth(nbtError, width);
    int space = first.lastIndexOf(' ');
    if (space > 0) first = first.substring(0, space);
    return List.of(first, Widgets.fitted(font, nbtError.substring(first.length()).trim(), width));
  }

  private void buildNbt() {
    //? if >=1.21.6 {
    nbtBox = add(Page.NBT, MultiLineEditBox.builder().setX(leftPos + 6).setY(topPos + EntityEditorMenu.TOP + 6).build(font, imageWidth - 22, imageHeight - EntityEditorMenu.TOP - 34, Component.translatable("structure_studio.entity.tab.nbt")));
    //?} else {
    /*nbtBox = add(Page.NBT, new MultiLineEditBox(font, leftPos + 6, topPos + EntityEditorMenu.TOP + 6, imageWidth - 22, imageHeight - EntityEditorMenu.TOP - 34, Component.empty(), Component.translatable("structure_studio.entity.tab.nbt")) {
    *///?}
      //? if <1.21.4 {
      /*@Override
      public void renderWidget(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (visible && scrollbarVisible()) Scrollbar.renderTrack(graphics, getX() + width, getY(), scrollbarWidth(), height);
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
      }

      *///?}
    //? if <1.21.6 {
      /*@Override
      public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return visible && super.mouseClicked(mouseX, mouseY, button);
      }

      @Override
      public void setValue(String value) {
        double scroll = scrollAmount();
        super.setValue(value);
        setScrollAmount(scroll);
      }
    });
    *///?}
    nbtBox.setValueListener(text -> {
      if (refreshing) return;
      nbtEdited = true;
      nbtError = null;
    });
    refreshers.add(() -> {
      if (nbtEdited) return;
      String text = new SnbtPrinterTagVisitor().visit(menu.snapshot);
      if (text.equals(nbtBox.getValue())) return;
      //? if >=1.21.6 {
      double scroll = nbtBox.scrollAmount();
      nbtBox.setValue(text);
      nbtBox.setScrollAmount(scroll);
      //?} else {
      /*nbtBox.setValue(text);
      *///?}
    });
    add(Page.NBT, Button.builder(Component.translatable("structure_studio.entity.apply"), pressed -> {
      try {
        CompoundTag tag = TagParser.parseCompoundFully(nbtBox.getValue());
        nbtEdited = false;
        nbtError = null;
        send(tag);
      } catch (CommandSyntaxException exception) {
        nbtError = exception.getMessage().replaceAll("\\s+", " ");
      }
    }).bounds(leftPos + 6, topPos + imageHeight - 24, 50, 20).build());
    add(Page.NBT, Button.builder(Component.translatable("structure_studio.entity.revert"), pressed -> {
      nbtEdited = false;
      nbtError = null;
      refresh();
    }).bounds(leftPos + 60, topPos + imageHeight - 24, 50, 20).build());
  }

  private void setPage(Page next) {
    page = next;
    menu.slotsShown = next == Page.EQUIPMENT;
    widgets.forEach((owner, list) -> list.forEach(widget -> {
      Widgets.setVisible(widget, owner == next);
      if (owner != next) widget.setFocused(false);
    }));
    //? if >=1.21.6 {
    removeWidget(nbtBox);
    if (next == Page.NBT) addRenderableWidget(nbtBox);
    //?}
    GuiEventListener focused = getFocused();
    if (focused instanceof AbstractWidget widget && !Widgets.visible(widget)) setFocused(null);
    tabs.select(pages.indexOf(next));
    layoutProperties();
  }

  private void refresh() {
    refreshing = true;
    refreshers.forEach(Runnable::run);
    refreshing = false;
  }

  private void queue(String key, Consumer<CompoundTag> change) {
    if (refreshing) return;
    pending.put(key, change);
    pendingTicks = 10;
  }

  private void flush() {
    if (!pending.isEmpty()) send(takePending());
  }

  private void apply(Consumer<CompoundTag> change) {
    if (refreshing) return;
    CompoundTag tag = takePending();
    change.accept(tag);
    send(tag);
  }

  private CompoundTag takePending() {
    CompoundTag tag = menu.snapshot.copy();
    pending.values().forEach(change -> change.accept(tag));
    pending.clear();
    return tag;
  }

  private void send(CompoundTag tag) {
    menu.snapshot = tag;
    ClientPlatform.sendToServer(new EditorPayloads.Apply(menu.containerId, tag));
  }

  private HolderLookup.Provider registries() {
    return minecraft.level.registryAccess();
  }

  private Component readName(CompoundTag tag) {
    //? if >=1.21.5 {
    return tag.read("CustomName", ComponentSerialization.CODEC, registries().createSerializationContext(NbtOps.INSTANCE)).orElse(null);
    //?} else {
    /*String json = Nbt.getString(tag, "CustomName");
    return json.isEmpty() ? null : Component.Serializer.fromJson(json, registries());
    *///?}
  }

  private void writeName(CompoundTag tag, Component name) {
    //? if >=1.21.5 {
    tag.store("CustomName", ComponentSerialization.CODEC, registries().createSerializationContext(NbtOps.INSTANCE), name);
    //?} else {
    /*tag.putString("CustomName", Component.Serializer.toJson(name, registries()));
    *///?}
  }

  //? if >=1.21.5 {
  private static float getDropChance(CompoundTag tag, int index) {
    return Nbt.getCompound(tag, "drop_chances").getFloatOr(EntityEditorMenu.EQUIPMENT_SLOTS[index].getSerializedName(), DEFAULT_DROP_CHANCE);
  }

  private static void setDropChance(CompoundTag tag, int index, float chance) {
    CompoundTag chances = Nbt.getCompound(tag, "drop_chances");
    chances.putFloat(EntityEditorMenu.EQUIPMENT_SLOTS[index].getSerializedName(), chance);
    tag.put("drop_chances", chances);
  }
  //?} else {
  /*private static float getDropChance(CompoundTag tag, int index) {
    if (index == 6) return tag.contains("body_armor_drop_chance") ? tag.getFloat("body_armor_drop_chance") : DEFAULT_DROP_CHANCE;
    ListTag list = Nbt.getList(tag, index < 4 ? "ArmorDropChances" : "HandDropChances", Tag.TAG_FLOAT);
    int position = index < 4 ? 3 - index : index - 4;
    return position < list.size() ? Nbt.getFloat(list, position) : DEFAULT_DROP_CHANCE;
  }

  private static void setDropChance(CompoundTag tag, int index, float chance) {
    if (index == 6) {
      tag.putFloat("body_armor_drop_chance", chance);
      return;
    }
    String key = index < 4 ? "ArmorDropChances" : "HandDropChances";
    int size = index < 4 ? 4 : 2;
    int position = index < 4 ? 3 - index : index - 4;
    ListTag list = Nbt.getList(tag, key, Tag.TAG_FLOAT);
    while (list.size() < size) list.add(FloatTag.valueOf(DEFAULT_DROP_CHANCE));
    list.set(position, FloatTag.valueOf(chance));
    tag.put(key, list);
  }
  *///?}

  @Override
  protected void containerTick() {
    super.containerTick();
    if (pendingTicks > 0 && --pendingTicks == 0) flush();
    if (seenVersion != menu.snapshotVersion || getFocused() != lastFocused) {
      seenVersion = menu.snapshotVersion;
      lastFocused = getFocused();
      refresh();
    }
  }

  @Override
  public void removed() {
    flush();
    super.removed();
  }

  //? if >=1.21.9 {
  @Override
  public boolean keyPressed(KeyEvent event) {
    if (event.key() != InputConstants.KEY_ESCAPE && focusedTextWidget() instanceof AbstractWidget widget) {
      widget.keyPressed(event);
      return true;
    }
    return super.keyPressed(event);
  }
  //?} else {
  /*@Override
  public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
    if (keyCode != InputConstants.KEY_ESCAPE && focusedTextWidget() instanceof AbstractWidget widget) {
      widget.keyPressed(keyCode, scanCode, modifiers);
      return true;
    }
    return super.keyPressed(keyCode, scanCode, modifiers);
  }
  *///?}

  private AbstractWidget focusedTextWidget() {
    return getFocused() instanceof AbstractWidget widget && Widgets.visible(widget) && widget.isFocused() && (widget instanceof EditBox || widget instanceof MultiLineEditBox) ? widget : null;
  }

  @Override
  public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
    if (page == Page.TYPE && scrollbar.shown() && mouseX >= leftPos && mouseX < leftPos + imageWidth && mouseY >= topPos && mouseY < topPos + pageHeight()) {
      scrollbar.scrollBy(-(int) Math.round(scrollY * 18));
      layoutProperties();
      return true;
    }
    return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
  }

  //? if >=26.4 {
  @Override
  public Optional<GuiEventListener> getChildAt(double mouseX, double mouseY) {
    for (GuiEventListener child : children()) {
      if (child instanceof SlotGroup group && group.children().stream().noneMatch(slot -> slot.isMouseOver(mouseX, mouseY))) continue;
      if (child.isMouseOver(mouseX, mouseY)) return Optional.of(child);
    }
    return Optional.empty();
  }
  //?}

  //? if >=1.21.9 {
  @Override
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    return clicked(event.x(), event.y(), event.button(), () -> super.mouseClicked(event, doubleClick));
  }

  @Override
  public boolean mouseReleased(MouseButtonEvent event) {
    scrollbar.release();
    return super.mouseReleased(event);
  }

  @Override
  public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
    if (scrollbar.drag(event.y())) {
      layoutProperties();
      return true;
    }
    if (getFocused() instanceof AbstractWidget widget && Widgets.visible(widget) && widget.mouseDragged(event, dragX, dragY)) return true;
    return super.mouseDragged(event, dragX, dragY);
  }
  //?} else {
  /*@Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    return clicked(mouseX, mouseY, button, () -> super.mouseClicked(mouseX, mouseY, button));
  }

  @Override
  public boolean mouseReleased(double mouseX, double mouseY, int button) {
    scrollbar.release();
    return super.mouseReleased(mouseX, mouseY, button);
  }

  @Override
  public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
    if (scrollbar.drag(mouseY)) {
      layoutProperties();
      return true;
    }
    if (getFocused() instanceof AbstractWidget widget && Widgets.visible(widget) && widget.mouseDragged(mouseX, mouseY, button, dragX, dragY)) return true;
    return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
  }
  *///?}

  private boolean clicked(double mouseX, double mouseY, int button, BooleanSupplier fallback) {
    if (page == Page.TYPE && scrollbar.press(mouseX, mouseY, button)) {
      layoutProperties();
      return true;
    }
    if (page == Page.TYPE && !insideView(mouseY)) {
      widgets.getOrDefault(Page.TYPE, List.of()).forEach(widget -> Widgets.setVisible(widget, false));
      boolean handled = fallback.getAsBoolean();
      layoutProperties();
      return handled;
    }
    return fallback.getAsBoolean();
  }

  @Override
  //? if >=26.4 {
  public void extractRenderState(GuiGraphicsExtractor graphics) {
    super.extractRenderState(graphics);
    int mouseX = graphics.mouseX();
    int mouseY = graphics.mouseY();
    if (page == Page.TYPE) renderProperties(graphics, mouseX, mouseY, graphics.partialTicks());
    SlotWidget hoveredWidget = getHoveredSlot();
    Slot hoveredSlot = hoveredWidget == null ? null : hoveredWidget.slot();
  //?} else if >=26.1 {
  /*public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    if (page == Page.TYPE) renderProperties(graphics, mouseX, mouseY, partialTick);
  *///?} else {
  /*public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    super.render(graphics, mouseX, mouseY, partialTick);
    if (page == Page.TYPE) renderProperties(graphics, mouseX, mouseY, partialTick);
    renderTooltip(graphics, mouseX, mouseY);
  *///?}
    renderTooltips(graphics, hoveredSlot, mouseX, mouseY);
  }

  private void renderTooltips(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY) {
    int slotIndex = slot == null ? -1 : menu.slots.indexOf(slot);
    if (slotIndex >= 0 && slotIndex < menu.equipmentCount && !slot.hasItem() && menu.getCarried().isEmpty()) graphics.setTooltipForNextFrame(Component.translatable("structure_studio.entity.slot." + EntityEditorMenu.EQUIPMENT_SLOTS[slotIndex].getName()), mouseX, mouseY);
    if (page == Page.NBT && nbtError != null && mouseX >= leftPos + NBT_ERROR_X && mouseX < leftPos + imageWidth - PAD && mouseY >= topPos + imageHeight - 24 && mouseY < topPos + imageHeight - 4) graphics.setTooltipForNextFrame(Component.literal(nbtError), mouseX, mouseY);
    if (page != Page.TYPE || !insideView(mouseY)) return;
    for (PropertyRow row : rows) {
      if (row.label() == null || !inView(row)) continue;
      int top = rowTop(row);
      if (mouseX >= leftPos + PAD && mouseX < leftPos + PAD + labelWidth(row) && mouseY >= top && mouseY < top + row.height()) graphics.setTooltipForNextFrame(Component.literal(row.key()), mouseX, mouseY);
    }
  }

  private int labelWidth(PropertyRow row) {
    return row.widget().getX() - leftPos - PAD - 4;
  }

  private boolean insideView(double mouseY) {
    return mouseY >= viewTop() && mouseY < viewBottom();
  }

  private void renderProperties(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    boolean inside = insideView(mouseY);
    int widgetMouseX = inside ? mouseX : -1;
    int widgetMouseY = inside ? mouseY : -1;
    graphics.enableScissor(leftPos, viewTop(), leftPos + imageWidth, viewBottom());
    for (PropertyRow row : rows) {
      if (!inView(row)) continue;
      int x = leftPos + PAD;
      int y = rowTop(row);
      if (row.heading() != null) {
        graphics.text(font, row.heading(), x, y + 3, 0xFF404040, false);
        graphics.fill(x, y + 12, x + propertiesWidth(), y + 13, 0xFF8B8B8B);
      } else if (row.label() != null) {
        graphics.text(font, Widgets.fitted(font, row.label().getString(), labelWidth(row)), x, y + 5, 0xFF404040, false);
      }
      //? if >=26.4 {
      if (row.widget() != null) row.widget().extractRenderState(graphics);
      //?} else if >=26.1 {
      /*if (row.widget() != null) row.widget().extractRenderState(graphics, widgetMouseX, widgetMouseY, partialTick);
      *///?} else {
      /*if (row.widget() != null) row.widget().render(graphics, widgetMouseX, widgetMouseY, partialTick);
      *///?}
    }
    graphics.disableScissor();
  }

  @Override
  //? if >=26.4 {
  public void extractBackground(GuiGraphicsExtractor graphics) {
    super.extractBackground(graphics);
  //?} else if >=26.1 {
  /*public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    super.extractBackground(graphics, mouseX, mouseY, partialTick);
  *///?} else {
  /*protected void renderBg(GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
  *///?}
    Widgets.window(graphics, leftPos, topPos + EntityEditorMenu.TOP, leftPos + imageWidth, topPos + pageHeight());
    for (Slot slot : menu.slots) {
      if (!slot.isActive()) continue;
      int x = leftPos + slot.x - 1;
      int y = topPos + slot.y - 1;
      graphics.fill(x, y, x + 18, y + 18, 0xFFFFFFFF);
      graphics.fill(x, y, x + 17, y + 17, 0xFF373737);
      graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }
    if (page == Page.TYPE) scrollbar.render(graphics);
  }

  @Override
  //? if >=26.4 {
  protected void extractLabels(GuiGraphicsExtractor graphics) {
  //?} else if >=26.1 {
  /*protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
  *///?} else {
  /*protected void renderLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
  *///?}
    switch (page) {
      case GENERAL -> {
        graphics.text(font, Component.translatable("structure_studio.entity.name"), 8, EntityEditorMenu.TOP + 8, 0xFF404040, false);
        if (hasAge) graphics.text(font, Component.translatable("structure_studio.entity.age"), 8, ageY - topPos + 4, 0xFF404040, false);
      }
      case EQUIPMENT -> {
        if (menu.isMob) {
          for (int i = 0; i < EntityEditorMenu.EQUIPMENT_SLOTS.length; i++) {
            if (EntityEditorMenu.EQUIPMENT_SLOTS[i] != EquipmentSlot.BODY || menu.hasBody) graphics.text(font, "%", EntityEditorMenu.equipmentX(i) + 63, EntityEditorMenu.equipmentY(i) + 4, 0xFF404040, false);
          }
        }
        graphics.text(font, YOUR_INVENTORY, EntityEditorMenu.INVENTORY_X - 1, menu.playerLabelY, 0xFF404040, false);
      }
      case NBT -> {
        if (nbtError == null) break;
        List<String> lines = nbtErrorLines();
        int y = imageHeight - 14 - lines.size() * 5;
        for (String line : lines) {
          graphics.text(font, line, NBT_ERROR_X, y, 0xFFAA0000, false);
          y += 10;
        }
      }
      default -> {
      }
    }
  }
}
