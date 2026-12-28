package com.ewanhowell.structurestudio.loot;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

public sealed interface LootHolder {
  ResourceKey<LootTable> lootTable();

  long seed();

  void set(ResourceKey<LootTable> table, long seed);

  NonNullList<ItemStack> takeItems();

  void restoreItems(NonNullList<ItemStack> stacks, int skipSlot);

  int size();

  Vec3 origin();

  String key();

  MinecraftServer server();

  boolean exists();

  record Block(ServerLevel level, BlockPos pos) implements LootHolder {
    private RandomizableContainerBlockEntity container() {
      return level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity container ? container : null;
    }

    @Override
    public ResourceKey<LootTable> lootTable() {
      return exists() ? container().getLootTable() : null;
    }

    @Override
    public long seed() {
      return exists() ? container().getLootTableSeed() : 0;
    }

    @Override
    public void set(ResourceKey<LootTable> table, long seed) {
      RandomizableContainerBlockEntity container = container();
      container.setLootTable(table);
      container.setLootTableSeed(seed);
      container.setChanged();
    }

    @Override
    public NonNullList<ItemStack> takeItems() {
      RandomizableContainerBlockEntity container = container();
      NonNullList<ItemStack> stacks = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
      for (int i = 0; i < stacks.size(); i++) stacks.set(i, container.getItem(i).copy());
      container.clearContent();
      container.setChanged();
      return stacks;
    }

    @Override
    public void restoreItems(NonNullList<ItemStack> stacks, int skipSlot) {
      RandomizableContainerBlockEntity container = container();
      for (int i = 0; i < Math.min(stacks.size(), container.getContainerSize()); i++) {
        if (i != skipSlot && !stacks.get(i).isEmpty() && container.getItem(i).isEmpty()) container.setItem(i, stacks.get(i));
      }
      container.setChanged();
    }

    @Override
    public int size() {
      return container().getContainerSize();
    }

    @Override
    public Vec3 origin() {
      return Vec3.atCenterOf(pos);
    }

    @Override
    public String key() {
      return LootMemory.blockKey(level.dimension(), pos);
    }

    @Override
    public MinecraftServer server() {
      return level.getServer();
    }

    @Override
    public boolean exists() {
      return container() != null;
    }
  }

  record Entity(ContainerEntity container) implements LootHolder {
    @Override
    public ResourceKey<LootTable> lootTable() {
      //? if >=1.21.2 {
      return container.getContainerLootTable();
      //?} else {
      /*return container.getLootTable();
      *///?}
    }

    @Override
    public long seed() {
      //? if >=1.21.2 {
      return container.getContainerLootTableSeed();
      //?} else {
      /*return container.getLootTableSeed();
      *///?}
    }

    @Override
    public void set(ResourceKey<LootTable> table, long seed) {
      //? if >=1.21.2 {
      container.setContainerLootTable(table);
      container.setContainerLootTableSeed(seed);
      //?} else {
      /*container.setLootTable(table);
      container.setLootTableSeed(seed);
      *///?}
    }

    @Override
    public NonNullList<ItemStack> takeItems() {
      NonNullList<ItemStack> items = container.getItemStacks();
      NonNullList<ItemStack> stacks = NonNullList.withSize(items.size(), ItemStack.EMPTY);
      for (int i = 0; i < stacks.size(); i++) stacks.set(i, items.get(i).copy());
      items.clear();
      return stacks;
    }

    @Override
    public void restoreItems(NonNullList<ItemStack> stacks, int skipSlot) {
      NonNullList<ItemStack> items = container.getItemStacks();
      for (int i = 0; i < Math.min(stacks.size(), items.size()); i++) {
        if (i != skipSlot && !stacks.get(i).isEmpty() && items.get(i).isEmpty()) items.set(i, stacks.get(i));
      }
    }

    @Override
    public int size() {
      return container.getContainerSize();
    }

    @Override
    public Vec3 origin() {
      return container.position();
    }

    @Override
    public String key() {
      return LootMemory.entityKey(((net.minecraft.world.entity.Entity) container).getUUID());
    }

    @Override
    public MinecraftServer server() {
      return container.level().getServer();
    }

    @Override
    public boolean exists() {
      return !container.isRemoved();
    }
  }
}
