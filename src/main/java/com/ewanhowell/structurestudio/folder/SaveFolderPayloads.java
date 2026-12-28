package com.ewanhowell.structurestudio.folder;

import com.ewanhowell.structurestudio.StructureStudio;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

public final class SaveFolderPayloads {
  public record Name(String name) implements CustomPacketPayload {
    public static final Type<Name> TYPE = StructureStudio.payloadType("save_folder_name");
    public static final StreamCodec<ByteBuf, Name> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Name::name, Name::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
      return TYPE;
    }
  }

  public record Open(String path, List<String> worldSaves) implements CustomPacketPayload {
    public static final Type<Open> TYPE = StructureStudio.payloadType("save_folder_open");
    public static final StreamCodec<ByteBuf, Open> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Open::path, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Open::worldSaves, Open::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
      return TYPE;
    }
  }

  public record Pick(String path, boolean copy) implements CustomPacketPayload {
    public static final Type<Pick> TYPE = StructureStudio.payloadType("save_folder_pick");
    public static final StreamCodec<ByteBuf, Pick> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Pick::path, ByteBufCodecs.BOOL, Pick::copy, Pick::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
      return TYPE;
    }
  }
}
