package com.ewanhowell.structurestudio;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
//? if >=1.21.5 {
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.NumericTag;
//?}
import net.minecraft.nbt.Tag;

import java.util.Set;
import java.util.UUID;

public final class Nbt {
  public static final int ANY_NUMERIC = 99;

  public static boolean contains(CompoundTag tag, String key, int type) {
    //? if >=1.21.5 {
    Tag value = tag.get(key);
    return value != null && (type == ANY_NUMERIC ? value instanceof NumericTag : value.getId() == type);
    //?} else {
    /*return tag.contains(key, type);
    *///?}
  }

  public static Set<String> keys(CompoundTag tag) {
    //? if >=1.21.5 {
    return tag.keySet();
    //?} else {
    /*return tag.getAllKeys();
    *///?}
  }

  public static boolean getBoolean(CompoundTag tag, String key) {
    //? if >=1.21.5 {
    return tag.getBooleanOr(key, false);
    //?} else {
    /*return tag.getBoolean(key);
    *///?}
  }

  public static byte getByte(CompoundTag tag, String key) {
    //? if >=1.21.5 {
    return tag.getByteOr(key, (byte) 0);
    //?} else {
    /*return tag.getByte(key);
    *///?}
  }

  public static int getInt(CompoundTag tag, String key) {
    //? if >=1.21.5 {
    return tag.getIntOr(key, 0);
    //?} else {
    /*return tag.getInt(key);
    *///?}
  }

  public static long getLong(CompoundTag tag, String key) {
    //? if >=1.21.5 {
    return tag.getLongOr(key, 0);
    //?} else {
    /*return tag.getLong(key);
    *///?}
  }

  public static float getFloat(CompoundTag tag, String key) {
    //? if >=1.21.5 {
    return tag.getFloatOr(key, 0);
    //?} else {
    /*return tag.getFloat(key);
    *///?}
  }

  public static String getString(CompoundTag tag, String key) {
    //? if >=1.21.5 {
    return tag.getStringOr(key, "");
    //?} else {
    /*return tag.getString(key);
    *///?}
  }

  public static int[] getIntArray(CompoundTag tag, String key) {
    //? if >=1.21.5 {
    return tag.getIntArray(key).orElseGet(() -> new int[0]);
    //?} else {
    /*return tag.getIntArray(key);
    *///?}
  }

  public static CompoundTag getCompound(CompoundTag tag, String key) {
    //? if >=1.21.5 {
    return tag.getCompoundOrEmpty(key);
    //?} else {
    /*return tag.getCompound(key);
    *///?}
  }

  public static ListTag getList(CompoundTag tag, String key, int type) {
    //? if >=1.21.5 {
    ListTag list = tag.getListOrEmpty(key);
    return list.stream().allMatch(element -> element.getId() == type) ? list : new ListTag();
    //?} else {
    /*return tag.getList(key, type);
    *///?}
  }

  public static String getString(ListTag list, int index) {
    //? if >=1.21.5 {
    return list.getStringOr(index, "");
    //?} else {
    /*return list.getString(index);
    *///?}
  }

  public static float getFloat(ListTag list, int index) {
    //? if >=1.21.5 {
    return list.getFloatOr(index, 0);
    //?} else {
    /*return list.getFloat(index);
    *///?}
  }

  public static void putUuid(CompoundTag tag, String key, UUID uuid) {
    //? if >=1.21.5 {
    tag.store(key, UUIDUtil.CODEC, uuid);
    //?} else {
    /*tag.putUUID(key, uuid);
    *///?}
  }
}
