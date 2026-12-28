package com.ewanhowell.structurestudio.client;

import com.ewanhowell.structurestudio.Nbt;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;

public final class EntityOptions {
  private static final int MAX_REGISTRY_CHOICES = 256;
  private static final Map<String, String> MAIN_FLAGS = mainFlags();
  private static final Set<String> HIDDEN = Set.of("id", "UUID", "Pos", "Motion", "Rotation", "CustomName", "body_armor_drop_chance", "OnGround", "FallFlying", "FallDistance", "HurtTime", "HurtByTimestamp", "DeathTime", "PortalCooldown", "SleepingX", "SleepingY", "SleepingZ");

  public sealed interface Option {
    String key();

    Component label();
  }

  public record Flag(Component label, String key, Predicate<CompoundTag> get, BiConsumer<CompoundTag, Boolean> set) implements Option {
    static Flag of(Component label, String key) {
      return new Flag(label, key, tag -> Nbt.getBoolean(tag, key), (tag, value) -> tag.putBoolean(key, value));
    }
  }

  public record Choice(Component label, String key, List<String> values, Function<String, Component> display, Function<CompoundTag, String> get, BiConsumer<CompoundTag, String> set) implements Option {}

  public record Numeric(Component label, String key, SaveKeys.Kind kind) implements Option {}

  public record Text(Component label, String key) implements Option {}

  public record TagList(Component label, String key) implements Option {}

  public record Group(Component heading, List<Option> options) {}

  private static Map<String, String> mainFlags() {
    Map<String, String> flags = new LinkedHashMap<>();
    flags.put("Silent", "silent");
    flags.put("Invulnerable", "invulnerable");
    flags.put("NoGravity", "no_gravity");
    flags.put("Glowing", "glowing");
    flags.put("CustomNameVisible", "name_visible");
    flags.put("PersistenceRequired", "persistent");
    flags.put("NoAI", "no_ai");
    flags.put("LeftHanded", "left_handed");
    flags.put("CanPickUpLoot", "pick_up_loot");
    flags.put("IsBaby", "baby");
    return flags;
  }

  public static List<Flag> general(Entity entity, CompoundTag snapshot) {
    Map<String, SaveKeys.Key> keys = entity == null ? Map.of() : SaveKeys.of(entity.getClass());
    List<Flag> flags = new ArrayList<>();
    MAIN_FLAGS.forEach((key, label) -> {
      SaveKeys.Key info = keys.get(key);
      if (Nbt.contains(snapshot, key, Nbt.ANY_NUMERIC) || info != null && info.saved() && info.kind() == SaveKeys.Kind.BOOLEAN) flags.add(Flag.of(Component.translatable("structure_studio.entity." + label), key));
    });
    return flags;
  }

  public static boolean hasAge(Entity entity, CompoundTag snapshot) {
    return entity instanceof AgeableMob && Nbt.contains(snapshot, "Age", Nbt.ANY_NUMERIC);
  }

