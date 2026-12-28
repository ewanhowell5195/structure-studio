package com.ewanhowell.structurestudio.client;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.properties.StructureMode;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.List;

public final class StructureVoids {
  private static List<BoundingBox> shown = List.of();
  private static List<BoundingBox> next = new ArrayList<>();

  public static void record(StructureBlockEntity blockEntity) {
    if (blockEntity.getMode() != StructureMode.SAVE || !blockEntity.getShowAir()) return;
    BlockPos origin = blockEntity.getBlockPos().offset(blockEntity.getStructurePos());
    next.add(BoundingBox.fromCorners(origin, StructureUtils.getTransformedFarCorner(origin, blockEntity.getStructureSize(), blockEntity.getRotation())));
  }

  public static void frameDone() {
    shown = next;
    next = new ArrayList<>();
  }

  public static boolean shown(BlockPos pos) {
    for (BoundingBox box : shown) if (box.isInside(pos)) return true;
    return false;
  }

  public static void reset() {
    shown = List.of();
    next = new ArrayList<>();
  }
}
