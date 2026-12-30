package com.ewanhowell.structurestudio.filter;

import com.ewanhowell.structurestudio.filter.StructureFilter.Type;
import com.ewanhowell.structurestudio.folder.SaveFolder;
import com.mojang.logging.LogUtils;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.slf4j.Logger;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public final class StructureCatalog {
  public record Suggestion(String value, int count, List<String> icons) {}

  private record Source(Identifier id, Optional<StructureTemplate> template) {}

  private static final Logger LOGGER = LogUtils.getLogger();
  private static final FileToIdConverter FILES = new FileToIdConverter("structure", ".nbt");

  private final List<StructureFacts> structures;
  private final Map<Type, List<Suggestion>> suggestions = new EnumMap<>(Type.class);
  private final Map<String, List<String>> blockTags;

  private StructureCatalog(List<StructureFacts> structures, FactReader reader) {
    this.structures = structures;
    blockTags = reader.tags(Type.BLOCK);
    suggestions.put(Type.NAME, names());
    for (Type type : List.of(Type.BLOCK, Type.ENTITY, Type.LOOT_TABLE, Type.LOOT_ITEM)) suggestions.put(type, contents(type, reader));
    suggestions.put(Type.SIZE, List.of());
    suggestions.put(Type.STARTER, List.of());
  }

  public static StructureCatalog read(ResourceManager resources, RegistryAccess registries, SaveFolder.Folder folder) {
    FactReader reader = new FactReader(resources, registries);
    Set<Identifier> replaced = folder == null ? Set.of() : new HashSet<>(folder.structures());
    Stream<Source> packs = FILES.listMatchingResources(resources).entrySet().parallelStream().map(entry -> source(FILES.fileToId(entry.getKey()), entry.getValue(), replaced));
    Stream<Source> saved = replaced.parallelStream().map(id -> new Source(id, folder.load(id)));
    List<StructureFacts> structures = Stream.concat(packs, saved).flatMap(source -> source.template().filter(StructureCatalog::hasBlocks).map(template -> reader.read(source.id(), template)).stream()).sorted(Comparator.comparing(facts -> facts.id().toString())).toList();
    return new StructureCatalog(structures, reader);
  }

  public static StructureCatalog read(MinecraftServer server) {
    FactReader reader = new FactReader(server.getResourceManager(), server.registryAccess());
    StructureTemplateManager manager = server.getStructureTemplateManager();
    List<StructureFacts> structures = manager.listTemplates().distinct().sorted(Comparator.comparing(Identifier::toString)).flatMap(id -> manager.get(id).filter(StructureCatalog::hasBlocks).map(template -> reader.read(id, template)).stream()).toList();
    return new StructureCatalog(structures, reader);
  }

  private static Source source(Identifier id, Resource resource, Set<Identifier> replaced) {
    if (replaced.contains(id)) return new Source(id, Optional.empty());
    try (InputStream stream = resource.open()) {
      return new Source(id, Optional.of(SaveFolder.read(stream)));
    } catch (Exception exception) {
      LOGGER.error("Couldn't load structure {}", id, exception);
      return new Source(id, Optional.empty());
    }
  }

  public static boolean hasBlocks(StructureTemplate template) {
    Vec3i size = template.getSize();
    return size.getX() > 0 && size.getY() > 0 && size.getZ() > 0;
  }

  public int size() {
    return structures.size();
  }

  public List<Identifier> matching(StructureFilter filter) {
    return structures.stream().filter(filter::matches).map(StructureFacts::id).toList();
  }

  public int count(Type type, String text) {
    return (int) structures.stream().filter(facts -> facts.includes(type, text)).count();
  }

  public List<Suggestion> suggest(Type type, String typed) {
    String text = StructureFacts.normalise(typed);
    if (type == Type.BLOCK && BlockPattern.isPattern(text)) return new BlockPattern(text, blockTags).suggest(structures);
    boolean tags = text.startsWith("#");
    return suggestions.get(type).stream()
      .filter(suggestion -> !suggestion.value().equals(text) && (!tags || suggestion.value().startsWith("#")) && searched(suggestion, text).contains(tags ? text.substring(1) : text))
      .sorted(Comparator.comparing((Suggestion suggestion) -> !StructureFacts.shorten(suggestion.value()).equals(text)).thenComparing(suggestion -> !searched(suggestion, text).startsWith(tags ? text.substring(1) : text)))
      .toList();
  }

  private static String searched(Suggestion suggestion, String text) {
    String value = StructureFacts.isFullId(text) ? suggestion.value() : StructureFacts.shorten(suggestion.value());
    return value.startsWith("#") ? value.substring(1) : value;
  }

  private List<Suggestion> names() {
    Set<String> names = new HashSet<>();
    for (StructureFacts facts : structures) {
      String name = StructureFacts.shorten(facts.id().toString());
      names.add(name);
      for (int slash = name.indexOf('/'); slash >= 0; slash = name.indexOf('/', slash + 1)) names.add(name.substring(0, slash + 1));
    }
    return sorted(names.parallelStream().map(name -> new Suggestion(name, count(Type.NAME, name), List.of())).toList());
  }

  private List<Suggestion> contents(Type type, FactReader reader) {
    Map<String, Integer> counts = new HashMap<>();
    for (StructureFacts facts : structures) for (String value : facts.contents().get(type)) counts.merge(value, 1, Integer::sum);
    List<Suggestion> members = sorted(counts.entrySet().stream().filter(entry -> !entry.getKey().startsWith("#")).map(entry -> new Suggestion(entry.getKey(), entry.getValue(), List.of(entry.getKey()))).toList());
    Map<String, List<String>> icons = new HashMap<>();
    for (Suggestion member : members) for (String tag : reader.tagsOf(type, member.value())) icons.computeIfAbsent(tag, key -> new ArrayList<>()).add(member.value());
    List<Suggestion> all = new ArrayList<>(members);
    icons.forEach((tag, tagged) -> all.add(new Suggestion(tag, counts.get(tag), tagged)));
    return sorted(all);
  }

  private static List<Suggestion> sorted(List<Suggestion> suggestions) {
    return suggestions.stream().sorted(Comparator.comparingInt((Suggestion suggestion) -> -suggestion.count()).thenComparing(Suggestion::value)).toList();
  }
}
