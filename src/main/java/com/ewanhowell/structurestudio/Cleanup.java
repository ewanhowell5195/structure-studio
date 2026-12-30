package com.ewanhowell.structurestudio;

import com.ewanhowell.structurestudio.filter.FilterPayloads;
import com.ewanhowell.structurestudio.filter.KeptStructures;
import com.ewanhowell.structurestudio.filter.StructureFilter;
import com.ewanhowell.structurestudio.filter.WorldFilter;
import com.ewanhowell.structurestudio.folder.SaveFolder;
import com.ewanhowell.structurestudio.loot.LootMemory;
import com.ewanhowell.structurestudio.tracking.StructureIndex;
import com.ewanhowell.structurestudio.tracking.TrackingPayloads;
import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import com.mojang.logging.LogUtils;
//? if >=26.4 {
import net.minecraft.commands.CommandPermissionLevels;
//?}
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class Cleanup {
  private static final Logger LOGGER = LogUtils.getLogger();
  private static final String MARKER = "structure_studio_cleanup";
  private static final String EPOCH = "structure_studio_epoch";
  private static final List<String> FOLDERS = List.of("region", "entities", "poi");
  private static final List<String> DATA = List.of(LayoutData.NAME, StructureIndex.NAME, LootMemory.NAME);

  static final int CONFIRM_SECONDS = 30;

  private static final Map<String, Long> WARNED = new HashMap<>();
  private static int epoch;

  public static void aboutToStart(MinecraftServer server) {
    UnsavedTracker.reset();
    SaveFolder.reset();
    WARNED.clear();
    Path root = server.getWorldPath(LevelResource.ROOT).normalize();
    epoch = readEpoch(root);
    Path marker = root.resolve(MARKER);
    if (!Files.exists(marker)) return;
    LOGGER.info("Cleaning up Structure Studio world {}", root);
    try {
      Path overworld = DimensionType.getStorageFolder(Level.OVERWORLD, root);
      for (String name : FOLDERS) delete(overworld.resolve(name));
      for (String name : DATA) delete(dataFile(overworld, name));
      String filter = Files.readString(marker);
      if (!filter.isEmpty()) {
        delete(dataFile(overworld, KeptStructures.NAME));
        WorldFilter.write(root, filter);
      }
      epoch++;
      Files.writeString(root.resolve(EPOCH), Integer.toString(epoch));
      Files.delete(marker);
    } catch (IOException exception) {
      throw new UncheckedIOException("Structure Studio cleanup failed in " + root, exception);
    }
  }

  public static void loggedIn(ServerPlayer player) {
    ServerLevel level = StructureStudio.overworld(player);
    if (StructureStudio.generator(level) == null || Platform.epoch(player) == epoch) return;
    Platform.epoch(player, epoch);
    //? if >=1.21.9 {
    BlockPos spawn = level.getRespawnData().pos();
    float yaw = level.getRespawnData().yaw();
    //?} else {
    /*BlockPos spawn = level.getSharedSpawnPos();
    float yaw = level.getSharedSpawnAngle();
    *///?}
    StructureStudio.teleport(player, level, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, yaw, 0);
  }

  public static void filterPicked(FilterPayloads.Pick payload, ServerPlayer player) {
    if (allowed(player, Optional.of(payload.filter()))) prompt(player, Optional.of(payload.filter()));
  }

  public static void saveAll(TrackingPayloads.CleanupSave payload, ServerPlayer player) {
    if (!allowed(player, payload.filter())) return;
    StudioCommands.saveAll(player.createCommandSourceStack(), StructureStudio.overworld(player));
    prompt(player, payload.filter());
  }

  public static void confirmed(TrackingPayloads.CleanupConfirm payload, ServerPlayer player) {
    if (allowed(player, payload.filter())) run(StructureStudio.level(player).getServer(), payload.filter());
  }

  private static boolean allowed(ServerPlayer player, Optional<StructureFilter> filter) {
    Predicate<CommandSourceStack> owner = Commands.hasPermission(CommandPermissionLevels.LEVEL_OWNERS);
    return owner.test(player.createCommandSourceStack()) && StructureStudio.generator(StructureStudio.overworld(player)) != null && (filter.isEmpty() || SaveFolder.isHost(player));
  }

  public static void prompt(ServerPlayer player, Optional<StructureFilter> filter) {
    ServerLevel level = StructureStudio.overworld(player);
    List<StructureIndex.Entry> unsaved = UnsavedTracker.unsaved(level);
    Platform.send(player, new TrackingPayloads.CleanupPrompt(unsaved.stream().map(entry -> entry.name).toList(), unsaved.stream().map(entry -> entry.pos).toList(), level.getServer().isDedicatedServer(), filter));
  }

  static boolean confirms(String name) {
    long now = System.nanoTime();
    Long warned = WARNED.put(name, now);
    return warned != null && now - warned <= TimeUnit.SECONDS.toNanos(CONFIRM_SECONDS);
  }

  public static void run(MinecraftServer server, Optional<StructureFilter> filter) {
    Path root = server.getWorldPath(LevelResource.ROOT).normalize();
    try {
      Files.writeString(root.resolve(MARKER), filter.map(WorldFilter::encode).orElse(""));
    } catch (IOException exception) {
      throw new UncheckedIOException("could not mark " + root + " for cleanup", exception);
    }
    if (server.isDedicatedServer()) {
      server.getPlayerList().broadcastSystemMessage(Component.literal("The server is stopping to clean up the Structure Studio world. Start it again to finish."), false);
      server.halt(false);
      return;
    }
    if (server.isPublished()) server.getPlayerList().broadcastSystemMessage(Component.literal("The host is reopening the world to clean it up. Rejoin in a moment."), false);
    for (ServerPlayer player : server.getPlayerList().getPlayers()) {
      if (server.isSingleplayerOwner(player.nameAndId())) Platform.send(player, new TrackingPayloads.Reopen());
    }
  }

  private static Path dataFile(Path dimension, String name) {
    //? if >=26.1 {
    return dimension.resolve("data").resolve(StructureStudio.ID).resolve(name + ".dat");
    //?} else {
    /*return dimension.resolve("data").resolve(name + ".dat");
    *///?}
  }

  private static int readEpoch(Path root) {
    Path file = root.resolve(EPOCH);
    if (!Files.exists(file)) return 0;
    try {
      return Integer.parseInt(Files.readString(file).trim());
    } catch (IOException exception) {
      throw new UncheckedIOException("could not read " + file, exception);
    }
  }

  private static void delete(Path path) throws IOException {
    if (!Files.exists(path)) return;
    if (!Files.isDirectory(path)) {
      Files.delete(path);
      return;
    }
    try (Stream<Path> walk = Files.walk(path)) {
      for (Path file : walk.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
    }
  }
}
