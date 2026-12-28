package com.ewanhowell.structurestudio.editor;

import com.ewanhowell.structurestudio.StructureStudio;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public final class EditorPayloads {
  public record Snapshot(int containerId, CompoundTag tag) implements CustomPacketPayload {
    public static final Type<Snapshot> TYPE = StructureStudio.payloadType("entity_snapshot");
    public static final StreamCodec<ByteBuf, Snapshot> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Snapshot::containerId, ByteBufCodecs.COMPOUND_TAG, Snapshot::tag, Snapshot::new);

    @Override
    public Type<Snapshot> type() {
      return TYPE;
    }
  }

  public record Apply(int containerId, CompoundTag tag) implements CustomPacketPayload {
    public static final Type<Apply> TYPE = StructureStudio.payloadType("apply_entity");
    public static final StreamCodec<ByteBuf, Apply> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Apply::containerId, ByteBufCodecs.COMPOUND_TAG, Apply::tag, Apply::new);

    @Override
    public Type<Apply> type() {
      return TYPE;
    }
  }

  public record Move(int entityId, Vec3 pos, float yaw, boolean rotated) implements CustomPacketPayload {
    public static final Type<Move> TYPE = StructureStudio.payloadType("move_entity");
    public static final StreamCodec<ByteBuf, Move> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Move::entityId, ByteBufCodecs.DOUBLE, move -> move.pos().x, ByteBufCodecs.DOUBLE, move -> move.pos().y, ByteBufCodecs.DOUBLE, move -> move.pos().z, ByteBufCodecs.FLOAT, Move::yaw, ByteBufCodecs.BOOL, Move::rotated, (id, x, y, z, yaw, rotated) -> new Move(id, new Vec3(x, y, z), yaw, rotated));

    @Override
    public Type<Move> type() {
      return TYPE;
    }
  }
}
