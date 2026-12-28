package com.ewanhowell.structurestudio.client;

import com.ewanhowell.structurestudio.StructureStudio;
//? if >=26.2 {
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
//?}
//? if >=26.4 {
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
//?}
//? if >=1.21.5 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?}
//? if >=26.3 {
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.RenderPass;
//?}
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
//? if <26.2 {
/*import com.mojang.blaze3d.vertex.VertexFormat;
*///?}
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
//? if >=26.4 {
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
//?}
//? if <26.2 {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
//? if >=1.21.5 {
import net.minecraft.client.renderer.pipeline.RenderPipelines;
//?}
//? if >=26.4 {
import net.minecraft.client.renderer.pipeline.variant.LineRenderPipelineVariant;
//?}
//? if >=26.2 {
import net.minecraft.client.renderer.StagedVertexBuffer;
//?}
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else {
/*import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
*///?}
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
//? if >=26.3 {
import java.util.Optional;
//?}
//? if <1.21.11 || >=26.3 {
import java.util.OptionalDouble;
//?}

final class Gizmos {
  static final double TIP = 0.3;
  static final double TIP_SIZE = 0.05;
  static final double ACTIVE_TIP_SIZE = 0.08;
  static final double PICK_SIZE = 0.15;
  static final double NUB_SIZE = 0.06;
  static final double HOVER_SIZE = 0.25;
  static final double POINTER_LENGTH = 0.42;
  static final double CONE_LENGTH = 0.14;
  static final double CONE_RADIUS = 0.05;
  static final double ACTIVE_CONE_RADIUS = 0.07;
  private static final int CONE_SEGMENTS = 16;
  private static final int RING_SEGMENTS = 48;
  static final double REACH = 24;
  static final double NEAR = 5;

  //? if >=26.4 {
  private static final RenderType LINES = RenderType.create("structure_studio_gizmo_lines", RenderSetup.nonOitBuilder(RenderPipelines.lines(new RenderPipelines.LinesParameters(LineRenderPipelineVariant.SOLID, null))).createRenderSetup());
  private static final RenderType TRIANGLES = RenderType.create("structure_studio_gizmo_triangles", RenderSetup.nonOitBuilder(trianglesPipeline()).createRenderSetup());
  private static final StagedVertexBuffer BUFFER = new StagedVertexBuffer(() -> "Structure Studio gizmos", 1536);
  //?} else if >=26.3 {
  /*private static final RenderType LINES = RenderType.create("structure_studio_gizmo_lines", RenderSetup.builder(RenderPipelines.LINES_TRANSLUCENT).createRenderSetup());
  private static final RenderType TRIANGLES = RenderType.create("structure_studio_gizmo_triangles", RenderSetup.builder(pipeline("gizmo_triangles", RenderPipelines.DEBUG_FILLED_SNIPPET, PrimitiveTopology.TRIANGLES)).createRenderSetup());
  private static final StagedVertexBuffer BUFFER = new StagedVertexBuffer(() -> "Structure Studio gizmos", 1536);
  *///?} else if >=26.2 {
  /*private static final RenderType LINES = RenderType.create("structure_studio_gizmo_lines", RenderSetup.builder(pipeline("gizmo_lines", RenderPipelines.LINES_SNIPPET, PrimitiveTopology.LINES)).createRenderSetup());
  private static final RenderType TRIANGLES = RenderType.create("structure_studio_gizmo_triangles", RenderSetup.builder(pipeline("gizmo_triangles", RenderPipelines.DEBUG_FILLED_SNIPPET, PrimitiveTopology.TRIANGLES)).createRenderSetup());
  private static final StagedVertexBuffer BUFFER = new StagedVertexBuffer(() -> "Structure Studio gizmos", 1536);
  *///?} else if >=1.21.11 {
  /*private static final RenderType LINES = RenderType.create("structure_studio_gizmo_lines", RenderSetup.builder(pipeline("gizmo_lines", RenderPipelines.LINES_SNIPPET, VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)).bufferSize(1536).createRenderSetup());
  private static final RenderType TRIANGLES = RenderType.create("structure_studio_gizmo_triangles", RenderSetup.builder(pipeline("gizmo_triangles", RenderPipelines.DEBUG_FILLED_SNIPPET, VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR)).bufferSize(1536).createRenderSetup());
  *///?} else if >=1.21.5 {
  /*private static final RenderType LINES = RenderType.create("structure_studio_gizmo_lines", 1536, false, false, pipeline("gizmo_lines", RenderPipelines.LINES_SNIPPET, VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL), RenderType.CompositeState.builder()
    .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.empty()))
    .createCompositeState(false));
  private static final RenderType TRIANGLES = RenderType.create("structure_studio_gizmo_triangles", 1536, false, false, pipeline("gizmo_triangles", RenderPipelines.DEBUG_FILLED_SNIPPET, VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR), RenderType.CompositeState.builder().createCompositeState(false));
  *///?} else {
  /*private static final RenderType LINES = RenderType.create("structure_studio_gizmo_lines", DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 1536, RenderType.CompositeState.builder()
    .setShaderState(RenderStateShard.RENDERTYPE_LINES_SHADER)
    .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.empty()))
    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
    .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
    .setCullState(RenderStateShard.NO_CULL)
    .createCompositeState(false));
  private static final RenderType TRIANGLES = RenderType.create("structure_studio_gizmo_triangles", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES, 1536, RenderType.CompositeState.builder()
    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
    .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
    .setCullState(RenderStateShard.NO_CULL)
    .createCompositeState(false));
  *///?}

  private record Line(Vec3 from, Vec3 to, float[] color) {}

  private record Cone(Vec3 base, Vec3 direction, double radius, float[] color) {}

  private record Box(Vec3 center, double half, float[] color) {}

  private static final List<Line> LINE_QUEUE = new ArrayList<>();
  private static final List<Box> BOX_QUEUE = new ArrayList<>();
  private static final List<Cone> CONE_QUEUE = new ArrayList<>();

  private static Object selected;
  private static boolean open;
  private static Object candidate;
  private static double candidateAngle = Double.MAX_VALUE;
  private static boolean selectedHit;

  private Gizmos() {}

  static boolean held(boolean attack) {
    Options options = Minecraft.getInstance().options;
    return attack ? options.keyAttack.isDown() : options.keyUse.isDown();
  }

  static Vec3 unit(Direction.Axis axis, boolean positive) {
    double sign = positive ? 1 : -1;
    return new Vec3(axis == Direction.Axis.X ? sign : 0, axis == Direction.Axis.Y ? sign : 0, axis == Direction.Axis.Z ? sign : 0);
  }

  static Object selected() {
    return selected;
  }

  static boolean selected(Object key) {
    return key.equals(selected);
  }

  static boolean open(Object key) {
    return open && key.equals(selected);
  }

  static void offer(Object key, Vec3 point, Vec3 eye, Vec3 look) {
    if (point.distanceToSqr(eye) > NEAR * NEAR) return;
    double angle = Math.acos(Math.clamp(point.subtract(eye).normalize().dot(look), -1, 1));
    if (angle < candidateAngle) {
      candidateAngle = angle;
      candidate = key;
    }
  }

  static void hit(Object key) {
    if (key.equals(selected)) selectedHit = true;
  }

  static void endFrame(boolean dragging) {
    if (!dragging) {
      if (selectedHit) open = true;
      else {
        open = false;
        selected = candidate;
      }
    }
    candidate = null;
    candidateAngle = Double.MAX_VALUE;
    selectedHit = false;
  }

  static Vec3 look(Camera camera) {
    return new Vec3(camera.forwardVector());
  }

  static double closestParam(Vec3 origin, Vec3 direction, Vec3 eye, Vec3 look) {
    Vec3 w = origin.subtract(eye);
    double b = direction.dot(look);
    double denominator = 1 - b * b;
    if (denominator < 1.0E-4) return Double.NaN;
    return (b * look.dot(w) - direction.dot(w)) / denominator;
  }

  static double hitDistance(AABB box, Vec3 eye, Vec3 reach) {
    if (box.contains(eye)) return 0;
    return box.clip(eye, reach).map(hit -> hit.distanceTo(eye)).orElse(Double.MAX_VALUE);
  }

  static double rayDistance(Vec3 point, Vec3 eye, Vec3 look) {
    Vec3 offset = point.subtract(eye);
    double along = offset.dot(look);
    if (along <= 0) return Double.MAX_VALUE;
    return offset.subtract(look.scale(along)).length();
  }

  static float[] color(Direction.Axis axis, boolean active) {
    float low = active ? 0.55F : 0.35F;
    float high = active ? 1 : 0.85F;
    return new float[] {axis == Direction.Axis.X ? high : low, axis == Direction.Axis.Y ? high : low, axis == Direction.Axis.Z ? high : low, 1};
  }

  static void arrow(Vec3 from, Direction.Axis axis, boolean positive, boolean active) {
    Vec3 direction = unit(axis, positive);
    double half = active ? ACTIVE_TIP_SIZE : TIP_SIZE;
    float[] color = color(axis, active);
    Vec3 tip = from.add(direction.scale(TIP));
    LINE_QUEUE.add(new Line(from, from.add(direction.scale(TIP - half)), color));
    BOX_QUEUE.add(new Box(tip, half, color));
  }

  static void pointer(Vec3 from, Direction.Axis axis, boolean active) {
    Vec3 direction = unit(axis, true);
    float[] color = color(axis, active);
    Vec3 base = from.add(direction.scale(POINTER_LENGTH - CONE_LENGTH));
    LINE_QUEUE.add(new Line(from, base, color));
    CONE_QUEUE.add(new Cone(base, direction, active ? ACTIVE_CONE_RADIUS : CONE_RADIUS, color));
  }

  static void ring(Vec3 center, double radius, boolean active) {
    float[] color = active ? new float[] {1, 0.9F, 0.3F, 1} : new float[] {0.85F, 0.7F, 0.2F, 1};
    for (int i = 0; i < RING_SEGMENTS; i++) {
      double a0 = Math.PI * 2 * i / RING_SEGMENTS;
      double a1 = Math.PI * 2 * (i + 1) / RING_SEGMENTS;
      LINE_QUEUE.add(new Line(center.add(Math.cos(a0) * radius, 0, Math.sin(a0) * radius), center.add(Math.cos(a1) * radius, 0, Math.sin(a1) * radius), color));
    }
  }

  static void nub(Vec3 at) {
    BOX_QUEUE.add(new Box(at, NUB_SIZE, new float[] {0.9F, 0.9F, 0.9F, 0.5F}));
  }

  static void draw(Camera view, Matrix4f modelView) {
    if (LINE_QUEUE.isEmpty() && BOX_QUEUE.isEmpty() && CONE_QUEUE.isEmpty()) return;
    //? if >=26.2 {
    RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(Minecraft.getInstance().gameRenderer.mainRenderTarget().getDepthTexture(), 0.0);
    //?} else if >=1.21.5 {
    /*RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(Minecraft.getInstance().getMainRenderTarget().getDepthTexture(), 1.0);
    *///?} else if >=1.21.2 {
    /*RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT);
    *///?} else {
    /*RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    *///?}
    Vec3 camera = view.position();
    PoseStack poseStack = new PoseStack();
    poseStack.mulPose(modelView);
    poseStack.translate(-camera.x, -camera.y, -camera.z);
    PoseStack.Pose pose = poseStack.last();
    //? if >=26.2 {
    StagedVertexBuffer.Draw lineDraw = BUFFER.appendDraw(LINES.format(), LINES.primitiveTopology());
    VertexConsumer lines = BUFFER.getVertexBuilder(lineDraw);
    //?} else {
    /*MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
    VertexConsumer lines = buffers.getBuffer(LINES);
    *///?}
    for (Line line : LINE_QUEUE) {
      Vec3 d = line.to().subtract(line.from()).normalize();
      lineVertex(lines, pose, line.from(), d, line.color());
      lineVertex(lines, pose, line.to(), d, line.color());
    }
    //? if >=26.2 {
    StagedVertexBuffer.Draw triangleDraw = BUFFER.appendDraw(TRIANGLES.format(), TRIANGLES.primitiveTopology());
    VertexConsumer triangles = BUFFER.getVertexBuilder(triangleDraw);
    //?} else {
    /*buffers.endBatch(LINES);
    VertexConsumer triangles = buffers.getBuffer(TRIANGLES);
    *///?}
    for (Box box : BOX_QUEUE) box(triangles, pose, box);
    for (Cone cone : CONE_QUEUE) cone(triangles, pose, cone);
    //? if >=26.3 {
    BUFFER.upload();
    RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
    //? if >=26.4 {
    try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Structure Studio gizmos", RenderPassLayouts.COLOR_DEPTH, target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
    //?} else {
    /*try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Structure Studio gizmos", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
    *///?}
      drawStaged(LINES, lineDraw, pass);
      drawStaged(TRIANGLES, triangleDraw, pass);
    }
    BUFFER.endFrame();
    //?} else if >=26.2 {
    /*BUFFER.upload();
    drawStaged(LINES, lineDraw);
    drawStaged(TRIANGLES, triangleDraw);
    BUFFER.endFrame();
    *///?} else {
    /*buffers.endBatch(TRIANGLES);
    *///?}
    LINE_QUEUE.clear();
    BOX_QUEUE.clear();
    CONE_QUEUE.clear();
  }

  //? if >=26.3 {
  private static void drawStaged(RenderType type, StagedVertexBuffer.Draw draw, RenderPass pass) {
    StagedVertexBuffer.ExecuteInfo info = BUFFER.getExecuteInfo(draw);
    if (info != null) type.prepare().drawFromBuffer(info, pass);
  }
  //?} else if >=26.2 {
  /*private static void drawStaged(RenderType type, StagedVertexBuffer.Draw draw) {
    StagedVertexBuffer.ExecuteInfo info = BUFFER.getExecuteInfo(draw);
    if (info != null) type.prepare().drawFromBuffer(info);
  }
  *///?}

  //? if >=26.4 {
  private static RenderPipeline trianglesPipeline() {
    return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
      .withLocation(StructureStudio.id("pipeline/gizmo_triangles"))
      .withBindGroupLayout(BindGroupLayouts.PROJECTION)
      .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
      .withVertexShader("core/position_color")
      .withFragmentShader("core/position_color")
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
      .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
      .withCull(false)
      .build();
  }
  //?} else if >=26.2 {
  /*private static RenderPipeline pipeline(String name, RenderPipeline.Snippet snippet, PrimitiveTopology topology) {
    return RenderPipeline.builder(snippet).withLocation(StructureStudio.id("pipeline/" + name)).withPrimitiveTopology(topology).withCull(false).build();
  }
  *///?} else if >=1.21.5 {
  /*private static RenderPipeline pipeline(String name, RenderPipeline.Snippet snippet, VertexFormat.Mode mode, VertexFormat format) {
    return RenderPipeline.builder(snippet).withLocation(StructureStudio.id("pipeline/" + name)).withVertexFormat(format, mode).withCull(false).build();
  }
  *///?}

  private static void lineVertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 at, Vec3 normal, float[] color) {
    VertexConsumer vertex = consumer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(color[0], color[1], color[2], color[3]).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    //? if >=1.21.11 {
    vertex.setLineWidth(Minecraft.getInstance().getWindow().getAppropriateLineWidth());
    //?}
  }

  private static void box(VertexConsumer consumer, PoseStack.Pose pose, Box box) {
    Vec3 c = box.center();
    double h = box.half();
    float[] color = box.color();
    Vec3 a = new Vec3(c.x - h, c.y - h, c.z - h);
    Vec3 b = new Vec3(c.x + h, c.y - h, c.z - h);
    Vec3 d = new Vec3(c.x - h, c.y - h, c.z + h);
    Vec3 e = new Vec3(c.x + h, c.y - h, c.z + h);
    Vec3 f = new Vec3(c.x - h, c.y + h, c.z - h);
    Vec3 g = new Vec3(c.x + h, c.y + h, c.z - h);
    Vec3 i = new Vec3(c.x - h, c.y + h, c.z + h);
    Vec3 j = new Vec3(c.x + h, c.y + h, c.z + h);
    quad(consumer, pose, a, b, e, d, color);
    quad(consumer, pose, f, g, j, i, color);
    quad(consumer, pose, a, b, g, f, color);
    quad(consumer, pose, d, e, j, i, color);
    quad(consumer, pose, a, d, i, f, color);
    quad(consumer, pose, b, e, j, g, color);
  }

  private static void quad(VertexConsumer consumer, PoseStack.Pose pose, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float[] color) {
    vertex(consumer, pose, p0, color);
    vertex(consumer, pose, p1, color);
    vertex(consumer, pose, p2, color);
    vertex(consumer, pose, p0, color);
    vertex(consumer, pose, p2, color);
    vertex(consumer, pose, p3, color);
  }

  private static void cone(VertexConsumer consumer, PoseStack.Pose pose, Cone cone) {
    Vec3 axis = cone.direction();
    Vec3 u = Math.abs(axis.y) > 0.9 ? new Vec3(1, 0, 0) : axis.cross(new Vec3(0, 1, 0)).normalize();
    Vec3 v = axis.cross(u);
    Vec3 base = cone.base();
    Vec3 tip = base.add(axis.scale(CONE_LENGTH));
    float[] c = cone.color();
    for (int i = 0; i < CONE_SEGMENTS; i++) {
      double a0 = Math.PI * 2 * i / CONE_SEGMENTS;
      double a1 = Math.PI * 2 * (i + 1) / CONE_SEGMENTS;
      Vec3 p0 = base.add(u.scale(Math.cos(a0) * cone.radius())).add(v.scale(Math.sin(a0) * cone.radius()));
      Vec3 p1 = base.add(u.scale(Math.cos(a1) * cone.radius())).add(v.scale(Math.sin(a1) * cone.radius()));
      vertex(consumer, pose, p0, c);
      vertex(consumer, pose, p1, c);
      vertex(consumer, pose, tip, c);
      vertex(consumer, pose, base, c);
      vertex(consumer, pose, p1, c);
      vertex(consumer, pose, p0, c);
    }
  }

  private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 at, float[] color) {
    consumer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(color[0], color[1], color[2], color[3]);
  }

  static void reset() {
    LINE_QUEUE.clear();
    BOX_QUEUE.clear();
    CONE_QUEUE.clear();
    selected = null;
    open = false;
    candidate = null;
    candidateAngle = Double.MAX_VALUE;
    selectedHit = false;
  }
}
