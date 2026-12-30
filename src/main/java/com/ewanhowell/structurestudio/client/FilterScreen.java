package com.ewanhowell.structurestudio.client;

import com.ewanhowell.structurestudio.filter.BlockPattern;
import com.ewanhowell.structurestudio.filter.FilterPayloads;
import com.ewanhowell.structurestudio.filter.StructureCatalog;
import com.ewanhowell.structurestudio.filter.StructureFacts;
import com.ewanhowell.structurestudio.filter.StructureFilter;
import com.ewanhowell.structurestudio.filter.StructureFilter.Type;
import com.google.common.base.Suppliers;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class FilterScreen extends Screen {
  private static final class Rule {
    private Type type = Type.NAME;
    private boolean has = true;
    private String value = "";
  }

  private static final class Group {
    private boolean any = true;
    private final List<Rule> rules = new ArrayList<>();
  }

  private record Placed(AbstractWidget widget, int y) {}

  private record Join(AbstractWidget widget, Group group, boolean flips) {}

  private static final WidgetSprites REMOVE = new WidgetSprites(Identifier.withDefaultNamespace("widget/cross_button"), Identifier.withDefaultNamespace("widget/cross_button_highlighted"));
  private static final int LEFT = 12;
  private static final int TOP = 54;
  private static final int LIST_MIN_WIDTH = 400;
  private static final int RULE_HEIGHT = 18;
  private static final int GROUP_GAP = 15;
  private static final int MATCH_HEIGHT = 12;
  private static final int SUGGESTIONS_WANTED = 4;
  private static final int ICON_MILLIS = 1000;
  private static final int WHITE = 0xFFFFFFFF;
  private static final int GREY = 0xFFA0A0A0;
  private static final int RED = 0xFFFF5555;

  private final Screen parent;
  private final Component accept;
  private final Supplier<StructureCatalog> catalogs;
  private final Consumer<StructureFilter> picked;
  private final List<Group> groups = new ArrayList<>();
  private final List<Placed> scrolled = new ArrayList<>();
  private final List<Join> joins = new ArrayList<>();
  private final Map<EditBox, Rule> boxes = new HashMap<>();
  private final List<AbstractWidget> fixed = new ArrayList<>();
  private final Scrollbar groupBar = new Scrollbar();
  private final Scrollbar matchBar = new Scrollbar();
  private boolean any;
  private boolean showMatches;
  private Rule focusNext;
  private EditBox focusedBox;
  private StructureCatalog catalog;
  private List<Identifier> matches = List.of();
  private DropdownList dropdown;
  private Button done;
  private int columnWidth;
  private int cardWidth;
  private int bottom;
  private int matchLeft;
  private int matchWidth;

  public static void open(FilterPayloads.Open payload) {
    Minecraft minecraft = Minecraft.getInstance();
    CompletableFuture<StructureCatalog> reading = WorldStructures.read(minecraft.getSingleplayerServer());
    minecraft.gui.setScreen(new FilterScreen(null, Component.translatable("structure_studio.filter.save"), payload.filter(), () -> reading.getNow(null), picked -> {
      if (picked.equals(payload.filter())) minecraft.gui.setScreen(null);
      else ClientPlatform.sendToServer(new FilterPayloads.Pick(picked));
    }));
  }

  FilterScreen(Screen parent, Component accept, StructureFilter filter, Supplier<StructureCatalog> catalogs, Consumer<StructureFilter> picked) {
    super(Component.translatable("structure_studio.filter.title"));
    this.parent = parent;
    this.accept = accept;
    this.catalogs = catalogs;
    this.picked = picked;
    any = filter.any();
    for (StructureFilter.Group from : filter.groups()) {
      Group group = new Group();
      group.any = from.any();
      for (StructureFilter.Rule saved : from.rules()) {
        Rule rule = new Rule();
        rule.type = saved.type();
        rule.has = saved.has();
        rule.value = saved.value();
        group.rules.add(rule);
      }
      groups.add(group);
    }
    if (groups.isEmpty()) addGroup();
  }

  private StructureFilter filter() {
    List<StructureFilter.Group> out = new ArrayList<>();
    for (Group group : groups) {
      List<StructureFilter.Rule> rules = group.rules.stream().filter(rule -> rule.type == Type.STARTER || !rule.value.isBlank()).map(rule -> new StructureFilter.Rule(rule.type, rule.has, rule.value.strip())).toList();
      if (!rules.isEmpty()) out.add(new StructureFilter.Group(group.any, rules));
    }
    return out.isEmpty() ? StructureFilter.NONE : new StructureFilter(any, out);
  }

  @Override
  protected void init() {
    dropdown = null;
    scrolled.clear();
    joins.clear();
    boxes.clear();
    focusedBox = null;
    fixed.clear();
    boolean wide = width >= LIST_MIN_WIDTH;
    if (wide) showMatches = false;
    columnWidth = wide ? Widgets.clamp(width * 294 / 480, 250, 380) : width - LEFT * 2;
    bottom = height - 38;
    matchLeft = wide ? LEFT + columnWidth + 10 : LEFT;
    matchWidth = width - matchLeft - LEFT;
    int content = groups.stream().mapToInt(FilterScreen::groupHeight).sum() + GROUP_GAP * (groups.size() - 1);
    cardWidth = content > bottom - TOP ? columnWidth - 9 : columnWidth;
    groupBar.layout(LEFT + columnWidth - Scrollbar.WIDTH, TOP, bottom, content);

    if (!showMatches) {
      addFixed(Button.builder(Component.translatable("structure_studio.filter.add_group"), button -> {
        addGroup();
        rebuild();
        groupBar.scrollBy(Integer.MAX_VALUE / 2);
        place();
      }).bounds(LEFT + columnWidth - 70, 36, 70, 15).build());
    }
    if (!wide) {
      int right = showMatches ? LEFT + columnWidth : LEFT + columnWidth - 72;
      addFixed(Button.builder(Component.translatable(showMatches ? "structure_studio.filter.show_filters" : "structure_studio.filter.show_matches"), button -> toggleMatches()).bounds(right - 90, 36, 90, 15).build());
    }
    done = Button.builder(accept, button -> picked.accept(filter())).bounds(width / 2 - 154, height - 26, 150, 20).build();
    addFixed(done);
    addFixed(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose()).bounds(width / 2 + 4, height - 26, 150, 20).build());

    if (!showMatches) {
      int y = 0;
      for (Group group : groups) {
        if (y > 0) {
          addJoin(LEFT + cardWidth / 2 - 16, y + 1, 32, 13, any, null, "structure_studio.filter.", button -> {
            any = !any;
            rebuild();
          });
          y += GROUP_GAP;
        }
        buildGroup(group, y);
        y += groupHeight(group);
      }
    }
    place();
    refresh();
  }

  @Override
  protected void setInitialFocus() {
    if (getFocused() == null) super.setInitialFocus();
  }

  private void buildGroup(Group group, int top) {
    int y = top + 4;
    for (Rule rule : group.rules) {
      if (rule != group.rules.getFirst()) addJoin(LEFT + 4, y, 26, 16, group.any, group, "structure_studio.filter.", button -> {
        group.any = !group.any;
        rebuild();
      });
      addScrolled(new DropdownButton(font, LEFT + 32, 74, 16, Component.translatable("structure_studio.filter.type." + rule.type.getSerializedName() + (rule.type == Type.STARTER ? ".short" : "")), button -> openTypes(rule, button)), y);
      addScrolled(Button.builder(hasLabel(rule), button -> {
        rule.has = !rule.has;
        button.setMessage(hasLabel(rule));
        refresh();
      }).bounds(LEFT + 108, 0, 36, 16).build(), y);
      if (rule.type != Type.STARTER) addScrolled(valueBox(rule), y);
      addScrolled(new ImageButton(LEFT + cardWidth - 18, 0, 14, 14, REMOVE, button -> {
        group.rules.remove(rule);
        if (group.rules.isEmpty()) groups.remove(group);
        if (groups.isEmpty()) addGroup();
        rebuild();
      }, Component.translatable("structure_studio.filter.remove")), y + 1);
      y += RULE_HEIGHT;
    }
    Button add = Button.builder(word("structure_studio.filter.add_", group.any), button -> {
      Rule rule = new Rule();
      rule.type = group.rules.getLast().type;
      group.rules.add(rule);
      focusNext = rule;
      rebuild();
    }).bounds(LEFT + 4, 0, 36, 15).build();
    addScrolled(add, y);
    joins.add(new Join(add, group, false));
  }

  private EditBox valueBox(Rule rule) {
    FilteredEditBox box = new FilteredEditBox(font, LEFT + 146, 0, cardWidth - 166, 16, Component.translatable("structure_studio.filter.type." + rule.type.getSerializedName()));
    box.setMaxLength(rule.type == Type.SIZE ? 6 : 256);
    if (rule.type == Type.SIZE) box.setFilter(text -> text.chars().allMatch(c -> c >= '0' && c <= '9'));
    box.setHint(Component.translatable("structure_studio.filter.hint." + rule.type.getSerializedName()).withStyle(ChatFormatting.DARK_GRAY));
    box.setValue(rule.value);
    box.moveCursorToStart(false);
    box.setResponder(text -> {
      rule.value = text;
      refresh();
      openSuggestions(rule, box);
    });
    boxes.put(box, rule);
    if (rule == focusNext) {
      focusNext = null;
      focusedBox = box;
      setFocused(box);
    }
    return box;
  }

  private void addGroup() {
    Group group = new Group();
    Rule rule = new Rule();
    group.rules.add(rule);
    groups.add(group);
    focusNext = rule;
  }

  private void addFixed(AbstractWidget widget) {
    widget.setTabOrderGroup(1);
    fixed.add(addRenderableWidget(widget));
  }

  private void addScrolled(AbstractWidget widget, int y) {
    scrolled.add(new Placed(addWidget(widget), y));
  }

  private void addJoin(int x, int y, int width, int height, boolean any, Group group, String key, Button.OnPress flip) {
    Button button = Button.builder(word(key, any), flip).bounds(x, 0, width, height).build();
    addScrolled(button, y);
    joins.add(new Join(button, group, true));
  }

  private static Component word(String key, boolean any) {
    return Component.translatable(key + (any ? "or" : "and")).withStyle(any ? ChatFormatting.GOLD : ChatFormatting.AQUA);
  }

  private static Component hasLabel(Rule rule) {
    String key = switch (rule.type) {
      case SIZE -> rule.has ? "over" : "under";
      case STARTER -> rule.has ? "yes" : "no";
      default -> rule.has ? "has" : "not";
    };
    return Component.translatable("structure_studio.filter." + key).withStyle(rule.has ? ChatFormatting.GREEN : ChatFormatting.RED);
  }

  private static int groupHeight(Group group) {
    return 7 + RULE_HEIGHT * group.rules.size() + 16;
  }

  private void rebuild() {
    clearFocus();
    rebuildWidgets();
  }

  private void toggleMatches() {
    showMatches = !showMatches;
    rebuild();
  }

  private void place() {
    for (Placed placed : scrolled) placed.widget().setY(TOP + placed.y() - groupBar.scroll());
  }

  private void refresh() {
    if (catalog != null) matches = catalog.matching(filter());
    if (done != null) done.active = catalog == null || !matches.isEmpty();
    matchBar.layout(matchLeft + matchWidth - Scrollbar.WIDTH - 1, TOP + 1, bottom - 1, matches.size() * MATCH_HEIGHT + 6);
  }

  @Override
  public void tick() {
    if (catalog != null) return;
    catalog = catalogs.get();
    if (catalog != null) refresh();
  }

  @Override
  public void onClose() {
    minecraft.gui.setScreen(parent);
  }

  private void openTypes(Rule rule, AbstractWidget button) {
    List<DropdownList.Row> rows = new ArrayList<>();
    for (Type type : Type.values()) rows.add(new DropdownList.Row(Component.translatable("structure_studio.filter.type." + type.getSerializedName()).getString(), "", null, () -> {
      if (type == rule.type) return;
      rule.type = type;
      rule.has = true;
      rule.value = "";
      focusNext = type == Type.STARTER ? null : rule;
      rebuild();
    }));
    dropdown = new DropdownList(font, button, rows, "", rule.type.ordinal(), rows.size(), 4, height - 4, width - LEFT);
  }

  private void openSuggestions(Rule rule, EditBox box) {
    dropdown = null;
    if (catalog == null) return;
    String typed = StructureFacts.normalise(rule.value);
    boolean full = StructureFacts.isFullId(typed);
    List<DropdownList.Row> rows = new ArrayList<>();
    boolean states = rule.type == Type.BLOCK && BlockPattern.isPattern(typed);
    boolean includes = rule.type != Type.NAME && rule.type != Type.SIZE && !states && !full && !typed.isEmpty();
    int including = includes ? catalog.count(rule.type, typed) : 0;
    if (including > 0) rows.add(new DropdownList.Row(Component.translatable("structure_studio.filter.any_with", typed).getString(), Integer.toString(including), hasIcons(rule.type) ? () -> ItemStack.EMPTY : null, () -> {}));
    for (StructureCatalog.Suggestion suggestion : catalog.suggest(rule.type, typed)) {
      rows.add(new DropdownList.Row(states ? BlockPattern.lastState(suggestion.value()) : full ? suggestion.value() : StructureFacts.shorten(suggestion.value()), Integer.toString(suggestion.count()), hasIcons(rule.type) ? cycling(rule.type, suggestion.icons()) : null, () -> {
        box.setValue(suggestion.value());
        box.moveCursorToEnd(false);
      }));
    }
    if (!rows.isEmpty()) dropdown = new DropdownList(font, box, rows, states ? BlockPattern.lastState(typed) : typed, including > 0 ? 0 : -1, SUGGESTIONS_WANTED, 4, height - 4, width - LEFT);
  }

  private static boolean hasIcons(Type type) {
    return type == Type.BLOCK || type == Type.ENTITY || type == Type.LOOT_ITEM;
  }

  private static Supplier<ItemStack> cycling(Type type, List<String> names) {
    Supplier<List<ItemStack>> icons = Suppliers.memoize(() -> names.stream().map(name -> icon(type, name)).filter(item -> item != Items.AIR).distinct().map(ItemStack::new).toList());
    return () -> icons.get().isEmpty() ? ItemStack.EMPTY : icons.get().get((int) (System.currentTimeMillis() / ICON_MILLIS % icons.get().size()));
  }

  private static Item icon(Type type, String name) {
    Identifier id = Identifier.parse(name);
    Optional<Item> item = switch (type) {
      case BLOCK -> BuiltInRegistries.BLOCK.getOptional(id).map(Block::asItem);
      case ENTITY -> BuiltInRegistries.ITEM.getOptional(id.withSuffix("_spawn_egg")).or(() -> BuiltInRegistries.ITEM.getOptional(id));
      default -> BuiltInRegistries.ITEM.getOptional(id);
    };
    return item.orElse(Items.AIR);
  }

  private void pick(Runnable pick) {
    if (pick != null) pick.run();
    dropdown = null;
  }

  private boolean press(double mouseX, double mouseY, int button) {
    if (dropdown != null) {
      if (dropdown.contains(mouseX, mouseY)) {
        Runnable pick = dropdown.click(mouseX, mouseY, button);
        if (pick != null) pick(pick);
        return true;
      }
      boolean toggled = dropdown.anchor() instanceof DropdownButton && dropdown.anchor().isMouseOver(mouseX, mouseY);
      dropdown = null;
      if (toggled) return true;
    }
    if (!showMatches && groupBar.press(mouseX, mouseY, button)) {
      place();
      return true;
    }
    return matchesShown() && matchBar.press(mouseX, mouseY, button);
  }

  private boolean reachable(double mouseX, double mouseY) {
    return mouseY >= TOP && mouseY < bottom || fixed.stream().anyMatch(widget -> widget.isMouseOver(mouseX, mouseY));
  }

  private void clicked(boolean handled, double mouseX, double mouseY) {
    if (!handled) {
      clearFocus();
      return;
    }
    if (getFocused() != null && !children().contains(getFocused())) setFocused(focusedBox);
    if (dropdown == null && getFocused() instanceof EditBox box && box.isMouseOver(mouseX, mouseY)) openSuggestions(boxes.get(box), box);
  }

  private boolean dragged(double mouseY) {
    if (dropdown != null && dropdown.drag(mouseY) || matchBar.drag(mouseY)) return true;
    if (!groupBar.drag(mouseY)) return false;
    place();
    return true;
  }

  private void released() {
    if (dropdown != null) dropdown.release();
    groupBar.release();
    matchBar.release();
  }

  private boolean key(int key) {
    if (dropdown == null) {
      if (key != InputConstants.KEY_ESCAPE || !showMatches) return false;
      toggleMatches();
      return true;
    }
    switch (key) {
      case InputConstants.KEY_ESCAPE -> dropdown = null;
      case InputConstants.KEY_UP -> dropdown.move(-1);
      case InputConstants.KEY_DOWN -> dropdown.move(1);
      case InputConstants.KEY_TAB, InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> pick(dropdown.selected());
      default -> {
        return false;
      }
    }
    return true;
  }

  private void revealFocused() {
    for (Placed placed : scrolled) {
      if (placed.widget() != getFocused()) continue;
      int y = placed.widget().getY();
      if (y < TOP) groupBar.scrollBy(y - TOP - 4);
      else if (y + RULE_HEIGHT > bottom) groupBar.scrollBy(y + RULE_HEIGHT + 4 - bottom);
    }
    place();
  }

  //? if >=1.21.9 {
  @Override
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    if (press(event.x(), event.y(), event.button())) return true;
    boolean handled = reachable(event.x(), event.y()) && super.mouseClicked(event, doubleClick);
    clicked(handled, event.x(), event.y());
    return handled;
  }

  @Override
  public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
    return dragged(event.y()) || super.mouseDragged(event, dragX, dragY);
  }

  @Override
  public boolean mouseReleased(MouseButtonEvent event) {
    released();
    return super.mouseReleased(event);
  }

  @Override
  public boolean keyPressed(KeyEvent event) {
    if (key(event.key())) return true;
    boolean handled = super.keyPressed(event);
    revealFocused();
    return handled;
  }
  //?} else {
  /*@Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    if (press(mouseX, mouseY, button)) return true;
    boolean handled = reachable(mouseX, mouseY) && super.mouseClicked(mouseX, mouseY, button);
    clicked(handled, mouseX, mouseY);
    return handled;
  }

  @Override
  public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
    return dragged(mouseY) || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
  }

  @Override
  public boolean mouseReleased(double mouseX, double mouseY, int button) {
    released();
    return super.mouseReleased(mouseX, mouseY, button);
  }

  @Override
  public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
    if (key(keyCode)) return true;
    boolean handled = super.keyPressed(keyCode, scanCode, modifiers);
    revealFocused();
    return handled;
  }
  *///?}

  @Override
  public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
    if (dropdown != null && dropdown.contains(mouseX, mouseY)) {
      dropdown.scroll(scrollY);
    } else if (matchesShown() && mouseX >= matchLeft) {
      matchBar.scrollBy(-(int) (scrollY * MATCH_HEIGHT * 3));
    } else {
      dropdown = null;
      groupBar.scrollBy(-(int) (scrollY * RULE_HEIGHT));
      place();
    }
    return true;
  }

  private boolean matchesShown() {
    return showMatches || width >= LIST_MIN_WIDTH;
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
    Widgets.frame(graphics, width, height);
  }

  @Override
  //? if >=26.4 {
  public void extractRenderState(GuiGraphicsExtractor graphics) {
    int mouseX = graphics.mouseX();
    int mouseY = graphics.mouseY();
    if (dropdown != null && dropdown.contains(mouseX, mouseY)) graphics.extractWithoutMouse(() -> renderScreen(graphics, graphics.mouseX(), graphics.mouseY(), 0));
    else renderScreen(graphics, mouseX, mouseY, 0);
  //?} else if >=26.1 {
  /*public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    boolean covered = dropdown != null && dropdown.contains(mouseX, mouseY);
    renderScreen(graphics, covered ? -1 : mouseX, covered ? -1 : mouseY, partialTick);
  *///?} else {
  /*public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    boolean covered = dropdown != null && dropdown.contains(mouseX, mouseY);
    renderScreen(graphics, covered ? -1 : mouseX, covered ? -1 : mouseY, partialTick);
  *///?}
    if (dropdown != null) dropdown.render(graphics, mouseX, mouseY);
  }

  private void renderScreen(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    //? if >=26.4 {
    super.extractRenderState(graphics);
    //?} else if >=26.1 {
    /*super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    *///?} else {
    /*super.render(graphics, mouseX, mouseY, partialTick);
    *///?}
    graphics.centeredText(font, title, width / 2, 13, WHITE);
    Component count = catalog == null ? Component.empty() : Component.translatable("structure_studio.filter.count", matches.size(), catalog.size());
    if (width >= LIST_MIN_WIDTH) {
      graphics.text(font, Component.translatable("structure_studio.filter.filters"), LEFT, 40, GREY);
      graphics.text(font, Component.translatable("structure_studio.filter.matches"), matchLeft, 40, GREY);
      graphics.text(font, count, matchLeft + matchWidth - font.width(count), 40, WHITE);
    } else {
      graphics.text(font, count, LEFT, 40, WHITE);
    }
    if (matchesShown()) renderMatches(graphics, mouseX, mouseY);
    if (!showMatches) renderGroups(graphics, mouseX, mouseY, partialTick);
  }

  private void renderGroups(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    graphics.enableScissor(LEFT, TOP, LEFT + columnWidth, bottom);
    int y = TOP - groupBar.scroll();
    for (Group group : groups) {
      if (group != groups.getFirst()) {
        graphics.fill(LEFT, y + 7, LEFT + cardWidth, y + 8, 0xFF4A4A4A);
        y += GROUP_GAP;
      }
      int end = y + groupHeight(group);
      graphics.fill(LEFT, y, LEFT + cardWidth, end, 0xFF6A6A6A);
      graphics.fill(LEFT + 1, y + 1, LEFT + cardWidth - 1, end - 1, 0xFF1C1C1C);
      y = end;
    }
    for (Placed placed : scrolled) {
      //? if >=26.4 {
      placed.widget().extractRenderState(graphics);
      //?} else if >=26.1 {
      /*placed.widget().extractRenderState(graphics, mouseX, mouseY, partialTick);
      *///?} else {
      /*placed.widget().render(graphics, mouseX, mouseY, partialTick);
      *///?}
    }
    Join hovered = joins.stream().filter(join -> join.flips() && join.widget().isHovered()).findFirst().orElse(null);
    if (hovered != null) for (Join join : joins) if (join.group() == hovered.group()) outline(graphics, join.widget());
    graphics.disableScissor();
    groupBar.render(graphics);
    if (dropdown != null) return;
    if (hovered == null) {
      for (EditBox box : boxes.keySet()) if (box.isHovered() && font.width(box.getValue()) > box.getInnerWidth()) graphics.setTooltipForNextFrame(Component.literal(box.getValue()), mouseX, mouseY);
      return;
    }
    boolean joinsAny = hovered.group() == null ? any : hovered.group().any;
    graphics.setTooltipForNextFrame(Component.translatable("structure_studio.filter.change_to", word("structure_studio.filter.", !joinsAny)), mouseX, mouseY);
  }

  private static void outline(GuiGraphicsExtractor graphics, AbstractWidget widget) {
    int right = widget.getX() + widget.getWidth();
    int end = widget.getY() + widget.getHeight();
    graphics.fill(widget.getX(), widget.getY(), right, widget.getY() + 1, WHITE);
    graphics.fill(widget.getX(), end - 1, right, end, WHITE);
    graphics.fill(widget.getX(), widget.getY(), widget.getX() + 1, end, WHITE);
    graphics.fill(right - 1, widget.getY(), right, end, WHITE);
  }

  private void renderMatches(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    int right = matchLeft + matchWidth;
    graphics.fill(matchLeft, TOP, right, bottom, GREY);
    graphics.fill(matchLeft + 1, TOP + 1, right - 1, bottom - 1, 0xFF000000);
    if (catalog == null || matches.isEmpty()) {
      graphics.text(font, Component.translatable(catalog == null ? "structure_studio.filter.reading" : "structure_studio.filter.no_matches"), matchLeft + 5, TOP + 4, catalog == null ? GREY : RED);
      return;
    }
    int textRight = right - (matchBar.shown() ? Scrollbar.WIDTH + 3 : 4);
    graphics.enableScissor(matchLeft + 1, TOP + 1, right - 1, bottom - 1);
    for (int i = matchBar.scroll() / MATCH_HEIGHT; i < matches.size(); i++) {
      int y = TOP + 4 + i * MATCH_HEIGHT - matchBar.scroll();
      if (y >= bottom) break;
      String path = matches.get(i).getPath();
      graphics.text(font, Widgets.fittedEnd(font, path.substring(path.lastIndexOf('/') + 1), textRight - matchLeft - 5), matchLeft + 5, y, WHITE);
    }
    graphics.disableScissor();
    matchBar.render(graphics);
    int row = (mouseY - TOP - 2 + matchBar.scroll()) / MATCH_HEIGHT;
    if (mouseX > matchLeft && mouseX < textRight && mouseY > TOP + 2 && mouseY < bottom - 1 && row < matches.size()) graphics.setTooltipForNextFrame(Component.literal(StructureFacts.shorten(matches.get(row).toString())), mouseX, mouseY);
  }
}
