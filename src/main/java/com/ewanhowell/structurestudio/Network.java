package com.ewanhowell.structurestudio;

import com.ewanhowell.structurestudio.client.ClientTracking;
import com.ewanhowell.structurestudio.client.EntityEditorScreen;
import com.ewanhowell.structurestudio.client.FilterScreen;
import com.ewanhowell.structurestudio.client.SaveFolderScreen;
import com.ewanhowell.structurestudio.editor.EditorPayloads;
import com.ewanhowell.structurestudio.editor.EntityEditor;
import com.ewanhowell.structurestudio.filter.FilterPayloads;
import com.ewanhowell.structurestudio.folder.SaveFolder;
import com.ewanhowell.structurestudio.folder.SaveFolderPayloads;
import com.ewanhowell.structurestudio.loot.ClientLootState;
import com.ewanhowell.structurestudio.loot.LootPayloads;
import com.ewanhowell.structurestudio.loot.LootTargets;
import com.ewanhowell.structurestudio.tracking.TrackingPayloads;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class Network {
  public static final String VERSION = "1";

  public record ToClient<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Consumer<T> handler) {}

  public record ToServer<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {}

  public static final List<ToClient<?>> TO_CLIENT = List.of(
    new ToClient<>(StudioWorldPayload.TYPE, StudioWorldPayload.STREAM_CODEC, payload -> StudioWorldPayload.clientInStudioWorld = payload.enabled()),
    new ToClient<>(LootPayloads.Info.TYPE, LootPayloads.Info.STREAM_CODEC, ClientLootState::info),
    new ToClient<>(LootPayloads.Tables.TYPE, LootPayloads.Tables.STREAM_CODEC, ClientLootState::tables),
    new ToClient<>(LootPayloads.Preview.TYPE, LootPayloads.Preview.STREAM_CODEC, ClientLootState::preview),
    new ToClient<>(EditorPayloads.Snapshot.TYPE, EditorPayloads.Snapshot.STREAM_CODEC, payload -> EntityEditorScreen.snapshot(payload)),
    new ToClient<>(TrackingPayloads.Unsaved.TYPE, TrackingPayloads.Unsaved.STREAM_CODEC, payload -> ClientTracking.unsaved(payload)),
    new ToClient<>(TrackingPayloads.Choices.TYPE, TrackingPayloads.Choices.STREAM_CODEC, payload -> ClientTracking.choices(payload)),
    new ToClient<>(TrackingPayloads.CleanupPrompt.TYPE, TrackingPayloads.CleanupPrompt.STREAM_CODEC, payload -> ClientTracking.cleanupPrompt(payload)),
    new ToClient<>(TrackingPayloads.Reopen.TYPE, TrackingPayloads.Reopen.STREAM_CODEC, payload -> ClientTracking.reopen()),
    new ToClient<>(FilterPayloads.Open.TYPE, FilterPayloads.Open.STREAM_CODEC, payload -> FilterScreen.open(payload)),
    new ToClient<>(SaveFolderPayloads.Name.TYPE, SaveFolderPayloads.Name.STREAM_CODEC, payload -> SaveFolderScreen.named(payload)),
    new ToClient<>(SaveFolderPayloads.Open.TYPE, SaveFolderPayloads.Open.STREAM_CODEC, payload -> SaveFolderScreen.open(payload))
  );

  public static final List<ToServer<?>> TO_SERVER = List.of(
    new ToServer<>(LootPayloads.Set.TYPE, LootPayloads.Set.STREAM_CODEC, LootTargets::set),
    new ToServer<>(LootPayloads.Roll.TYPE, LootPayloads.Roll.STREAM_CODEC, LootTargets::roll),
    new ToServer<>(EditorPayloads.Apply.TYPE, EditorPayloads.Apply.STREAM_CODEC, EntityEditor::apply),
    new ToServer<>(EditorPayloads.Move.TYPE, EditorPayloads.Move.STREAM_CODEC, EntityEditor::move),
    new ToServer<>(TrackingPayloads.CleanupConfirm.TYPE, TrackingPayloads.CleanupConfirm.STREAM_CODEC, Cleanup::confirmed),
    new ToServer<>(TrackingPayloads.CleanupSave.TYPE, TrackingPayloads.CleanupSave.STREAM_CODEC, Cleanup::saveAll),
    new ToServer<>(FilterPayloads.Pick.TYPE, FilterPayloads.Pick.STREAM_CODEC, Cleanup::filterPicked),
    new ToServer<>(TrackingPayloads.Discard.TYPE, TrackingPayloads.Discard.STREAM_CODEC, Discard::discard),
    new ToServer<>(SaveFolderPayloads.Pick.TYPE, SaveFolderPayloads.Pick.STREAM_CODEC, SaveFolder::picked)
  );
}
