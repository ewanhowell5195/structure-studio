package com.ewanhowell.structurestudio.filter;

import com.ewanhowell.structurestudio.StructureStudio;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class FilterPayloads {
  public record Open(StructureFilter filter) implements CustomPacketPayload {
    public static final Type<Open> TYPE = StructureStudio.payloadType("filter_open");
    public static final StreamCodec<ByteBuf, Open> STREAM_CODEC = StreamCodec.composite(StructureFilter.STREAM_CODEC, Open::filter, Open::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
      return TYPE;
    }
  }

  public record Pick(StructureFilter filter) implements CustomPacketPayload {
    public static final Type<Pick> TYPE = StructureStudio.payloadType("filter_pick");
    public static final StreamCodec<ByteBuf, Pick> STREAM_CODEC = StreamCodec.composite(StructureFilter.STREAM_CODEC, Pick::filter, Pick::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
      return TYPE;
    }
  }
}
