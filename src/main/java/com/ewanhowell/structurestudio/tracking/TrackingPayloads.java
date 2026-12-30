package com.ewanhowell.structurestudio.tracking;

import com.ewanhowell.structurestudio.StructureStudio;
import com.ewanhowell.structurestudio.filter.StructureFilter;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;
import java.util.Optional;

public final class TrackingPayloads {

  private static final StreamCodec<ByteBuf, List<BlockPos>> POSITIONS = BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list());
  private static final StreamCodec<ByteBuf, Optional<StructureFilter>> NEW_FILTER = ByteBufCodecs.optional(StructureFilter.STREAM_CODEC);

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

  public record CleanupPrompt(List<String> names, List<BlockPos> positions, boolean dedicated, Optional<StructureFilter> filter) implements CustomPacketPayload {
    public static final Type<CleanupPrompt> TYPE = StructureStudio.payloadType("cleanup_prompt");
    public static final StreamCodec<ByteBuf, CleanupPrompt> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), CleanupPrompt::names, POSITIONS, CleanupPrompt::positions, ByteBufCodecs.BOOL, CleanupPrompt::dedicated, NEW_FILTER, CleanupPrompt::filter, CleanupPrompt::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
      return TYPE;
    }
  }

  public record CleanupSave(Optional<StructureFilter> filter) implements CustomPacketPayload {
    public static final Type<CleanupSave> TYPE = StructureStudio.payloadType("cleanup_save");
    public static final StreamCodec<ByteBuf, CleanupSave> STREAM_CODEC = StreamCodec.composite(NEW_FILTER, CleanupSave::filter, CleanupSave::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
      return TYPE;
    }
  }

  public record CleanupConfirm(Optional<StructureFilter> filter) implements CustomPacketPayload {
    public static final Type<CleanupConfirm> TYPE = StructureStudio.payloadType("cleanup_confirm");
    public static final StreamCodec<ByteBuf, CleanupConfirm> STREAM_CODEC = StreamCodec.composite(NEW_FILTER, CleanupConfirm::filter, CleanupConfirm::new);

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
