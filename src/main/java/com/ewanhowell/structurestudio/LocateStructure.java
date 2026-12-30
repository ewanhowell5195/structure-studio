package com.ewanhowell.structurestudio;

import com.ewanhowell.structurestudio.mixin.JigsawStructureAccessor;
import com.ewanhowell.structurestudio.mixin.ListPoolElementAccessor;
import com.ewanhowell.structurestudio.mixin.SinglePoolElementAccessor;
import com.ewanhowell.structurestudio.mixin.StructureTemplatePoolAccessor;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Pair;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.ListPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class LocateStructure {
  private static final Map<String, String> TYPE_GROUPS = Map.of(
    "minecraft:igloo", "minecraft:igloo",
    "minecraft:shipwreck", "minecraft:shipwreck",
    "minecraft:ruined_portal", "minecraft:ruined_portal",
    "minecraft:ocean_ruin", "minecraft:underwater_ruin",
    "minecraft:nether_fossil", "minecraft:nether_fossils",
    "minecraft:end_city", "minecraft:end_city",
    "minecraft:woodland_mansion", "minecraft:woodland_mansion"
  );

  private static final List<String> CODED_STARTERS = List.of("igloo/top", "shipwreck/", "ruined_portal/", "underwater_ruin/", "nether_fossils/", "end_city/base_floor", "woodland_mansion/entrance");

  public static Set<String> starters(RegistryAccess registries) {
    Set<String> templates = new HashSet<>();
    registries.lookupOrThrow(Registries.STRUCTURE).listElements().forEach(holder -> {
      if (holder.value() instanceof JigsawStructure jigsaw) addStarters(jigsaw, templates);
    });
    return templates;
  }

  public static boolean isCodedStarter(Identifier template) {
    return template.getNamespace().equals("minecraft") && CODED_STARTERS.stream().anyMatch(template.getPath()::startsWith);
  }

  public static Integer locate(CommandSourceStack source, String printable) throws CommandSyntaxException {
    ServerLevel level = source.getServer().overworld();
    if (StructureStudio.generator(level) == null) return null;
    HolderLookup.RegistryLookup<Structure> lookup = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
    List<Structure> structures;
    if (printable.startsWith("#")) {
      structures = lookup.get(TagKey.create(Registries.STRUCTURE, Identifier.parse(printable.substring(1)))).map(set -> set.stream().map(Holder::value).toList()).orElse(List.of());
    } else {
      Optional<Holder.Reference<Structure>> holder = lookup.get(ResourceKey.create(Registries.STRUCTURE, Identifier.parse(printable)));
      if (holder.isEmpty()) return StudioCommands.teleportToTemplates(source, level, printable, List.of(printable));
      structures = List.of(holder.get().value());
    }
    Set<String> templates = new LinkedHashSet<>();
    String group = null;
    for (Structure structure : structures) {
      if (structure instanceof JigsawStructure jigsaw) {
        addStarters(jigsaw, templates);
      } else if (group == null) {
        group = TYPE_GROUPS.get(String.valueOf(BuiltInRegistries.STRUCTURE_TYPE.getKey(structure.type())));
      }
    }
    if (!templates.isEmpty()) return StudioCommands.teleportToTemplates(source, level, printable, templates);
    if (group != null) return StudioCommands.teleportToGroup(source, level, group);
    source.sendFailure(Component.literal(printable + " is not built from structure templates"));
    return 0;
  }

  private static void addStarters(JigsawStructure jigsaw, Set<String> templates) {
    for (Pair<StructurePoolElement, Integer> entry : ((StructureTemplatePoolAccessor) ((JigsawStructureAccessor) (Object) jigsaw).structureStudio$startPool().value()).structureStudio$rawTemplates()) addTemplates(entry.getFirst(), templates);
  }

  private static void addTemplates(StructurePoolElement element, Set<String> templates) {
    if (element instanceof SinglePoolElement single) ((SinglePoolElementAccessor) single).structureStudio$template().left().ifPresent(id -> templates.add(id.toString()));
    else if (element instanceof ListPoolElement list) for (StructurePoolElement child : ((ListPoolElementAccessor) list).structureStudio$elements()) addTemplates(child, templates);
  }
}
