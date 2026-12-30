package com.ewanhowell.structurestudio.filter;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class BlockPattern {
  private final Map<String, List<String>> tags;
  private final String name;
  private final String start;
  private final String unfinished;
  private final Set<String> finished;
  private final boolean closed;
  private final Map<Block, Boolean> named = new HashMap<>();

  BlockPattern(String text, Map<String, List<String>> tags) {
    this.tags = tags;
    int bracket = text.indexOf('[');
    String states = text.substring(bracket + 1).replace("]", "");
    int comma = states.lastIndexOf(',');
    name = text.substring(0, bracket);
    start = name + "[" + states.substring(0, comma + 1);
    unfinished = lastState(text);
    finished = Arrays.stream(states.substring(0, comma + 1).split(",")).filter(state -> !state.isEmpty()).collect(Collectors.toSet());
    closed = text.endsWith("]");
  }

  public static boolean isPattern(String text) {
    return text.indexOf('[') >= 0;
  }

  public static String lastState(String text) {
    return text.substring(Math.max(text.lastIndexOf('['), text.lastIndexOf(',')) + 1).replace("]", "");
  }

  boolean matches(Set<BlockState> blocks) {
    return blocks.stream().anyMatch(block -> isNamed(block.getBlock()) && has(block, finished) && (unfinished.isEmpty() || states(block).contains(unfinished)));
  }

  List<StructureCatalog.Suggestion> suggest(List<StructureFacts> structures) {
    if (closed) return List.of();
    Set<String> used = finished.stream().map(BlockPattern::property).collect(Collectors.toSet());
    Map<String, Integer> counts = new HashMap<>();
    Map<String, Set<String>> icons = new HashMap<>();
    for (StructureFacts facts : structures) {
      Set<String> found = new HashSet<>();
      for (BlockState block : facts.blocks()) {
        if (!isNamed(block.getBlock()) || !has(block, finished)) continue;
        for (String state : states(block)) {
          if (!state.contains(unfinished) || used.contains(property(state))) continue;
          found.add(state);
          icons.computeIfAbsent(state, key -> new HashSet<>()).add(id(block.getBlock()));
        }
      }
      for (String state : found) counts.merge(state, 1, Integer::sum);
    }
    return counts.keySet().stream().sorted().map(state -> new StructureCatalog.Suggestion(start + state + "]", counts.get(state), icons.get(state).stream().sorted().toList())).toList();
  }

  private boolean isNamed(Block block) {
    return named.computeIfAbsent(block, key -> StructureFacts.includes(name.startsWith("#") ? tags.getOrDefault(id(block), List.of()) : List.of(id(block)), name));
  }

  private static boolean has(BlockState block, Set<String> wanted) {
    return wanted.isEmpty() || states(block).containsAll(wanted);
  }

  private static Set<String> states(BlockState block) {
    return block.getProperties().stream().map(property -> state(block, property)).collect(Collectors.toSet());
  }

  private static <T extends Comparable<T>> String state(BlockState block, Property<T> property) {
    return property.getName() + "=" + property.getName(block.getValue(property));
  }

  private static String property(String state) {
    return state.substring(0, Math.max(0, state.indexOf('=')));
  }

  private static String id(Block block) {
    return BuiltInRegistries.BLOCK.getKey(block).toString();
  }
}
