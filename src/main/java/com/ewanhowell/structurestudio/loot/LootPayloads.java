package com.ewanhowell.structurestudio.loot;

import com.ewanhowell.structurestudio.StructureStudio;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class LootPayloads {

  public record Info(int containerId, String table, long seed, boolean active) implements CustomPacketPayload {
    public static final Type<Info> TYPE = StructureStudio.payloadType("loot_info");
    public static final StreamCodec<ByteBuf, Info> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Info::containerId, ByteBufCodecs.STRING_UTF8, Info::table, ByteBufCodecs.VAR_LONG, Info::seed, ByteBufCodecs.BOOL, Info::active, Info::new);

    @Override
    public Type<Info> type() {
      return TYPE;
    }
  }

  public record Tables(List<String> ids) implements CustomPacketPayload {
    public static final Type<Tables> TYPE = StructureStudio.payloadType("loot_tables");
    public static final StreamCodec<ByteBuf, Tables> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).map(Tables::new, Tables::ids);

    @Override
    public Type<Tables> type() {
      return TYPE;
    }
  }

  public record Preview(int containerId, List<ItemStack> items) implements CustomPacketPayload {
    public static final Type<Preview> TYPE = StructureStudio.payloadType("loot_preview");
    public static final StreamCodec<RegistryFriendlyByteBuf, Preview> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Preview::containerId, ItemStack.OPTIONAL_LIST_STREAM_CODEC, Preview::items, Preview::new);

    @Override
    public Type<Preview> type() {
      return TYPE;
    }
  }

  public record Set(int containerId, String table, long seed) implements CustomPacketPayload {
    public static final Type<Set> TYPE = StructureStudio.payloadType("set_loot");
    public static final StreamCodec<ByteBuf, Set> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Set::containerId, ByteBufCodecs.STRING_UTF8, Set::table, ByteBufCodecs.VAR_LONG, Set::seed, Set::new);

    @Override
    public Type<Set> type() {
      return TYPE;
    }
  }

  public record Roll(int containerId, String table, long seed) implements CustomPacketPayload {
    public static final Type<Roll> TYPE = StructureStudio.payloadType("roll_loot");
    public static final StreamCodec<ByteBuf, Roll> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Roll::containerId, ByteBufCodecs.STRING_UTF8, Roll::table, ByteBufCodecs.VAR_LONG, Roll::seed, Roll::new);

    @Override
    public Type<Roll> type() {
      return TYPE;
    }
  }
}
