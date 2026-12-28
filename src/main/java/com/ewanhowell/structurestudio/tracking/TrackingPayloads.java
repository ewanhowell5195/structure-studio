package com.ewanhowell.structurestudio.tracking;

import com.ewanhowell.structurestudio.StructureStudio;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

public final class TrackingPayloads {

  private static final StreamCodec<ByteBuf, List<BlockPos>> POSITIONS = BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list());

  public record Unsaved(List<BlockPos> positions) implements CustomPacketPayload {
    public static final Type<Unsaved> TYPE = StructureStudio.payloadType("unsaved");
    public static final StreamCodec<ByteBuf, Unsaved> STREAM_CODEC = StreamCodec.composite(POSITIONS, Unsaved::positions, Unsaved::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
      return TYPE;
    }
  }

  public record Choices(String name, List<String> names, List<BlockPos> positions, List<Boolean> unsaved) implements CustomPacketPayload {
    public static final Type<Choices> TYPE = StructureStudio.payloadType("choices");
    public static final StreamCodec<ByteBuf, Choices> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Choices::name, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Choices::names, POSITIONS, Choices::positions, ByteBufCodecs.BOOL.apply(ByteBufCodecs.list()), Choices::unsaved, Choices::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
      return TYPE;
    }
  }

  public record CleanupPrompt(List<String> names, List<BlockPos> positions, boolean dedicated) implements CustomPacketPayload {
    public static final Type<CleanupPrompt> TYPE = StructureStudio.payloadType("cleanup_prompt");
    public static final StreamCodec<ByteBuf, CleanupPrompt> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), CleanupPrompt::names, POSITIONS, CleanupPrompt::positions, ByteBufCodecs.BOOL, CleanupPrompt::dedicated, CleanupPrompt::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
      return TYPE;
    }
  }

  public record Discard(BlockPos pos) implements CustomPacketPayload {
    public static final Type<Discard> TYPE = StructureStudio.payloadType("discard");
    public static final StreamCodec<ByteBuf, Discard> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Discard::pos, Discard::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
      return TYPE;
    }
  }

  public record Reopen() implements CustomPacketPayload {
    public static final Type<Reopen> TYPE = StructureStudio.payloadType("reopen");
    public static final StreamCodec<ByteBuf, Reopen> STREAM_CODEC = StreamCodec.unit(new Reopen());

    @Override
    public Type<? extends CustomPacketPayload> type() {
      return TYPE;
    }
  }
}
