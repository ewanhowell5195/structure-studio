package com.ewanhowell.structurestudio.filter;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

import java.io.Reader;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

final class LootItems {
  private static final Logger LOGGER = LogUtils.getLogger();

  private final ResourceManager resources;
  private final Map<Identifier, ? extends Collection<Identifier>> itemTags;
  private final Map<String, Set<String>> tables = new HashMap<>();

  LootItems(ResourceManager resources, Map<Identifier, ? extends Collection<Identifier>> itemTags) {
    this.resources = resources;
    this.itemTags = itemTags;
  }

  synchronized Set<String> in(String table) {
    Set<String> known = tables.get(table);
    if (known != null) return known;
    Set<String> items = new TreeSet<>();
    tables.put(table, items);
    Identifier id = Identifier.tryParse(table);
    Optional<Resource> file = id == null ? Optional.empty() : resources.getResource(id.withPath(path -> "loot_table/" + path + ".json"));
    if (file.isEmpty()) return items;
    try (Reader reader = file.get().openAsReader()) {
      collect(JsonParser.parseReader(reader), items);
    } catch (Exception exception) {
      LOGGER.error("Couldn't read the loot table {}", table, exception);
    }
    return items;
  }

  private void collect(JsonElement json, Set<String> items) {
    if (json.isJsonArray()) json.getAsJsonArray().forEach(child -> collect(child, items));
    if (!json.isJsonObject()) return;
    JsonObject object = json.getAsJsonObject();
    switch (id(object, "type")) {
      case "minecraft:item" -> items.add(changed(id(object, "name"), object));
      case "minecraft:tag" -> tagged(id(object, "name")).forEach(item -> items.add(item.toString()));
      case "minecraft:loot_table" -> items.addAll(List.copyOf(in(id(object, "value"))));
      default -> {}
    }
    object.asMap().values().forEach(child -> collect(child, items));
  }

  private Collection<Identifier> tagged(String name) {
    Collection<Identifier> members = itemTags.get(Identifier.tryParse(name));
    return members == null ? List.of() : members;
  }

  // enchanting turns a book into an enchanted book, and exploration_map turns a map into a filled map
  private static String changed(String item, JsonObject entry) {
    if (item.equals("minecraft:book") && entry.toString().contains("\"minecraft:enchant_")) return "minecraft:enchanted_book";
    if (item.equals("minecraft:map") && entry.toString().contains("\"minecraft:exploration_map\"")) return "minecraft:filled_map";
    return item;
  }

  private static String id(JsonObject object, String key) {
    JsonElement value = object.get(key);
    if (value == null || !value.isJsonPrimitive()) return "";
    String text = value.getAsString();
    return text.indexOf(':') < 0 ? "minecraft:" + text : text;
  }
}
