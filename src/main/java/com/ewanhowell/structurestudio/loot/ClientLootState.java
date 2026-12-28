package com.ewanhowell.structurestudio.loot;

import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ClientLootState {
  private static final Map<Integer, LootPayloads.Info> INFO = new HashMap<>();
  private static final Map<Integer, List<ItemStack>> PREVIEWS = new HashMap<>();
  private static List<String> tables = List.of();

  public static void info(LootPayloads.Info info) {
    if (!INFO.containsKey(info.containerId())) {
      INFO.clear();
      PREVIEWS.clear();
    }
    INFO.put(info.containerId(), info);
  }

  public static LootPayloads.Info info(int containerId) {
    return INFO.get(containerId);
  }

  public static void preview(LootPayloads.Preview preview) {
    PREVIEWS.put(preview.containerId(), preview.items());
  }

  public static List<ItemStack> preview(int containerId) {
    return PREVIEWS.getOrDefault(containerId, List.of());
  }

  public static void clearPreview(int containerId) {
    PREVIEWS.remove(containerId);
  }

  public static void tables(LootPayloads.Tables payload) {
    tables = payload.ids();
  }

  public static List<String> tables() {
    return tables;
  }

  public static void forget(int containerId) {
    INFO.remove(containerId);
    PREVIEWS.remove(containerId);
  }

  public static void reset() {
    INFO.clear();
    PREVIEWS.clear();
    tables = List.of();
  }
}
