package com.ewanhowell.structurestudio.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.properties.StructureMode;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

public final class ResizeHandles {
  private static final Direction.Axis[] AXES = Direction.Axis.values();

  private record Handle(BlockPos pos, Direction.Axis axis, boolean positive, int corner) {}

  private record Corner(BlockPos pos, int corner) {}

  private record Drag(Handle handle, boolean attack, BlockPos startOffset, Vec3i startSize, Vec3 origin, double startParam) {}

  private static Handle hovered;
  private static Handle candidate;
  private static double candidateDistance = Double.MAX_VALUE;
  private static Drag drag;

  public static boolean dragging() {
    return drag != null;
  }

  private static boolean shows(StructureBlockEntity blockEntity) {
    Vec3i size = blockEntity.getStructureSize();
    return blockEntity.getMode() == StructureMode.SAVE && blockEntity.getRotation() == Rotation.NONE && blockEntity.getMirror() == Mirror.NONE && size.getX() > 0 && size.getY() > 0 && size.getZ() > 0;
  }

  private static boolean maxSide(int corner, Direction.Axis axis) {
    return (corner >> axis.ordinal() & 1) == 1;
  }

  private static Vec3 corner(BlockPos offset, Vec3i size, int corner) {
    return new Vec3(offset.getX() + (maxSide(corner, Direction.Axis.X) ? size.getX() : 0), offset.getY() + (maxSide(corner, Direction.Axis.Y) ? size.getY() : 0), offset.getZ() + (maxSide(corner, Direction.Axis.Z) ? size.getZ() : 0));
  }

  private static Vec3i withAxis(Vec3i vec, Direction.Axis axis, int value) {
    return new Vec3i(axis == Direction.Axis.X ? value : vec.getX(), axis == Direction.Axis.Y ? value : vec.getY(), axis == Direction.Axis.Z ? value : vec.getZ());
  }

  private static boolean shown(Corner corner) {
    if (drag != null) return open(corner);
    return Gizmos.selected(corner);
  }

  private static boolean open(Corner corner) {
    if (drag != null) return drag.handle().pos().equals(corner.pos()) && drag.handle().corner() == corner.corner();
    return Gizmos.open(corner);
  }

  private static AABB zone(Vec3 point, int corner, boolean open) {
    if (!open) return new AABB(point, point).inflate(Gizmos.HOVER_SIZE);
    double tip = Gizmos.TIP;
    Vec3 far = point.add(maxSide(corner, Direction.Axis.X) ? tip : -tip, maxSide(corner, Direction.Axis.Y) ? tip : -tip, maxSide(corner, Direction.Axis.Z) ? tip : -tip);
    return new AABB(point, far).inflate(Gizmos.HOVER_SIZE);
  }

  private static boolean active(Handle handle) {
    if (drag != null) return drag.handle().equals(handle);
    return handle.equals(hovered);
  }

  public static void render(StructureBlockEntity blockEntity) {
    if (!shows(blockEntity)) return;
    BlockPos pos = blockEntity.getBlockPos();
    if (drag != null && drag.handle().pos().equals(pos)) updateDrag(blockEntity);
    Vec3i size = blockEntity.getStructureSize();
    BlockPos offset = blockEntity.getStructurePos();
    Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
    Vec3 eye = camera.position();
    Vec3 look = Gizmos.look(camera);
    Vec3 reach = eye.add(look.scale(Gizmos.REACH));
    Vec3 origin = Vec3.atLowerCornerOf(pos);
    Vec3 boxMin = origin.add(Vec3.atLowerCornerOf(offset));
    boolean dragging = drag != null && drag.handle().pos().equals(pos);
    if (!dragging && new AABB(boxMin, boxMin.add(Vec3.atLowerCornerOf(size))).distanceToSqr(eye) > Gizmos.NEAR * Gizmos.NEAR) return;
    for (int corner = 0; corner < 8; corner++) {
      Vec3 world = corner(offset, size, corner).add(origin);
      Corner key = new Corner(pos, corner);
      if (drag == null) Gizmos.offer(key, world, eye, look);
      if (!shown(key)) continue;
      boolean open = open(key);
      if (drag == null && Gizmos.hitDistance(zone(world, corner, open), eye, reach) < Double.MAX_VALUE) Gizmos.hit(key);
      if (!open) {
        Gizmos.nub(world);
        continue;
      }
      for (Direction.Axis axis : AXES) {
        if (size.get(axis) > StructureBlockEntity.MAX_SIZE_PER_AXIS) continue;
        boolean positive = maxSide(corner, axis);
        Handle handle = new Handle(pos, axis, positive, corner);
        Gizmos.arrow(world, axis, positive, active(handle));
        if (drag != null) continue;
        Vec3 tip = world.add(Gizmos.unit(axis, positive).scale(Gizmos.TIP));
        double distance = Gizmos.hitDistance(new AABB(tip, tip).inflate(Gizmos.PICK_SIZE), eye, reach);
        if (distance < candidateDistance) {
          candidateDistance = distance;
          candidate = handle;
        }
      }
    }
  }

