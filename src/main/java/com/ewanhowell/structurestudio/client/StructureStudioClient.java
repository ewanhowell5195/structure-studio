package com.ewanhowell.structurestudio.client;

import com.ewanhowell.structurestudio.StructureStudioGenerator;
import com.ewanhowell.structurestudio.StudioWorldPayload;
import com.ewanhowell.structurestudio.loot.ClientLootState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
//? if >=1.21.5 {
import net.minecraft.client.renderer.blockentity.BlockEntityWithBoundingBoxRenderer;
//?} else {
/*import net.minecraft.client.renderer.blockentity.StructureBlockRenderer;
*///?}
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityWithBoundingBoxRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundSetStructureBlockPacket;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class StructureStudioClient {
  public static void loggingOut() {
    StudioWorldPayload.clientInStudioWorld = false;
    ClientLootState.reset();
    ClientTracking.reset();
    SaveFolderScreen.reset();
    ResizeHandles.reset();
    EntityHandles.reset();
    Gizmos.reset();
    StructureVoids.reset();
    Markers.reset();
  }

  public static void tick() {
    ResizeHandles.tick();
    EntityHandles.tick();
    Markers.tick();
    ClientTracking.tick();
  }

  public static boolean click(boolean attack, boolean use) {
    if (!ResizeHandles.dragging() && EntityHandles.input(attack, use)) return true;
    return ResizeHandles.input(attack, use);
  }

  public static void afterBlockEntities() {
    ResizeHandles.frameDone();
    StructureVoids.frameDone();
  }

  public static void afterLevel(Camera camera, Matrix4f modelView) {
    EntityHandles.update(camera);
    Gizmos.endFrame(ResizeHandles.dragging() || EntityHandles.dragging());
    Gizmos.draw(camera, modelView);
  }

  public static boolean isStudioWorld(WorldCreationContext settings) {
    return settings.selectedDimensions().overworld() instanceof StructureStudioGenerator;
  }

  static void sendStructure(StructureBlockEntity structure, StructureBlockEntity.UpdateType type, boolean ignoreEntities, boolean showAir) {
    //? if >=1.21.5 {
    Minecraft.getInstance().getConnection().send(new ServerboundSetStructureBlockPacket(structure.getBlockPos(), type, structure.getMode(), structure.getStructureName(), structure.getStructurePos(), structure.getStructureSize(), structure.getMirror(), structure.getRotation(), structure.getMetaData(), ignoreEntities, structure.isStrict(), showAir, structure.getShowBoundingBox(), structure.getIntegrity(), structure.getSeed()));
    //?} else {
    /*Minecraft.getInstance().getConnection().send(new ServerboundSetStructureBlockPacket(structure.getBlockPos(), type, structure.getMode(), structure.getStructureName(), structure.getStructurePos(), structure.getStructureSize(), structure.getMirror(), structure.getRotation(), structure.getMetaData(), ignoreEntities, showAir, structure.getShowBoundingBox(), structure.getIntegrity(), structure.getSeed()));
    *///?}
  }

  private static void track(StructureBlockEntity blockEntity) {
    Minecraft client = Minecraft.getInstance();
    StructureVoids.record(blockEntity);
    if (client.player != null && client.player.canUseGameMasterBlocks()) ResizeHandles.render(blockEntity);
  }

  private static String label(StructureBlockEntity blockEntity) {
    return StudioWorldPayload.clientInStudioWorld && blockEntity.hasStructureName() ? blockEntity.getStructureName() : null;
  }

  private static int labelBackground() {
    return (int) (Minecraft.getInstance().options.getBackgroundOpacity(0.25F) * 255F) << 24;
  }

  private static int labelColor(BlockPos pos) {
    return ClientTracking.isUnsaved(pos) ? 0xFF5555 : 0xFFFFFF;
  }

  //? if >=1.21.9 {
  public static class LabelledStructureBlockRenderer extends BlockEntityWithBoundingBoxRenderer<StructureBlockEntity> {
    public LabelledStructureBlockRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public BlockEntityWithBoundingBoxRenderState createRenderState() {
      return new LabelState();
    }

    @Override
    public void extractRenderState(StructureBlockEntity blockEntity, BlockEntityWithBoundingBoxRenderState state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
      super.extractRenderState(blockEntity, state, partialTick, cameraPos, crumbling);
      track(blockEntity);
      LabelState label = (LabelState) state;
      label.name = label(blockEntity);
      label.color = labelColor(blockEntity.getBlockPos());
    }

    @Override
    public void submit(BlockEntityWithBoundingBoxRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
      super.submit(state, poseStack, collector, camera);
      LabelState label = (LabelState) state;
      if (label.name == null) return;
      FormattedCharSequence text = FormattedCharSequence.forward(label.name, Style.EMPTY);
      float x = -Minecraft.getInstance().font.width(text) / 2F;
      poseStack.pushPose();
      poseStack.translate(0.5, 1.5, 0.5);
      poseStack.rotate(camera.orientation);
      poseStack.scale(0.025F, -0.025F, 0.025F);
      collector.submitText(poseStack, x, 0, text, false, Font.DisplayMode.SEE_THROUGH, LightCoordsUtil.FULL_BRIGHT, 0x20000000 | label.color, labelBackground(), 0);
      collector.submitText(poseStack, x, 0, text, false, Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT, 0xFF000000 | label.color, 0, 0);
      poseStack.popPose();
    }

    private static class LabelState extends BlockEntityWithBoundingBoxRenderState {
      private String name;
      private int color;
    }
  }
  //?} else if >=1.21.5 {
  /*public static class LabelledStructureBlockRenderer extends BlockEntityWithBoundingBoxRenderer<StructureBlockEntity> {
    public LabelledStructureBlockRenderer(BlockEntityRendererProvider.Context context) {
      super(context);
    }

    @Override
    public void render(StructureBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay, Vec3 cameraPos) {
      super.render(blockEntity, partialTick, poseStack, bufferSource, packedLight, packedOverlay, cameraPos);
      renderLabel(blockEntity, poseStack, bufferSource);
    }
  }
  *///?} else {
  /*public static class LabelledStructureBlockRenderer extends StructureBlockRenderer {
    public LabelledStructureBlockRenderer(BlockEntityRendererProvider.Context context) {
      super(context);
    }

    @Override
    public void render(StructureBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
      super.render(blockEntity, partialTick, poseStack, bufferSource, packedLight, packedOverlay);
      renderLabel(blockEntity, poseStack, bufferSource);
    }
  }
  *///?}

  //? if <1.21.9 {
  /*private static void renderLabel(StructureBlockEntity blockEntity, PoseStack poseStack, MultiBufferSource bufferSource) {
    track(blockEntity);
    String name = label(blockEntity);
    if (name == null) return;
    Minecraft minecraft = Minecraft.getInstance();
    poseStack.pushPose();
    poseStack.translate(0.5, 1.5, 0.5);
    poseStack.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
    poseStack.scale(0.025F, -0.025F, 0.025F);
    Matrix4f matrix = poseStack.last().pose();
    Font font = minecraft.font;
    float x = -font.width(name) / 2F;
    int color = labelColor(blockEntity.getBlockPos());
    font.drawInBatch(name, x, 0, 0x20000000 | color, false, matrix, bufferSource, Font.DisplayMode.SEE_THROUGH, labelBackground(), LightCoordsUtil.FULL_BRIGHT);
    font.drawInBatch(name, x, 0, 0xFF000000 | color, false, matrix, bufferSource, Font.DisplayMode.NORMAL, 0, LightCoordsUtil.FULL_BRIGHT);
    poseStack.popPose();
  }
  *///?}
}
