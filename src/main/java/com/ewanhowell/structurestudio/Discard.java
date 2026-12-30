package com.ewanhowell.structurestudio;

import com.ewanhowell.structurestudio.loot.LootTargets;
import com.ewanhowell.structurestudio.tracking.TrackingPayloads;
import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.properties.StructureMode;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

import java.util.Optional;

public final class Discard {
  public static void discard(TrackingPayloads.Discard payload, ServerPlayer player) {
    ServerLevel level = StructureStudio.level(player);
    if (!player.canUseGameMasterBlocks() || !UnsavedTracker.active(level)) return;
    BlockPos pos = payload.pos();
    if (!(level.getBlockEntity(pos) instanceof StructureBlockEntity blockEntity) || blockEntity.getMode() != StructureMode.SAVE) return;
    StructureStudioGenerator generator = StructureStudio.generator(level);
    StructureStudioGenerator.Cell cell = generator.cellWithBox(StructureStudioGenerator.boxAt(pos.offset(blockEntity.getStructurePos()), blockEntity.getStructureSize()));
    if (cell == null) {
      player.sendSystemMessage(Component.literal("This structure block is not one Structure Studio placed"), false);
      return;
    }
    Optional<StructureTemplate> file = level.getStructureTemplateManager().get(cell.id());
    if (file.isEmpty()) {
      player.sendSystemMessage(Component.literal("There is no structure file for " + cell.id()), false);
      return;
    }
    Vec3i size = file.get().getSize();
    BoundingBox box = StructureStudioGenerator.boxAt(cell.origin(), size);
    boolean moved = generator.overlapsOther(cell, box);
    if (moved) box = StructureStudioGenerator.boxAt(new BlockPos(0, StructureStudioGenerator.BASE_Y, generator.reserveRow(level, size.getZ())), size);
    StructureStudioGenerator.Cell replacement = generator.replaceCell(level, cell, file.get(), box);
    UnsavedTracker.load(level, cell.area());
    UnsavedTracker.load(level, replacement.area());
    UnsavedTracker.suppress(() -> {
      clear(level, cell.area());
      clear(level, replacement.area());
      generator.placeCell(level, replacement);
    });
    LootTargets.structureLoaded(level, cell.box());
    LootTargets.structureLoaded(level, replacement.box());
    BlockPos structureBlock = replacement.structureBlock();
    if (!(level.getBlockEntity(structureBlock) instanceof StructureBlockEntity placed)) throw new IllegalStateException("structure block missing after discarding " + cell.id() + " at " + structureBlock);
    UnsavedTracker.discarded(level, pos, placed);
    if (moved) StructureStudio.moveBy(player, level, structureBlock.subtract(pos));
    player.sendSystemMessage(Component.literal("Discarded the changes to " + cell.id() + (moved ? " and moved it to make room for its size" : "")), false);
  }

  private static void clear(ServerLevel level, BoundingBox area) {
    for (Entity entity : level.getEntitiesOfClass(Entity.class, AABB.of(area), entity -> !(entity instanceof Player))) entity.discard();
    BlockPos.betweenClosedStream(area).forEach(pos -> {
      if (!level.getBlockState(pos).isAir()) Relocation.clear(level, pos.immutable());
    });
  }
}
