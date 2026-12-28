package com.ewanhowell.structurestudio.client;

import com.ewanhowell.structurestudio.StudioWorldPayload;
import com.ewanhowell.structurestudio.editor.EditorPayloads;
import com.ewanhowell.structurestudio.editor.EntityEditor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
//? if >=1.21.2 {
import net.minecraft.client.player.ClientInput;
//?} else {
/*import net.minecraft.client.player.Input;
*///?}
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
//? if >=1.21.2 {
import net.minecraft.world.entity.player.Input;
//?}
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

public final class EntityHandles {
  private static final double STEP = 1.0 / 16;
  private static final double GROUND_SNAP = 0.4;
  private static final float ANGLE_STEP = 5;
  private static final double RING_RADIUS = 0.6;
  private static final double RING_PICK = 0.08;

  private enum Part {
    X(Direction.Axis.X), Y(Direction.Axis.Y), Z(Direction.Axis.Z), ROTATE(null);

    final Direction.Axis axis;

    Part(Direction.Axis axis) {
      this.axis = axis;
    }
  }

  private record Target(int entityId) {}

  private record Handle(int entityId, Part part) {}

  private record Drag(Handle handle, boolean attack, Vec3 start, float startYaw, double startParam) {}

  private static Handle hovered;
  private static Drag drag;
  private static Vec3 dragPos;
  private static float dragYaw;

  public static boolean dragging() {
    return drag != null;
  }

  private static boolean enabled() {
    Minecraft minecraft = Minecraft.getInstance();
    return StudioWorldPayload.clientInStudioWorld && minecraft.level != null && minecraft.player != null && minecraft.player.canUseGameMasterBlocks();
  }

  private static boolean movable(Entity entity) {
    return entity != null && EntityEditor.movable(entity);
  }

  private static boolean rotatable(Entity entity) {
    return !(entity instanceof HangingEntity);
  }

  private static boolean precise() {
    return Minecraft.getInstance().options.keyShift.isDown();
  }

  private static AABB zone(Vec3 anchor, boolean open) {
    if (!open) return new AABB(anchor, anchor).inflate(Gizmos.HOVER_SIZE);
    return new AABB(anchor.add(-RING_RADIUS, 0, -RING_RADIUS), anchor.add(RING_RADIUS, Gizmos.POINTER_LENGTH, RING_RADIUS)).inflate(Gizmos.HOVER_SIZE);
  }

  private static boolean active(Handle handle) {
    if (drag != null) return drag.handle().equals(handle);
    return handle.equals(hovered);
  }

  private static Vec3 onRingPlane(Vec3 anchor, Vec3 eye, Vec3 look) {
    if (Math.abs(look.y) < 1.0E-3) return null;
    double t = (anchor.y - eye.y) / look.y;
    if (t <= 0 || t > Gizmos.REACH) return null;
    return eye.add(look.scale(t));
  }

  private static float yawTowards(Vec3 anchor, Vec3 point) {
    return (float) Math.toDegrees(Math.atan2(-(point.x - anchor.x), point.z - anchor.z));
  }

