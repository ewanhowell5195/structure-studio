package com.ewanhowell.structurestudio;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import java.util.LinkedHashMap;
import java.util.Map;

public class LayoutData extends StudioSavedData {
  public static final String NAME = "structure_studio_layout";
  private static final Type<LayoutData> TYPE = type(NAME, LayoutData::new, LayoutData::load);

  public final Map<String, int[]> origins = new LinkedHashMap<>();
  public final Map<String, int[]> groups = new LinkedHashMap<>();
  public int nextZ;
  public boolean configured;

  public static LayoutData get(ServerLevel level) {
    return get(level, TYPE);
  }

  private static LayoutData load(CompoundTag tag, HolderLookup.Provider registries) {
    LayoutData data = new LayoutData();
    CompoundTag origins = Nbt.getCompound(tag, "origins");
    for (String id : Nbt.keys(origins)) data.origins.put(id, Nbt.getIntArray(origins, id));
    CompoundTag groups = Nbt.getCompound(tag, "groups");
    for (String name : Nbt.keys(groups)) data.groups.put(name, Nbt.getIntArray(groups, name));
    data.nextZ = Nbt.getInt(tag, "next_z");
    data.configured = Nbt.getBoolean(tag, "configured");
    return data;
  }

  @Override
  public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
    CompoundTag origins = new CompoundTag();
    this.origins.forEach(origins::putIntArray);
    tag.put("origins", origins);
    CompoundTag groups = new CompoundTag();
    this.groups.forEach(groups::putIntArray);
    tag.put("groups", groups);
    tag.putInt("next_z", nextZ);
    tag.putBoolean("configured", configured);
    return tag;
  }
}
