package com.ewanhowell.structurestudio;

import com.mojang.logging.LogUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
//? if >=1.21.6 {
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
//?}
import org.slf4j.Logger;

//? if >=1.21.6 {
import java.util.function.Consumer;
//?}

public final class ValueIo {
  private static final Logger LOGGER = LogUtils.getLogger();

  public static CompoundTag saveEntity(Entity entity) {
    //? if >=1.21.6 {
    return save(entity.registryAccess(), entity::saveWithoutId);
    //?} else {
    /*return entity.saveWithoutId(new CompoundTag());
    *///?}
  }

  public static void loadEntity(Entity entity, CompoundTag tag) {
    //? if >=1.21.6 {
    load(entity.registryAccess(), tag, entity::load);
    //?} else {
    /*entity.load(tag);
    *///?}
  }

  public static void loadBlockEntity(BlockEntity blockEntity, CompoundTag tag, HolderLookup.Provider registries) {
    //? if >=1.21.6 {
    load(registries, tag, blockEntity::loadWithComponents);
    //?} else {
    /*blockEntity.loadWithComponents(tag, registries);
    *///?}
  }

  public static void loadCustomOnly(BlockEntity blockEntity, CompoundTag tag, HolderLookup.Provider registries) {
    //? if >=1.21.6 {
    load(registries, tag, blockEntity::loadCustomOnly);
    //?} else {
    /*blockEntity.loadCustomOnly(tag, registries);
    *///?}
  }

  public static void saveItems(CompoundTag tag, NonNullList<ItemStack> stacks, HolderLookup.Provider registries) {
    //? if >=1.21.6 {
    tag.merge(save(registries, output -> ContainerHelper.saveAllItems(output, stacks)));
    //?} else {
    /*ContainerHelper.saveAllItems(tag, stacks, registries);
    *///?}
  }

  public static void loadItems(CompoundTag tag, NonNullList<ItemStack> stacks, HolderLookup.Provider registries) {
    //? if >=1.21.6 {
    load(registries, tag, input -> ContainerHelper.loadAllItems(input, stacks));
    //?} else {
    /*ContainerHelper.loadAllItems(tag, stacks, registries);
    *///?}
  }

  //? if >=1.21.6 {
  private static CompoundTag save(HolderLookup.Provider registries, Consumer<TagValueOutput> writer) {
    try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(LOGGER)) {
      TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
      writer.accept(output);
      return output.buildResult();
    }
  }

  private static void load(HolderLookup.Provider registries, CompoundTag tag, Consumer<ValueInput> reader) {
    try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(LOGGER)) {
      reader.accept(TagValueInput.create(reporter, registries, tag));
    }
  }
  //?}
}