  private static void updateDrag(StructureBlockEntity blockEntity) {
    Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
    Handle handle = drag.handle();
    Direction.Axis axis = handle.axis();
    double param = Gizmos.closestParam(drag.origin(), Gizmos.unit(axis, handle.positive()), camera.position(), Gizmos.look(camera));
    if (Double.isNaN(param)) return;
    int startSize = drag.startSize().get(axis);
    int value = Math.clamp(startSize + Math.round(param - drag.startParam()), 1, StructureBlockEntity.MAX_SIZE_PER_AXIS);
    BlockPos offset = drag.startOffset();
    if (!handle.positive()) {
      int start = drag.startOffset().get(axis);
      int moved = Math.clamp(start - (value - startSize), -StructureBlockEntity.MAX_OFFSET_PER_AXIS, StructureBlockEntity.MAX_OFFSET_PER_AXIS);
      value = startSize + start - moved;
      offset = BlockPos.ZERO.offset(withAxis(drag.startOffset(), axis, moved));
    }
    Vec3i size = withAxis(drag.startSize(), axis, value);
    if (!size.equals(blockEntity.getStructureSize())) blockEntity.setStructureSize(size);
    if (!offset.equals(blockEntity.getStructurePos())) blockEntity.setStructurePos(offset);
  }

  public static void frameDone() {
    hovered = drag == null ? candidate : null;
    candidate = null;
    candidateDistance = Double.MAX_VALUE;
  }

  public static boolean input(boolean attack, boolean use) {
    Minecraft minecraft = Minecraft.getInstance();
    if (drag != null) return true;
    if (!attack && !use || hovered == null || minecraft.player == null || !minecraft.player.canUseGameMasterBlocks()) return false;
    if (!(minecraft.level.getBlockEntity(hovered.pos()) instanceof StructureBlockEntity blockEntity) || !shows(blockEntity)) return false;
    Vec3i size = blockEntity.getStructureSize();
    BlockPos offset = blockEntity.getStructurePos();
    Vec3 origin = corner(offset, size, hovered.corner()).add(Vec3.atLowerCornerOf(hovered.pos()));
    Camera camera = minecraft.gameRenderer.mainCamera();
    double param = Gizmos.closestParam(origin, Gizmos.unit(hovered.axis(), hovered.positive()), camera.position(), Gizmos.look(camera));
    if (Double.isNaN(param)) return true;
    drag = new Drag(hovered, attack, offset, size, origin, param);
    hovered = null;
    return true;
  }

  public static void tick() {
    if (drag == null) return;
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.level == null || !(minecraft.level.getBlockEntity(drag.handle().pos()) instanceof StructureBlockEntity blockEntity)) {
      drag = null;
      return;
    }
    if (minecraft.gui.screen() != null) {
      cancel(blockEntity);
      return;
    }
    showSize(blockEntity);
    if (!Gizmos.held(drag.attack())) commit(blockEntity);
  }

  private static void showSize(StructureBlockEntity blockEntity) {
    Vec3i size = blockEntity.getStructureSize();
    Direction.Axis axis = drag.handle().axis();
    int change = size.get(axis) - drag.startSize().get(axis);
    String changed = axis.getName().toUpperCase(Locale.ROOT) + " " + (change > 0 ? "+" : "") + change;
    Minecraft.getInstance().gui.hud.setOverlayMessage(Component.literal(size.getX() + " x " + size.getY() + " x " + size.getZ() + " (" + changed + ")"), false);
  }

  private static void cancel(StructureBlockEntity blockEntity) {
    blockEntity.setStructureSize(drag.startSize());
    blockEntity.setStructurePos(drag.startOffset());
    drag = null;
  }

  private static void commit(StructureBlockEntity blockEntity) {
    Vec3i startSize = drag.startSize();
    BlockPos startOffset = drag.startOffset();
    drag = null;
    if (blockEntity.getStructureSize().equals(startSize) && blockEntity.getStructurePos().equals(startOffset)) return;
    StructureStudioClient.sendStructure(blockEntity, StructureBlockEntity.UpdateType.UPDATE_DATA, blockEntity.isIgnoreEntities(), blockEntity.getShowAir());
  }

  public static void reset() {
    drag = null;
    hovered = null;
    candidate = null;
  }
}
