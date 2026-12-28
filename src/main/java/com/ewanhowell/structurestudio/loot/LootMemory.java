package com.ewanhowell.structurestudio.loot;

import com.ewanhowell.structurestudio.Nbt;
import com.ewanhowell.structurestudio.StudioSavedData;
import com.ewanhowell.structurestudio.ValueIo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class LootMemory extends StudioSavedData {
  public static final String NAME = "structure_studio_loot";
  private static final Type<LootMemory> TYPE = type(NAME, LootMemory::new, LootMemory::load);
  private static final String BLOCK = "block|";

  public record Remembered(String table, long seed) {}

  private final Map<String, Remembered> remembered = new HashMap<>();
  private final Map<String, NonNullList<ItemStack>> items = new HashMap<>();

  public static LootMemory get(MinecraftServer server) {
    return get(server.overworld(), TYPE);
  }

  public static String blockKey(ResourceKey<Level> dimension, BlockPos pos) {
    return BLOCK + dimension.identifier() + "|" + pos.asLong();
  }

  public static String entityKey(UUID uuid) {
    return "entity|" + uuid;
  }

  public Remembered remembered(String key) {
    return remembered.get(key);
  }

  public void remember(String key, String table, long seed) {
    remembered.put(key, new Remembered(table, seed));
    setDirty();
  }

  public void storeItems(String key, NonNullList<ItemStack> stacks) {
    if (stacks.stream().allMatch(ItemStack::isEmpty)) items.remove(key);
    else items.put(key, stacks);
    setDirty();
  }

  public NonNullList<ItemStack> takeItems(String key) {
    NonNullList<ItemStack> stacks = items.remove(key);
    if (stacks != null) setDirty();
    return stacks;
  }

  public void forgetInside(ResourceKey<Level> dimension, BoundingBox box) {
    String prefix = BLOCK + dimension.identifier() + "|";
    Set<String> keys = new HashSet<>(remembered.keySet());
    keys.addAll(items.keySet());
    for (String key : keys) {
      if (!key.startsWith(prefix) || !box.isInside(BlockPos.of(Long.parseLong(key.substring(prefix.length()))))) continue;
      remembered.remove(key);
      items.remove(key);
      setDirty();
    }
  }

  private static LootMemory load(CompoundTag tag, HolderLookup.Provider registries) {
    LootMemory memory = new LootMemory();
    CompoundTag entries = Nbt.getCompound(tag, "entries");
    for (String key : Nbt.keys(entries)) {
      CompoundTag entry = Nbt.getCompound(entries, key);
      if (entry.contains("table")) memory.remembered.put(key, new Remembered(Nbt.getString(entry, "table"), Nbt.getLong(entry, "seed")));
      if (entry.contains("size")) {
        NonNullList<ItemStack> stacks = NonNullList.withSize(Nbt.getInt(entry, "size"), ItemStack.EMPTY);
        ValueIo.loadItems(entry, stacks, registries);
        memory.items.put(key, stacks);
      }
    }
    return memory;
  }

  @Override
  public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
    CompoundTag entries = new CompoundTag();
    remembered.forEach((key, value) -> {
      CompoundTag entry = Nbt.getCompound(entries, key);
      entry.putString("table", value.table());
      entry.putLong("seed", value.seed());
      entries.put(key, entry);
    });
    items.forEach((key, stacks) -> {
      CompoundTag entry = Nbt.getCompound(entries, key);
      entry.putInt("size", stacks.size());
      ValueIo.saveItems(entry, stacks, registries);
      entries.put(key, entry);
    });
    tag.put("entries", entries);
    return tag;
  }
}
