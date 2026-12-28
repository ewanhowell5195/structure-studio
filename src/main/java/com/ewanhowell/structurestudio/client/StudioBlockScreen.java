package com.ewanhowell.structurestudio.client;

import com.ewanhowell.structurestudio.StructureStudioGenerator;
import com.ewanhowell.structurestudio.StudioWorldPayload;
import com.ewanhowell.structurestudio.mixin.StructureBlockEntityAccessor;
import com.ewanhowell.structurestudio.tracking.TrackingPayloads;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.properties.StructureMode;

public class StudioBlockScreen extends Screen {
  private static final int WIDTH = 220;
  private static final int HEIGHT = 96;

  private final StructureBlockEntity structure;
  private final String name;
  private final String folder;
  private boolean showAir;
  private Button saveButton;
  private Button discardButton;
  private int left;
  private int top;

  public StudioBlockScreen(StructureBlockEntity structure) {
    super(Component.translatable(Blocks.STRUCTURE_BLOCK.getDescriptionId()));
    this.structure = structure;
    String id = structure.getStructureName();
    int cut = Math.max(id.lastIndexOf('/'), id.indexOf(':')) + 1;
    name = id.substring(cut);
    folder = id.substring(0, cut);
    showAir = structure.getShowAir();
  }

  public static boolean handles(StructureBlockEntity structure) {
    return StudioWorldPayload.clientInStudioWorld && structure.getMode() == StructureMode.SAVE && StructureStudioGenerator.AUTHOR.equals(((StructureBlockEntityAccessor) structure).structureStudio$author());
  }

  @Override
  protected void init() {
    left = (width - WIDTH) / 2;
    top = (height - HEIGHT) / 2;
    FlatCheckbox air = new FlatCheckbox(left + 8, top + 45, WIDTH - 16, Component.translatable("structure_studio.structure.show_air"), selected -> showAir = selected);
    air.setSelected(showAir);
    addRenderableWidget(air);
    int buttonWidth = (WIDTH - 24) / 3;
    int buttonY = top + HEIGHT - 30;
    saveButton = addRenderableWidget(Button.builder(Component.translatable("structure_studio.structure.save"), button -> save()).bounds(left + 8, buttonY, buttonWidth, 20).tooltip(Tooltip.create(SaveFolderScreen.destination())).build());
    discardButton = addRenderableWidget(Button.builder(Component.translatable("structure_studio.structure.discard"), button -> confirmDiscard()).bounds(left + 12 + buttonWidth, buttonY, buttonWidth, 20).build());
    addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).bounds(left + WIDTH - 8 - buttonWidth, buttonY, buttonWidth, 20).build());
    updateButtons();
  }

  @Override
  public void tick() {
    super.tick();
    updateButtons();
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  public void onClose() {
    if (showAir != structure.getShowAir()) send(StructureBlockEntity.UpdateType.UPDATE_DATA);
    super.onClose();
  }

  private boolean unsaved() {
    return ClientTracking.isUnsaved(structure.getBlockPos());
  }

  private void updateButtons() {
    boolean unsaved = unsaved();
    saveButton.active = unsaved;
    discardButton.active = unsaved;
  }

  private void save() {
    send(StructureBlockEntity.UpdateType.SAVE_AREA);
    minecraft.gui.setScreen(null);
  }

  private void confirmDiscard() {
    minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
      if (!confirmed) {
        minecraft.gui.setScreen(this);
        return;
      }
      ClientPlatform.sendToServer(new TrackingPayloads.Discard(structure.getBlockPos()));
      minecraft.gui.setScreen(null);
    }, Component.translatable("structure_studio.structure.discard_title", name), Component.translatable("structure_studio.structure.discard_message"), Component.translatable("structure_studio.structure.discard"), CommonComponents.GUI_CANCEL));
  }

  private void send(StructureBlockEntity.UpdateType type) {
    StructureStudioClient.sendStructure(structure, type, false, showAir);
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
    Widgets.window(graphics, left, top, left + WIDTH, top + HEIGHT);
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
    int room = WIDTH - 16;
    graphics.text(font, Widgets.fitted(font, name, room), left + 8, top + 8, 0xFF404040, false);
    graphics.text(font, Widgets.fitted(font, folder, room), left + 8, top + 19, 0xFF7A7A7A, false);
    boolean unsaved = unsaved();
    Component status = Component.translatable(unsaved ? "structure_studio.structure.unsaved" : "structure_studio.structure.saved");
    int colour = unsaved ? 0xFFAA2A2A : 0xFF2A7A2A;
    graphics.fill(left + 8, top + 33, left + 12, top + 37, colour);
    graphics.text(font, status, left + 15, top + 31, colour, false);
  }
}