  public static List<Group> properties(Entity entity, Identifier type, CompoundTag snapshot, RegistryAccess registries) {
    Map<String, SaveKeys.Key> keys = entity == null ? Map.of() : SaveKeys.of(entity.getClass());
    Map<Class<?>, List<Option>> owned = new LinkedHashMap<>();
    if (entity != null) for (Class<?> current = entity.getClass(); current != null && current != Object.class; current = current.getSuperclass()) owned.put(current, new ArrayList<>());
    List<Option> other = new ArrayList<>();
    Set<String> handled = new HashSet<>(HIDDEN);
    handled.addAll(MAIN_FLAGS.keySet());
    if (hasAge(entity, snapshot)) handled.add("Age");
    for (Option option : curated(type, snapshot)) {
      handled.add(option.key());
      bucket(owned, other, keys.get(option.key())).add(option);
    }
    handled.add("Tags");
    bucket(owned, other, keys.get("Tags")).add(new TagList(Component.translatable("structure_studio.entity.tags"), "Tags"));
    for (String key : Nbt.keys(snapshot)) {
      if (handled.contains(key)) continue;
      SaveKeys.Key info = keys.get(key);
      Option option = option(key, snapshot.get(key), info == null ? kindOf(snapshot.get(key)) : info.kind(), registries);
      if (option != null) bucket(owned, other, info).add(option);
    }
    keys.forEach((key, info) -> {
      if (info.saved() && info.kind() == SaveKeys.Kind.BOOLEAN && !handled.contains(key) && !snapshot.contains(key)) bucket(owned, other, info).add(Flag.of(Component.literal(humanize(key)), key));
    });
    List<Group> groups = new ArrayList<>();
    owned.forEach((owner, options) -> {
      if (!options.isEmpty()) groups.add(new Group(Component.literal(humanize(owner.getSimpleName())), sorted(options)));
    });
    if (!other.isEmpty()) groups.add(new Group(Component.translatable("structure_studio.entity.other"), sorted(other)));
    return groups;
  }

  private static List<Option> bucket(Map<Class<?>, List<Option>> owned, List<Option> other, SaveKeys.Key info) {
    if (info == null) return other;
    return owned.getOrDefault(info.owner(), other);
  }

  private static List<Option> sorted(List<Option> options) {
    return options.stream().sorted(Comparator.comparingInt(EntityOptions::rank).thenComparing(option -> option.label().getString(), String.CASE_INSENSITIVE_ORDER)).toList();
  }

  private static int rank(Option option) {
    return switch (option) {
      case Choice choice -> 0;
      case Flag flag -> 2;
      default -> 1;
    };
  }

  private static Option option(String key, Tag tag, SaveKeys.Kind kind, RegistryAccess registries) {
    Component label = Component.literal(humanize(key));
    return switch (kind) {
      case BOOLEAN -> tag instanceof NumericTag ? Flag.of(label, key) : null;
      case BYTE, SHORT, INT, LONG, FLOAT, DOUBLE -> tag instanceof NumericTag ? new Numeric(label, key, kind) : null;
      case STRING -> {
        if (!(tag instanceof StringTag value)) yield null;
        Registry<?> registry = registryOf(value.value(), registries);
        yield registry == null ? new Text(label, key) : string(key, ids(registry));
      }
      case OTHER -> null;
    };
  }

  private static SaveKeys.Kind kindOf(Tag tag) {
    return switch (tag.getId()) {
      case Tag.TAG_BYTE -> SaveKeys.Kind.BYTE;
      case Tag.TAG_SHORT -> SaveKeys.Kind.SHORT;
      case Tag.TAG_INT -> SaveKeys.Kind.INT;
      case Tag.TAG_LONG -> SaveKeys.Kind.LONG;
      case Tag.TAG_FLOAT -> SaveKeys.Kind.FLOAT;
      case Tag.TAG_DOUBLE -> SaveKeys.Kind.DOUBLE;
      case Tag.TAG_STRING -> SaveKeys.Kind.STRING;
      default -> SaveKeys.Kind.OTHER;
    };
  }

