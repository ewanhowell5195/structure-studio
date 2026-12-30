package com.ewanhowell.structurestudio.filter;

import com.ewanhowell.structurestudio.filter.StructureFilter.Type;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public record StructureFacts(Identifier id, Vec3i size, boolean starter, Map<Type, Set<String>> contents, Set<BlockState> blocks, Map<String, List<String>> blockTags) {
  private static final String DEFAULT_NAMESPACE = "minecraft:";

  int longestSide() {
    return Math.max(size.getX(), Math.max(size.getY(), size.getZ()));
  }

  public boolean includes(Type type, String typed) {
    String text = normalise(typed);
    if (type == Type.NAME) return (isFullId(text) ? id.toString() : shorten(id.toString())).contains(text);
    if (type == Type.BLOCK && BlockPattern.isPattern(text)) return new BlockPattern(text, blockTags).matches(blocks);
    return includes(contents.get(type), text);
  }

  static boolean includes(Collection<String> values, String text) {
    if (isFullId(text)) return values.contains(text);
    boolean tag = text.startsWith("#");
    String part = tag ? text.substring(1) : text;
    for (String value : values) if (value.startsWith("#") == tag && shorten(value).contains(part)) return true;
    return false;
  }

  public static String normalise(String text) {
    String lower = text.strip().toLowerCase(Locale.ROOT);
    int states = lower.indexOf('[');
    return states < 0 ? lower.replace(' ', '_') : lower.substring(0, states).strip().replace(' ', '_') + lower.substring(states).replace(" ", "");
  }

  public static boolean isFullId(String text) {
    return text.indexOf(':') >= 0;
  }

  public static String shorten(String id) {
    boolean tag = id.startsWith("#");
    String name = tag ? id.substring(1) : id;
    if (!name.startsWith(DEFAULT_NAMESPACE)) return id;
    return (tag ? "#" : "") + name.substring(DEFAULT_NAMESPACE.length());
  }
}
