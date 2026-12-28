package com.ewanhowell.structurestudio;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record StudioWorldPayload(boolean enabled) implements CustomPacketPayload {
  public static final Type<StudioWorldPayload> TYPE = StructureStudio.payloadType("studio_world");
  public static final StreamCodec<ByteBuf, StudioWorldPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, StudioWorldPayload::enabled, StudioWorldPayload::new);

  public static volatile boolean clientInStudioWorld;

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }
}