  public static void update(Camera camera) {
    hovered = null;
    if (!enabled()) {
      drag = null;
      return;
    }
    Minecraft minecraft = Minecraft.getInstance();
    Vec3 eye = camera.position();
    Vec3 look = Gizmos.look(camera);
    Vec3 reach = eye.add(look.scale(Gizmos.REACH));
    if (drag != null) {
      Entity entity = minecraft.level.getEntity(drag.handle().entityId());
      if (!movable(entity)) {
        drag = null;
        return;
      }
      updateDrag(entity, camera);
      drawOpen(entity);
      return;
    }
    for (Entity entity : minecraft.level.getEntities((Entity) null, new AABB(eye, eye).inflate(Gizmos.NEAR), EntityHandles::movable)) Gizmos.offer(new Target(entity.getId()), entity.position(), eye, look);
    if (!(Gizmos.selected() instanceof Target target)) return;
    Entity entity = minecraft.level.getEntity(target.entityId());
    if (!movable(entity)) return;
    Vec3 anchor = entity.position();
    boolean open = Gizmos.open(target);
    if (Gizmos.hitDistance(zone(anchor, open), eye, reach) < Double.MAX_VALUE) Gizmos.hit(target);
    if (!open) {
      Gizmos.nub(anchor);
      return;
    }
    double best = Double.MAX_VALUE;
    for (Part part : Part.values()) {
      double miss;
      if (part == Part.ROTATE) {
        if (!rotatable(entity)) continue;
        Vec3 point = onRingPlane(anchor, eye, look);
        if (point == null) continue;
        miss = Math.abs(Math.hypot(point.x - anchor.x, point.z - anchor.z) - RING_RADIUS);
        if (miss > RING_PICK) continue;
      } else {
        Vec3 head = anchor.add(Gizmos.unit(part.axis, true).scale(Gizmos.POINTER_LENGTH - Gizmos.CONE_LENGTH / 2));
        miss = Gizmos.rayDistance(head, eye, look);
        if (miss > Gizmos.PICK_SIZE) continue;
      }
      if (miss < best) {
        best = miss;
        hovered = new Handle(entity.getId(), part);
      }
    }
    drawOpen(entity);
  }

  private static void drawOpen(Entity entity) {
    Vec3 anchor = entity.position();
    for (Part part : Part.values()) {
      Handle handle = new Handle(entity.getId(), part);
      if (part != Part.ROTATE) Gizmos.pointer(anchor, part.axis, active(handle));
      else if (rotatable(entity)) Gizmos.ring(anchor, RING_RADIUS, active(handle));
    }
  }

  private static void updateDrag(Entity entity, Camera camera) {
    Part part = drag.handle().part();
    Vec3 eye = camera.position();
    Vec3 look = Gizmos.look(camera);
    if (part == Part.ROTATE) {
      Vec3 point = onRingPlane(drag.start(), eye, look);
      if (point == null) return;
      float yaw = drag.startYaw() + Mth.wrapDegrees(yawTowards(drag.start(), point) - (float) drag.startParam());
      if (!precise()) yaw = Math.round(yaw / ANGLE_STEP) * ANGLE_STEP;
      dragYaw = Mth.wrapDegrees(yaw);
      if (dragYaw != entity.getYRot()) rotate(entity, dragYaw);
      return;
    }
    double param = Gizmos.closestParam(drag.start(), Gizmos.unit(part.axis, true), eye, look);
    if (Double.isNaN(param)) return;
    double moved = param - drag.startParam();
    Vec3 target = drag.start().add(Gizmos.unit(part.axis, true).scale(moved));
    if (!precise()) {
      moved = Math.round(moved / STEP) * STEP;
      Vec3 stepped = drag.start().add(Gizmos.unit(part.axis, true).scale(moved));
      target = part == Part.Y ? groundSnap(entity, target, stepped) : stepped;
    }
    dragPos = target;
    if (!target.equals(entity.position())) entity.snapTo(target.x, target.y, target.z, entity.getYRot(), entity.getXRot());
  }

  private static Vec3 groundSnap(Entity entity, Vec3 target, Vec3 fallback) {
    AABB footprint = entity.getDimensions(entity.getPose()).makeBoundingBox(target);
    AABB search = new AABB(footprint.minX, target.y - GROUND_SNAP, footprint.minZ, footprint.maxX, target.y + GROUND_SNAP, footprint.maxZ);
    double best = Double.NaN;
    for (VoxelShape shape : entity.level().getBlockCollisions(entity, search)) {
      for (AABB box : shape.toAabbs()) {
        if (box.maxX <= footprint.minX || box.minX >= footprint.maxX || box.maxZ <= footprint.minZ || box.minZ >= footprint.maxZ) continue;
        double top = box.maxY;
        if (Math.abs(top - target.y) > GROUND_SNAP) continue;
        if (Double.isNaN(best) || Math.abs(top - target.y) < Math.abs(best - target.y)) best = top;
      }
    }
    return Double.isNaN(best) ? fallback : new Vec3(target.x, best, target.z);
  }

