package com.ewanhowell.structurestudio.tracking;

import com.ewanhowell.structurestudio.Nbt;
import com.ewanhowell.structurestudio.StructureStudioGenerator;
import com.ewanhowell.structurestudio.StudioSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StructureIndex extends StudioSavedData {
  public static final String NAME = "structure_studio_blocks";
  public static final Type<StructureIndex> TYPE = type(NAME, StructureIndex::new, StructureIndex::load);

  public static final class Entry {
    public final BlockPos pos;
    public final String name;
    public final BlockPos offset;
    public final Vec3i size;
    public final boolean ignoreEntities;
    public boolean unsaved;
    public boolean pristine;

    Entry(BlockPos pos, String name, BlockPos offset, Vec3i size, boolean ignoreEntities, boolean unsaved, boolean pristine) {
      this.pos = pos;
      this.name = name;
      this.offset = offset;
      this.size = size;
      this.ignoreEntities = ignoreEntities;
      this.unsaved = unsaved;
      this.pristine = pristine;
    }

    public BoundingBox box() {
      return StructureStudioGenerator.boxAt(pos.offset(offset), size);
    }
  }

  public record Capture(int fileHash, int capturedHash) {}

  private final Map<BlockPos, Entry> entries = new LinkedHashMap<>();
  private final Map<String, Capture> captures = new HashMap<>();
  private final Map<Long, List<Entry>> byChunk = new HashMap<>();

  public static StructureIndex get(ServerLevel level) {
    return get(level, TYPE);
  }

  private static StructureIndex load(CompoundTag tag, HolderLookup.Provider registries) {
    StructureIndex index = new StructureIndex();
    for (Tag element : Nbt.getList(tag, "entries", Tag.TAG_COMPOUND)) {
      CompoundTag entry = (CompoundTag) element;
      index.add(new Entry(getPos(entry, "pos"), Nbt.getString(entry, "name"), getPos(entry, "offset"), getPos(entry, "size"), Nbt.getBoolean(entry, "ignore_entities"), Nbt.getBoolean(entry, "unsaved"), Nbt.getBoolean(entry, "pristine")));
    }
    CompoundTag captures = Nbt.getCompound(tag, "captures");
    for (String name : Nbt.keys(captures)) {
      int[] hashes = Nbt.getIntArray(captures, name);
      index.captures.put(name, new Capture(hashes[0], hashes[1]));
    }
    return index;
  }

  @Override
  public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
    ListTag list = new ListTag();
    for (Entry entry : entries.values()) {
      CompoundTag saved = new CompoundTag();
      putPos(saved, "pos", entry.pos);
      saved.putString("name", entry.name);
      putPos(saved, "offset", entry.offset);
      putPos(saved, "size", entry.size);
      saved.putBoolean("ignore_entities", entry.ignoreEntities);
      saved.putBoolean("unsaved", entry.unsaved);
      saved.putBoolean("pristine", entry.pristine);
      list.add(saved);
    }
    tag.put("entries", list);
    CompoundTag captures = new CompoundTag();
    this.captures.forEach((name, capture) -> captures.putIntArray(name, new int[] {capture.fileHash(), capture.capturedHash()}));
    tag.put("captures", captures);
    return tag;
  }

  private static BlockPos getPos(CompoundTag tag, String key) {
    int[] values = Nbt.getIntArray(tag, key);
    return new BlockPos(values[0], values[1], values[2]);
  }

  private static void putPos(CompoundTag tag, String key, Vec3i pos) {
    tag.putIntArray(key, new int[] {pos.getX(), pos.getY(), pos.getZ()});
  }

  public Entry entry(BlockPos pos) {
    return entries.get(pos);
  }

  public Collection<Entry> entries() {
    return entries.values();
  }

  public List<Entry> named(String name) {
    List<Entry> out = new ArrayList<>();
    for (Entry entry : entries.values()) if (entry.name.equals(name)) out.add(entry);
    return out;
  }

  public List<Entry> containing(BlockPos pos) {
    List<Entry> out = new ArrayList<>();
    List<Entry> candidates = byChunk.get(ChunkPos.pack(pos));
    if (candidates == null) return out;
    for (Entry entry : candidates) if (entry.box().isInside(pos)) out.add(entry);
    return out;
  }

  public Entry put(StructureBlockEntity blockEntity, boolean pristine) {
    BlockPos pos = blockEntity.getBlockPos();
    String name = blockEntity.getStructureName();
    BlockPos offset = blockEntity.getStructurePos();
    Vec3i size = blockEntity.getStructureSize();
    boolean ignoreEntities = blockEntity.isIgnoreEntities();
    Entry old = entries.get(pos);
    if (old != null && old.name.equals(name) && old.offset.equals(offset) && old.size.equals(size) && old.ignoreEntities == ignoreEntities) return null;
    if (old != null) unlink(old);
    Entry entry = new Entry(pos.immutable(), name, offset.immutable(), size, ignoreEntities, old != null && old.unsaved, pristine && (old == null || old.pristine));
    add(entry);
    setDirty();
    return entry;
  }

  public Entry remove(BlockPos pos) {
    Entry old = entries.remove(pos);
    if (old == null) return null;
    unlink(old);
    setDirty();
    return old;
  }

  public Capture capture(String name) {
    return captures.get(name);
  }

  public void capture(String name, Capture capture) {
    captures.put(name, capture);
    setDirty();
  }

  private void add(Entry entry) {
    entries.put(entry.pos, entry);
    entry.box().intersectingChunks().forEach(chunk -> byChunk.computeIfAbsent(chunk.pack(), key -> new ArrayList<>()).add(entry));
  }

  private void unlink(Entry entry) {
    entry.box().intersectingChunks().forEach(chunk -> byChunk.computeIfPresent(chunk.pack(), (key, list) -> {
      list.remove(entry);
      return list.isEmpty() ? null : list;
    }));
  }
}
