package com.ewanhowell.structurestudio.filter;

import com.ewanhowell.structurestudio.LocateStructure;
import com.ewanhowell.structurestudio.Nbt;
import com.ewanhowell.structurestudio.filter.StructureFilter.Type;
import com.ewanhowell.structurestudio.mixin.StructureTemplateAccessor;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class FactReader {
  private record Marker(String structures, String name, Type type, String value) {}

  // vanilla places these in code from the data structure blocks in the template, so they are not in the file
  private static final List<Marker> MARKERS = List.of(
    new Marker("minecraft:igloo/", "chest", Type.LOOT_TABLE, "minecraft:chests/igloo_chest"),
    new Marker("minecraft:shipwreck/", "map_chest", Type.LOOT_TABLE, "minecraft:chests/shipwreck_map"),
    new Marker("minecraft:shipwreck/", "treasure_chest", Type.LOOT_TABLE, "minecraft:chests/shipwreck_treasure"),
    new Marker("minecraft:shipwreck/", "supply_chest", Type.LOOT_TABLE, "minecraft:chests/shipwreck_supply"),
    new Marker("minecraft:underwater_ruin/big_", "chest", Type.LOOT_TABLE, "minecraft:chests/underwater_ruin_big"),
    new Marker("minecraft:underwater_ruin/", "chest", Type.LOOT_TABLE, "minecraft:chests/underwater_ruin_small"),
    new Marker("minecraft:underwater_ruin/", "drowned", Type.ENTITY, "minecraft:drowned"),
    new Marker("minecraft:end_city/", "Chest", Type.LOOT_TABLE, "minecraft:chests/end_city_treasure"),
    new Marker("minecraft:end_city/", "Sentry", Type.ENTITY, "minecraft:shulker"),
    new Marker("minecraft:end_city/", "Elytra", Type.ENTITY, "minecraft:item_frame"),
    new Marker("minecraft:woodland_mansion/", "Chest", Type.LOOT_TABLE, "minecraft:chests/woodland_mansion"),
    new Marker("minecraft:woodland_mansion/", "Mage", Type.ENTITY, "minecraft:evoker"),
    new Marker("minecraft:woodland_mansion/", "Warrior", Type.ENTITY, "minecraft:vindicator"),
    new Marker("minecraft:woodland_mansion/", "Group of Allays", Type.ENTITY, "minecraft:allay")
  );

  private final Map<Type, Map<String, List<String>>> tags = new EnumMap<>(Type.class);
  private final LootItems lootItems;
  private final Set<String> starters;

  public FactReader(ResourceManager resources, RegistryAccess registries) {
    Map<Identifier, ? extends Collection<Identifier>> itemTags = tags(resources, "tags/item");
    tags.put(Type.BLOCK, byMember(tags(resources, "tags/block")));
    tags.put(Type.ENTITY, byMember(tags(resources, "tags/entity_type")));
    tags.put(Type.LOOT_TABLE, Map.of());
    tags.put(Type.LOOT_ITEM, byMember(itemTags));
    lootItems = new LootItems(resources, itemTags);
    starters = LocateStructure.starters(registries);
  }

  public StructureFacts read(Identifier id, StructureTemplate template) {
    String name = id.toString();
    Set<BlockState> blocks = new HashSet<>();
    Set<String> entities = new HashSet<>();
    Set<String> tables = new HashSet<>();
    for (StructureTemplate.Palette palette : ((StructureTemplateAccessor) template).structureStudio$palettes()) {
      for (StructureTemplate.StructureBlockInfo info : palette.blocks()) {
        blocks.add(info.state());
        if (info.nbt() == null) continue;
        addTables(info.nbt(), tables);
        if (info.state().is(Blocks.STRUCTURE_BLOCK)) marker(name, info.nbt(), Type.LOOT_TABLE).ifPresent(tables::add);
        if (info.state().is(Blocks.STRUCTURE_BLOCK)) marker(name, info.nbt(), Type.ENTITY).ifPresent(entities::add);
      }
    }
    for (StructureTemplate.StructureEntityInfo info : ((StructureTemplateAccessor) template).structureStudio$entities()) {
      addEntities(info.nbt, entities);
      addTables(info.nbt, tables);
    }
    blocks.remove(Blocks.AIR.defaultBlockState());
    Set<String> items = new HashSet<>();
    for (String table : tables) items.addAll(lootItems.in(table));
    Map<Type, Set<String>> contents = new EnumMap<>(Type.class);
    contents.put(Type.BLOCK, withTags(Type.BLOCK, blocks.stream().map(block -> BuiltInRegistries.BLOCK.getKey(block.getBlock()).toString()).distinct().toList()));
    contents.put(Type.ENTITY, withTags(Type.ENTITY, entities));
    contents.put(Type.LOOT_TABLE, tables);
    contents.put(Type.LOOT_ITEM, withTags(Type.LOOT_ITEM, items));
    return new StructureFacts(id, template.getSize(), starters.contains(name) || LocateStructure.isCodedStarter(id), contents, blocks, tags.get(Type.BLOCK));
  }

  Map<String, List<String>> tags(Type type) {
    return tags.get(type);
  }

  List<String> tagsOf(Type type, String member) {
    return tags.get(type).getOrDefault(member, List.of());
  }

  private Set<String> withTags(Type type, Collection<String> members) {
    Set<String> out = new HashSet<>(members);
    for (String member : members) out.addAll(tagsOf(type, member));
    return out;
  }

  private static Optional<String> marker(String structure, CompoundTag nbt, Type type) {
    if (!Nbt.getString(nbt, "mode").equals("DATA")) return Optional.empty();
    String metadata = Nbt.getString(nbt, "metadata");
    return MARKERS.stream().filter(marker -> marker.type() == type && structure.startsWith(marker.structures()) && metadata.startsWith(marker.name())).map(Marker::value).findFirst();
  }

  private static void addEntities(CompoundTag nbt, Set<String> entities) {
    Identifier id = Identifier.tryParse(Nbt.getString(nbt, "id"));
    if (id != null) entities.add(id.toString());
    if (nbt.get("Passengers") instanceof ListTag passengers) for (Tag passenger : passengers) if (passenger instanceof CompoundTag entity) addEntities(entity, entities);
  }

  private static void addTables(Tag tag, Set<String> tables) {
    if (tag instanceof ListTag list) for (Tag child : list) addTables(child, tables);
    if (!(tag instanceof CompoundTag compound)) return;
    for (String key : Nbt.keys(compound)) {
      Tag value = compound.get(key);
      if (!(value instanceof StringTag)) addTables(value, tables);
      else if (key.equals("LootTable") || key.equals("loot_table")) {
        Identifier table = Identifier.tryParse(Nbt.getString(compound, key));
        if (table != null) tables.add(table.toString());
      }
    }
  }

  private static Map<Identifier, ? extends Collection<Identifier>> tags(ResourceManager resources, String directory) {
    //? if >=1.21.2 {
    TagLoader<Identifier> loader = new TagLoader<>((id, required) -> Optional.of(id), directory);
    //?} else {
    /*TagLoader<Identifier> loader = new TagLoader<>(Optional::of, directory);
    *///?}
    return loader.build(loader.load(resources));
  }

  private static Map<String, List<String>> byMember(Map<Identifier, ? extends Collection<Identifier>> tags) {
    Map<String, List<String>> out = new HashMap<>();
    tags.forEach((tag, members) -> members.forEach(member -> out.computeIfAbsent(member.toString(), key -> new ArrayList<>()).add("#" + tag)));
    return out;
  }
}
