package com.ewanhowell.structurestudio.filter;

import com.ewanhowell.structurestudio.Nbt;
import com.ewanhowell.structurestudio.StudioSavedData;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import java.util.Set;
import java.util.TreeSet;

public class KeptStructures extends StudioSavedData {
  public static final String NAME = "structure_studio_kept";
  private static final Type<KeptStructures> TYPE = type(NAME, KeptStructures::new, KeptStructures::load);

  private final Set<String> names = new TreeSet<>();

  public static KeptStructures get(ServerLevel level) {
    return get(level, TYPE);
  }

  private static KeptStructures load(CompoundTag tag, HolderLookup.Provider registries) {
    KeptStructures kept = new KeptStructures();
    kept.names.addAll(Nbt.keys(Nbt.getCompound(tag, "structures")));
    return kept;
  }

  @Override
  public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
    CompoundTag structures = new CompoundTag();
    for (String name : names) structures.putBoolean(name, true);
    tag.put("structures", structures);
    return tag;
  }

  public boolean has(String name) {
    return names.contains(name);
  }

  public void add(String name) {
    if (names.add(name)) setDirty();
  }
}