  private static void rotate(Entity entity, float yaw) {
    entity.setYRot(yaw);
    entity.yRotO = yaw;
    entity.setYHeadRot(yaw);
    entity.setYBodyRot(yaw);
  }

  public static boolean input(boolean attack, boolean use) {
    if (drag != null) return true;
    if (!attack && !use || hovered == null || !enabled()) return false;
    Minecraft minecraft = Minecraft.getInstance();
    Entity entity = minecraft.level.getEntity(hovered.entityId());
    if (!movable(entity)) return false;
    Camera camera = minecraft.gameRenderer.mainCamera();
    Vec3 eye = camera.position();
    Vec3 look = Gizmos.look(camera);
    double param;
    if (hovered.part() == Part.ROTATE) {
      Vec3 point = onRingPlane(entity.position(), eye, look);
      if (point == null) return true;
      param = yawTowards(entity.position(), point);
    } else {
      param = Gizmos.closestParam(entity.position(), Gizmos.unit(hovered.part().axis, true), eye, look);
      if (Double.isNaN(param)) return true;
    }
    drag = new Drag(hovered, attack, entity.position(), entity.getYRot(), param);
    dragPos = drag.start();
    dragYaw = drag.startYaw();
    hovered = null;
    return true;
  }

  public static void tick() {
    if (drag == null) return;
    Minecraft minecraft = Minecraft.getInstance();
    Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(drag.handle().entityId());
    if (!movable(entity)) {
      drag = null;
      return;
    }
    if (minecraft.gui.screen() != null) {
      entity.snapTo(drag.start().x, drag.start().y, drag.start().z, entity.getYRot(), entity.getXRot());
      rotate(entity, drag.startYaw());
      drag = null;
      return;
    }
    showChange();
    if (!Gizmos.held(drag.attack())) commit();
  }

  //? if >=1.21.2 {
  public static void blockFlight(ClientInput input) {
    if (!blocksFlight()) return;
    Input keys = input.keyPresses;
    input.keyPresses = new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), false, false, keys.sprint());
  }
  //?} else {
  /*public static void blockFlight(Input input) {
    if (!blocksFlight()) return;
    input.jumping = false;
    input.shiftKeyDown = false;
  }
  *///?}

  private static boolean blocksFlight() {
    Minecraft minecraft = Minecraft.getInstance();
    return minecraft.player != null && minecraft.player.getAbilities().flying && (drag != null || ResizeHandles.dragging());
  }

  private static void showChange() {
    String text;
    if (drag.handle().part() == Part.ROTATE) {
      float change = Mth.wrapDegrees(dragYaw - drag.startYaw());
      text = String.format(Locale.ROOT, "Yaw %s (%s%s)", format(Mth.wrapDegrees(dragYaw)), change > 0 ? "+" : "", format(change));
    } else {
      Direction.Axis axis = drag.handle().part().axis;
      double change = dragPos.get(axis) - drag.start().get(axis);
      text = String.format(Locale.ROOT, "%s %s %s (%s %s%s)", format(dragPos.x), format(dragPos.y), format(dragPos.z), axis.getName().toUpperCase(Locale.ROOT), change > 0 ? "+" : "", format(change));
    }
    Minecraft.getInstance().gui.hud.setOverlayMessage(Component.literal(text), false);
  }

  private static String format(double value) {
    String text = String.format(Locale.ROOT, "%.4f", value).replaceAll("0+$", "");
    return text.endsWith(".") ? text.substring(0, text.length() - 1) : text;
  }

  private static void commit() {
    Drag done = drag;
    drag = null;
    boolean rotated = done.handle().part() == Part.ROTATE;
    if (rotated ? dragYaw == done.startYaw() : dragPos.equals(done.start())) return;
    ClientPlatform.sendToServer(new EditorPayloads.Move(done.handle().entityId(), dragPos, dragYaw, rotated));
  }

  public static void reset() {
    hovered = null;
    drag = null;
  }
}
