package com.ewanhowell.structurestudio.filter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.List;

public record StructureFilter(boolean any, List<Group> groups) {
  public static final StructureFilter NONE = new StructureFilter(false, List.of());
  public static final Codec<StructureFilter> CODEC = RecordCodecBuilder.create(instance -> instance.group(Codec.BOOL.fieldOf("any").forGetter(StructureFilter::any), Group.CODEC.listOf().fieldOf("groups").forGetter(StructureFilter::groups)).apply(instance, StructureFilter::new));
  private static final long MAX_BYTES = 0x200000L;
  public static final StreamCodec<ByteBuf, StructureFilter> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC, () -> NbtAccounter.create(MAX_BYTES));

  public enum Type implements StringRepresentable {
    NAME("name"),
    BLOCK("block"),
    ENTITY("entity"),
    LOOT_TABLE("loot_table"),
    LOOT_ITEM("loot_item"),
    SIZE("size"),
    STARTER("starter");

    private static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

    private final String id;

    Type(String id) {
      this.id = id;
    }

    @Override
    public String getSerializedName() {
      return id;
    }
  }

  public record Rule(Type type, boolean has, String value) {
    private static final Codec<Rule> CODEC = RecordCodecBuilder.create(instance -> instance.group(Type.CODEC.fieldOf("type").forGetter(Rule::type), Codec.BOOL.fieldOf("has").forGetter(Rule::has), Codec.STRING.optionalFieldOf("value", "").forGetter(Rule::value)).apply(instance, Rule::new));

    private boolean matches(StructureFacts facts) {
      return switch (type) {
        case STARTER -> facts.starter() == has;
        case SIZE -> has ? facts.longestSide() > Integer.parseInt(value) : facts.longestSide() < Integer.parseInt(value);
        default -> facts.includes(type, value) == has;
      };
    }
  }

  public record Group(boolean any, List<Rule> rules) {
    private static final Codec<Group> CODEC = RecordCodecBuilder.create(instance -> instance.group(Codec.BOOL.fieldOf("any").forGetter(Group::any), Rule.CODEC.listOf().fieldOf("rules").forGetter(Group::rules)).apply(instance, Group::new));

    private boolean matches(StructureFacts facts) {
      return any ? rules.stream().anyMatch(rule -> rule.matches(facts)) : rules.stream().allMatch(rule -> rule.matches(facts));
    }
  }

  public boolean isEmpty() {
    return groups.isEmpty();
  }

  public boolean matches(StructureFacts facts) {
    if (isEmpty()) return true;
    return any ? groups.stream().anyMatch(group -> group.matches(facts)) : groups.stream().allMatch(group -> group.matches(facts));
  }
}
