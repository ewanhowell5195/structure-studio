package com.ewanhowell.structurestudio.client;

import com.ewanhowell.structurestudio.StructureStudioGenerator;
import com.ewanhowell.structurestudio.filter.StructureCatalog;
import com.ewanhowell.structurestudio.filter.StructureFilter;
import com.ewanhowell.structurestudio.folder.SaveFolder;
import com.ewanhowell.structurestudio.folder.SaveFolderPayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class SaveFolderScreen extends Screen {
  private interface Picked {
    void accept(String path, boolean copy, StructureFilter filter);
  }

  private static final int WIDTH = 310;
  private static final int BROWSE_WIDTH = 60;
  private static final int WHITE = 0xFFFFFFFF;
  private static final int GREY = 0xFFA0A0A0;
  private static final int GREEN = 0xFF55FF55;
  private static final int RED = 0xFFFF5555;

  private static String activeName = "";

  private final Screen parent;
  private final String current;
  private final List<String> worldSaves;
  private final WorldCreationContext newWorld;
  private final Picked picked;
  private String path;
  private EditBox field;
  private Button browse;
  private Button done;
  private Component status;
  private Component detail;
  private int statusColour;
  private StructureFilter filter;
  private CompletableFuture<StructureCatalog> reading;
  private SaveFolder.Folder readFolder;
  private Component structures = Component.empty();

  private SaveFolderScreen(Component title, Screen parent, String current, List<String> worldSaves, WorldCreationContext newWorld, StructureFilter filter, Picked picked) {
    super(title);
    this.parent = parent;
    this.current = current;
    this.worldSaves = worldSaves;
    this.newWorld = newWorld;
    this.filter = filter;
    this.picked = picked;
    path = current;
  }

  public static Screen forNewWorld(CreateWorldScreen parent, WorldCreationContext settings) {
    if (!(settings.selectedDimensions().overworld() instanceof StructureStudioGenerator generator)) throw new IllegalStateException("not a Structure Studio world");
    return new SaveFolderScreen(Component.translatable("structure_studio.customize.title"), parent, generator.saveFolder(), List.of(), settings, generator.filter(), (path, copy, filter) -> parent.getUiState().updateDimensions((registries, dimensions) -> dimensions.replaceOverworldGenerator(registries, generator.with(path, filter))));
  }

  public static void open(SaveFolderPayloads.Open payload) {
    Minecraft.getInstance().gui.setScreen(new SaveFolderScreen(Component.translatable("structure_studio.folder.title"), null, payload.path(), payload.worldSaves(), null, StructureFilter.NONE, (path, copy, filter) -> ClientPlatform.sendToServer(new SaveFolderPayloads.Pick(path, copy))));
  }

  public static void named(SaveFolderPayloads.Name payload) {
    activeName = payload.name();
  }

  public static void reset() {
    activeName = "";
  }

  public static Component destination() {
    return activeName.isEmpty() ? Component.translatable("structure_studio.structure.saves_to_world") : Component.translatable("structure_studio.structure.saves_to", activeName);
  }

  @Override
  protected void init() {
    int left = (width - WIDTH) / 2;
    field = new EditBox(font, left, 70, WIDTH - BROWSE_WIDTH - 4, 20, Component.translatable("structure_studio.folder.label"));
    field.setMaxLength(4096);
    field.setHint(Component.translatable("structure_studio.folder.hint").withStyle(ChatFormatting.DARK_GRAY));
    field.setValue(path);
    field.setResponder(this::typed);
    addRenderableWidget(field);
    browse = addRenderableWidget(Button.builder(Component.translatable("structure_studio.folder.browse"), button -> browse()).bounds(left + WIDTH - BROWSE_WIDTH, 70, BROWSE_WIDTH, 20).build());
    done = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> finish()).bounds(width / 2 - 154, height - 26, 150, 20).build());
    addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose()).bounds(width / 2 + 4, height - 26, 150, 20).build());
    if (newWorld != null) addRenderableWidget(Button.builder(Component.translatable("structure_studio.customize.filter"), button -> minecraft.gui.setScreen(new FilterScreen(this, CommonComponents.GUI_DONE, filter, this::catalog, picked -> {
      filter = picked;
      minecraft.gui.setScreen(this);
    }))).bounds(left + WIDTH - BROWSE_WIDTH, 142, BROWSE_WIDTH, 20).build());
    typed(path);
  }

  private void read(SaveFolder.Folder folder) {
    if (newWorld == null || reading != null && Objects.equals(folder, readFolder)) return;
    readFolder = folder;
    reading = WorldStructures.read(newWorld, folder);
  }

  private StructureCatalog catalog() {
    return reading.isDone() ? reading.join() : null;
  }

  @Override
  public void tick() {
    if (newWorld == null) return;
    StructureCatalog catalog = catalog();
    if (catalog == null) structures = Component.translatable("structure_studio.filter.reading");
    else if (filter.isEmpty()) structures = Component.translatable("structure_studio.customize.all", catalog.size());
    else structures = Component.translatable("structure_studio.customize.some", catalog.matching(filter).size(), catalog.size());
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  public void onClose() {
    minecraft.gui.setScreen(parent);
  }

  private void typed(String text) {
    path = text;
    if (text.isBlank()) {
      describe(Component.translatable("structure_studio.folder.world"), GREY, Component.translatable("structure_studio.folder.world_detail"));
      done.active = true;
      read(null);
      return;
    }
    Optional<SaveFolder.Folder> found = SaveFolder.find(text);
    done.active = found.isPresent();
    if (found.isEmpty()) {
      describe(Component.translatable("structure_studio.folder.invalid"), RED, Component.translatable("structure_studio.folder.invalid_detail"));
      return;
    }
    SaveFolder.Folder folder = found.get();
    read(folder);
    int structures = folder.structures().size();
    Component count = structures == 0 ? Component.translatable("structure_studio.folder.none") : structures == 1 ? Component.translatable("structure_studio.folder.one") : Component.translatable("structure_studio.folder.many", structures);
    describe(Component.translatable(folder.mod() ? "structure_studio.folder.mod" : "structure_studio.folder.datapack", count), GREEN, Component.translatable("structure_studio.structure.saves_to", (folder.mod() ? "src/" + folder.path().getName(folder.path().getNameCount() - 2) + "/resources/" : "") + "data/<namespace>/structure"));
  }

  private void describe(Component status, int colour, Component detail) {
    this.status = status;
    this.detail = detail;
    statusColour = colour;
  }

  private void browse() {
    browse.active = false;
    FolderPicker.pick(title.getString(), chosen -> {
      browse.active = true;
      if (chosen != null) field.setValue(chosen);
    }, () -> {
      browse.active = true;
      describe(Component.translatable("structure_studio.folder.picker_failed"), RED, Component.empty());
    });
  }

  private void finish() {
    String chosen = path.isBlank() ? "" : SaveFolder.find(path).map(folder -> folder.path().toString()).orElseThrow(() -> new IllegalStateException(path + " is no longer a datapack or mod"));
    if (newWorld == null && chosen.equals(current)) {
      onClose();
      return;
    }
    if (chosen.isEmpty() || worldSaves.isEmpty()) finish(chosen, false);
    else askToCopy(chosen, new SaveFolder.Folder(Path.of(chosen)));
  }

  private void finish(String chosen, boolean copy) {
    picked.accept(chosen, copy, filter);
    minecraft.gui.setScreen(parent);
  }

  private void askToCopy(String chosen, SaveFolder.Folder folder) {
    List<ListScreen.Row> rows = new ArrayList<>();
    for (String name : worldSaves) {
      int cut = Math.max(name.lastIndexOf('/'), name.indexOf(':')) + 1;
      boolean replaces = folder.has(Identifier.parse(name));
      rows.add(new ListScreen.Row(Component.literal(name.substring(cut)), Component.literal(name.substring(0, cut)), replaces ? Component.translatable("structure_studio.folder.copy.replaces").withStyle(ChatFormatting.GOLD) : Component.empty(), null));
    }
    Component question = worldSaves.size() == 1 ? Component.translatable("structure_studio.folder.copy.one", folder.name()) : Component.translatable("structure_studio.folder.copy.many", worldSaves.size(), folder.name());
    minecraft.gui.setScreen(new ListScreen(Component.translatable("structure_studio.folder.copy.title"), List.of(question), rows, List.of(), List.of(
      new ListScreen.Action(Component.translatable("structure_studio.folder.copy.confirm"), () -> finish(chosen, true)),
      new ListScreen.Action(Component.translatable("structure_studio.folder.copy.skip"), () -> finish(chosen, false)),
      new ListScreen.Action(CommonComponents.GUI_CANCEL, () -> minecraft.gui.setScreen(this))
    ), true));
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
    super.extractRenderState(graphics);
  //?} else if >=26.1 {
  /*public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    super.extractRenderState(graphics, mouseX, mouseY, partialTick);
  *///?} else {
  /*public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    super.render(graphics, mouseX, mouseY, partialTick);
  *///?}
    int left = (width - WIDTH) / 2;
    graphics.centeredText(font, title, width / 2, 13, WHITE);
    graphics.text(font, field.getMessage(), left, 58, GREY);
    graphics.text(font, status, left, 98, statusColour);
    graphics.text(font, detail, left, 110, GREY);
    if (newWorld == null) return;
    graphics.text(font, Component.translatable("structure_studio.customize.structures"), left, 142, GREY);
    graphics.text(font, structures, left, 154, WHITE);
  }
}
