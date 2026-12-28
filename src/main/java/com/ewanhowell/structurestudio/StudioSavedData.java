package com.ewanhowell.structurestudio;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
//? if >=1.21.5 {
import net.minecraft.world.level.saveddata.SavedDataType;
//?}
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?}

import java.util.function.BiFunction;
import java.util.function.Supplier;

public abstract class StudioSavedData extends SavedData {
  //? if >=1.21.5 {
  public abstract CompoundTag save(CompoundTag tag, HolderLookup.Provider registries);

  public record Type<T extends StudioSavedData>(String name, Supplier<T> constructor, BiFunction<CompoundTag, HolderLookup.Provider, T> load) {}

  public static <T extends StudioSavedData> Type<T> type(String name, Supplier<T> constructor, BiFunction<CompoundTag, HolderLookup.Provider, T> load) {
    return new Type<>(name, constructor, load);
  }

  public static <T extends StudioSavedData> T get(ServerLevel level, Type<T> type) {
    HolderLookup.Provider registries = level.registryAccess();
    //? if >=26.1 {
    Identifier id = StructureStudio.id(type.name());
    //?} else {
    /*String id = type.name();
    *///?}
    return level.getDataStorage().computeIfAbsent(new SavedDataType<>(id, type.constructor(), CompoundTag.CODEC.xmap(tag -> type.load().apply(tag, registries), data -> data.save(new CompoundTag(), registries)), null));
  }
  //?} else {
  /*public record Type<T extends StudioSavedData>(String name, SavedData.Factory<T> factory) {}

  public static <T extends StudioSavedData> Type<T> type(String name, Supplier<T> constructor, BiFunction<CompoundTag, HolderLookup.Provider, T> load) {
    return new Type<>(name, new SavedData.Factory<>(constructor, load, null));
  }

  public static <T extends StudioSavedData> T get(ServerLevel level, Type<T> type) {
    return level.getDataStorage().computeIfAbsent(type.factory(), type.name());
  }
  *///?}
}
