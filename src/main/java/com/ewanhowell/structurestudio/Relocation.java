package com.ewanhowell.structurestudio;

import com.ewanhowell.structurestudio.loot.LootTargets;
import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSetStructureBlockPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StructureMode;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class Relocation {
  static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

  private record Copied(BlockPos pos, BlockState state, CompoundTag nbt) {}

  public static StructureBlockEntity edited(ServerPlayer player, StructureBlockEntity blockEntity, BlockPos oldOffset, Vec3i oldSize) {
    ServerLevel level = StructureStudio.level(player);
    if (!UnsavedTracker.active(level) || blockEntity.getMode() != StructureMode.SAVE) return null;
    StructureStudioGenerator generator = StructureStudio.generator(level);
    BlockPos pos = blockEntity.getBlockPos();
    BoundingBox oldBox = StructureStudioGenerator.boxAt(pos.offset(oldOffset), oldSize);
    BoundingBox newBox = StructureStudioGenerator.boxAt(pos.offset(blockEntity.getStructurePos()), blockEntity.getStructureSize());
    if (newBox.equals(oldBox)) return null;
    StructureStudioGenerator.Cell cell = generator.cellWithBox(oldBox);
    if (cell == null) {
      UnsavedTracker.suppress(() -> adjustVoids(level, oldBox, newBox, BlockPos.ZERO));
      return null;
    }
    int lift = StructureStudioGenerator.BASE_Y - newBox.minY();
    BoundingBox target = newBox.moved(0, lift, 0);
    int shiftX = Math.max(0, oldBox.minX() - target.minX());
    int shiftZ = Math.max(0, oldBox.minZ() - target.minZ());
    BoundingBox shifted = target.moved(shiftX, 0, shiftZ);
    boolean shift = (shiftX > 0 || shiftZ > 0) && !generator.overlapsOther(cell, shifted);
    boolean overlaps = !shift && generator.overlapsOther(cell, target);
    if (!shift && !overlaps && lift == 0 && StructureStudioGenerator.structureBlockFor(target).equals(pos)) {
      UnsavedTracker.suppress(() -> adjustVoids(level, oldBox, newBox, BlockPos.ZERO));
      generator.replaceCell(level, cell, cell.template(), newBox);
      return null;
    }
    BlockPos delta;
    if (shift) delta = new BlockPos(shiftX, lift, shiftZ);
    else if (overlaps) delta = new BlockPos(-target.minX(), lift, generator.reserveRow(level, target.getZSpan()) - target.minZ());
    else delta = new BlockPos(0, lift, 0);
    BoundingBox finalBox = target.moved(delta.getX(), 0, delta.getZ());
    UnsavedTracker.load(level, oldBox);
    StructureBlockEntity moved = UnsavedTracker.suppress(() -> move(level, player, pos, oldBox, finalBox, delta, overlaps));
    generator.replaceCell(level, cell, cell.template(), finalBox);
    UnsavedTracker.moved(level, pos, moved);
    if (overlaps) player.sendSystemMessage(Component.literal("Moved " + blockEntity.getStructureName() + " to make room for its new size"), false);
    return moved;
  }

  private static Copied copy(ServerLevel level, BlockPos pos) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    return new Copied(pos, level.getBlockState(pos), blockEntity == null ? null : blockEntity.saveWithoutMetadata(level.registryAccess()));
  }

  static void clear(ServerLevel level, BlockPos pos) {
    if (level.getBlockEntity(pos) instanceof Clearable clearable) clearable.clearContent();
    level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
  }

  private static void place(ServerLevel level, BlockPos pos, Copied block) {
    level.setBlock(pos, block.state(), FLAGS);
    if (block.nbt() == null) return;
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity == null) return;
    ValueIo.loadBlockEntity(blockEntity, block.nbt(), level.registryAccess());
    blockEntity.setChanged();
  }

  private static StructureBlockEntity move(ServerLevel level, ServerPlayer player, BlockPos structureBlock, BoundingBox oldBox, BoundingBox finalBox, BlockPos delta, boolean follow) {
    List<Copied> copied = new ArrayList<>();
    BlockPos.betweenClosedStream(oldBox).forEach(pos -> {
      if (finalBox.isInside(pos.offset(delta))) copied.add(copy(level, pos.immutable()));
    });
    Copied structure = copy(level, structureBlock);
    AABB finalArea = AABB.of(finalBox);
    List<Entity> entities = level.getEntitiesOfClass(Entity.class, AABB.of(oldBox), entity -> !(entity instanceof Player) && finalArea.contains(entity.position().add(Vec3.atLowerCornerOf(delta))));
    List<Entity> cut = level.getEntitiesOfClass(Entity.class, AABB.of(oldBox), entity -> !(entity instanceof Player) && !entities.contains(entity) && finalArea.contains(entity.position()));

    for (Copied block : copied) clear(level, block.pos());
    clear(level, structureBlock);
    for (Copied block : copied) place(level, block.pos().offset(delta), block);
    BlockPos target = StructureStudioGenerator.structureBlockFor(finalBox);
    place(level, target, structure);
    if (!(level.getBlockEntity(target) instanceof StructureBlockEntity moved)) throw new IllegalStateException("structure block missing after moving it to " + target);
    moved.setStructurePos(new BlockPos(finalBox.minX() - target.getX(), finalBox.minY() - target.getY(), finalBox.minZ() - target.getZ()));
    moved.setStructureSize(new Vec3i(finalBox.getXSpan(), finalBox.getYSpan(), finalBox.getZSpan()));
    adjustVoids(level, oldBox, finalBox, delta);

    if (!delta.equals(BlockPos.ZERO)) {
      for (Entity entity : cut) entity.discard();
      for (Entity entity : entities) entity.teleportTo(entity.getX() + delta.getX(), entity.getY() + delta.getY(), entity.getZ() + delta.getZ());
      if (follow) StructureStudio.moveBy(player, level, delta);
    }
    return moved;
  }

  private static void adjustVoids(ServerLevel level, BoundingBox oldBox, BoundingBox newBox, BlockPos delta) {
    BlockState structureVoid = Blocks.STRUCTURE_VOID.defaultBlockState();
    BlockState air = Blocks.AIR.defaultBlockState();
    BlockPos.betweenClosedStream(oldBox).forEach(pos -> {
      if (!newBox.isInside(pos.offset(delta)) && !newBox.isInside(pos) && level.getBlockState(pos).is(Blocks.STRUCTURE_VOID)) level.setBlock(pos.immutable(), air, FLAGS);
    });
    BlockPos.betweenClosedStream(newBox).forEach(pos -> {
      if (!oldBox.isInside(pos.subtract(delta)) && level.getBlockState(pos).isAir()) level.setBlock(pos.immutable(), structureVoid, FLAGS);
    });
  }

  private static Optional<BoundingBox> loadedBox(ServerLevel level, StructureBlockEntity blockEntity) {
    Identifier id = Identifier.tryParse(blockEntity.getStructureName());
    if (id == null) return Optional.empty();
    BlockPos origin = blockEntity.getBlockPos().offset(blockEntity.getStructurePos());
    return level.getStructureTemplateManager().get(id).map(template -> template.getBoundingBox(origin, blockEntity.getRotation(), BlockPos.ZERO, blockEntity.getMirror()));
  }

  public static void finish(ServerPlayer player, ServerboundSetStructureBlockPacket packet, StructureBlockEntity blockEntity) {
    if (blockEntity.hasStructureName()) {
      String name = blockEntity.getStructureName();
      switch (packet.getUpdateType()) {
        case SAVE_AREA -> player.sendSystemMessage(Component.translatable(blockEntity.saveStructure() ? "structure_block.save_success" : "structure_block.save_failure", name), false);
        case LOAD_AREA -> {
          if (!blockEntity.isStructureLoadable()) player.sendSystemMessage(Component.translatable("structure_block.load_not_found", name), false);
          else if (blockEntity.placeStructureIfSameSize(StructureStudio.level(player))) {
            player.sendSystemMessage(Component.translatable("structure_block.load_success", name), false);
            loadedBox(StructureStudio.level(player), blockEntity).ifPresent(box -> LootTargets.structureLoaded(StructureStudio.level(player), box));
          }
          else player.sendSystemMessage(Component.translatable("structure_block.load_prepare", name), false);
        }
        case SCAN_AREA -> {
          if (blockEntity.detectSize()) player.sendSystemMessage(Component.translatable("structure_block.size_success", name), false);
          else player.sendSystemMessage(Component.translatable("structure_block.size_failure"), false);
        }
        default -> {
        }
      }
    } else {
      player.sendSystemMessage(Component.translatable("structure_block.invalid_structure_name", packet.getName()), false);
    }
    blockEntity.setChanged();
    BlockState state = player.level().getBlockState(blockEntity.getBlockPos());
    player.level().sendBlockUpdated(blockEntity.getBlockPos(), state, state, 3);
    UnsavedTracker.structureBlockUpdated(player.level(), blockEntity);
  }
}