  private static List<Option> curated(Identifier type, CompoundTag snapshot) {
    List<Option> options = new ArrayList<>();
    if (Nbt.contains(snapshot, "VillagerData", Tag.TAG_COMPOUND)) {
      options.add(villager("profession", ids(BuiltInRegistries.VILLAGER_PROFESSION)));
      options.add(villager("biome", ids(BuiltInRegistries.VILLAGER_TYPE)));
      options.add(new Choice(Component.translatable("structure_studio.entity.level"), "VillagerData", List.of("1", "2", "3", "4", "5"), Component::literal, tag -> Integer.toString(Nbt.getInt(Nbt.getCompound(tag, "VillagerData"), "level")), (tag, value) -> {
        CompoundTag data = Nbt.getCompound(tag, "VillagerData");
        data.putInt("level", Integer.parseInt(value));
        tag.put("VillagerData", data);
      }));
    }
    if (!type.getNamespace().equals("minecraft")) return options;
    switch (type.getPath()) {
      case "sheep" -> {
        List<String> colors = new ArrayList<>();
        for (DyeColor color : DyeColor.values()) colors.add(Integer.toString(color.getId()));
        options.add(new Choice(Component.translatable("structure_studio.entity.color"), "Color", colors, value -> Component.translatable("color.minecraft." + DyeColor.byId(Integer.parseInt(value)).getName()), tag -> Integer.toString(Nbt.getByte(tag, "Color")), (tag, value) -> tag.putByte("Color", Byte.parseByte(value))));
      }
      case "fox" -> options.add(string("Type", List.of("red", "snow")));
      case "mooshroom" -> options.add(string("Type", List.of("red", "brown")));
      case "parrot", "axolotl" -> options.add(number("Variant", List.of("0", "1", "2", "3", "4")));
      case "llama", "trader_llama" -> options.add(number("Variant", List.of("0", "1", "2", "3")));
      case "rabbit" -> options.add(number("RabbitType", List.of("0", "1", "2", "3", "4", "5", "99")));
      default -> {
      }
    }
    return options;
  }

  private static Registry<?> registryOf(String value, RegistryAccess registries) {
    if (value.indexOf(':') < 0) return null;
    Identifier id = Identifier.tryParse(value);
    if (id == null) return null;
    List<Registry<?>> matches = new ArrayList<>();
    registries.registries().forEach(entry -> {
      if (entry.value().size() <= MAX_REGISTRY_CHOICES && entry.value().containsKey(id)) matches.add(entry.value());
    });
    return matches.size() == 1 ? matches.get(0) : null;
  }

  private static Choice villager(String label, List<String> values) {
    String key = label.equals("biome") ? "type" : label;
    return new Choice(Component.translatable("structure_studio.entity." + label), "VillagerData", values, EntityOptions::shortId, tag -> Nbt.getString(Nbt.getCompound(tag, "VillagerData"), key), (tag, value) -> {
      CompoundTag data = Nbt.getCompound(tag, "VillagerData");
      data.putString(key, value);
      tag.put("VillagerData", data);
    });
  }

  private static Choice string(String key, List<String> values) {
    return new Choice(Component.literal(humanize(key)), key, values, EntityOptions::shortId, tag -> Nbt.getString(tag, key), (tag, value) -> tag.putString(key, value));
  }

  private static Choice number(String key, List<String> values) {
    return new Choice(Component.literal(humanize(key)), key, values, Component::literal, tag -> Integer.toString(Nbt.getInt(tag, key)), (tag, value) -> tag.putInt(key, Integer.parseInt(value)));
  }

  static String humanize(String key) {
    StringBuilder out = new StringBuilder();
    boolean newWord = true;
    for (int i = 0; i < key.length(); i++) {
      char c = key.charAt(i);
      if (c == '_') {
        newWord = true;
        continue;
      }
      char previous = i > 0 ? key.charAt(i - 1) : 0;
      boolean nextLower = i + 1 < key.length() && Character.isLowerCase(key.charAt(i + 1));
      boolean boundary = Character.isUpperCase(c) && (Character.isLowerCase(previous) || Character.isDigit(previous) || Character.isUpperCase(previous) && nextLower);
      if ((newWord || boundary) && !out.isEmpty()) out.append(' ');
      out.append(newWord || boundary ? Character.toUpperCase(c) : c);
      newWord = false;
    }
    return out.toString();
  }

  private static Component shortId(String id) {
    return Component.literal(id.startsWith("minecraft:") ? id.substring(10) : id);
  }

  private static List<String> ids(Registry<?> registry) {
    return registry.keySet().stream().map(Identifier::toString).sorted().toList();
  }
}
