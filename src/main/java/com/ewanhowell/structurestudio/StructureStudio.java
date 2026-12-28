package com.ewanhowell.structurestudio;

import com.ewanhowell.structurestudio.folder.SaveFolder;
import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
//? if >=1.21.11 {
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.gamerules.GameRules;
//?} else {
/*import net.minecraft.world.level.GameRules;
*///?}
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
//? if >=1.21.9 {
import net.minecraft.world.level.storage.LevelData;
//?}

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public final class StructureStudio {
  public static final String ID = "structure_studio";
  private static final Set<Entity> RIDDEN = Collections.newSetFromMap(new WeakHashMap<>());

  public static Identifier id(String name) {
    return Identifier.fromNamespaceAndPath(ID, name);
  }

  public static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String name) {
    return new CustomPacketPayload.Type<>(id(name));
  }

  public static void playerLoggedIn(ServerPlayer player) {
    Cleanup.loggedIn(player);
    UnsavedTracker.loggedIn(player);
    if (generator(overworld(player)) == null) return;
    if (player.gameMode.getGameModeForPlayer() != GameType.CREATIVE) player.setGameMode(GameType.CREATIVE);
    if (Platform.canSend(player, StudioWorldPayload.TYPE)) Platform.send(player, new StudioWorldPayload(true));
    SaveFolder.loggedIn(player);
  }

  public static ServerLevel level(ServerPlayer player) {
    //? if >=1.21.6 {
    return player.level();
    //?} else {
    /*return player.serverLevel();
    *///?}
  }

  public static ServerLevel overworld(ServerPlayer player) {
    return level(player).getServer().overworld();
  }

  public static boolean gamemaster(Player player) {
    //? if >=1.21.11 {
    return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    //?} else {
    /*return player.hasPermissions(2);
    *///?}
  }

  public static StructureStudioGenerator generator(Level level) {
    if (level instanceof ServerLevel serverLevel && serverLevel.getChunkSource().getGenerator() instanceof StructureStudioGenerator generator) return generator;
    return null;
  }

  public static void levelLoad(LevelAccessor level) {
    if (level instanceof ServerLevel serverLevel && serverLevel.dimension() == Level.OVERWORLD && generator(serverLevel) instanceof StructureStudioGenerator generator) generator.init(serverLevel);
  }

  public static void serverStarted(MinecraftServer server) {
    ServerLevel level = server.overworld();
    if (generator(level) == null) return;
    LayoutData data = LayoutData.get(level);
    if (data.configured) return;
    GameRules rules = level.getGameRules();
    server.setDefaultGameType(GameType.CREATIVE);
    server.setDifficulty(Difficulty.NORMAL, true);
    server.setDifficultyLocked(true);
    //? if >=1.21.11 {
    rules.set(GameRules.RANDOM_TICK_SPEED, 0, server);
    rules.set(GameRules.RESPAWN_RADIUS, 0, server);
    rules.set(GameRules.SPAWN_MOBS, false, server);
    rules.set(GameRules.ADVANCE_TIME, false, server);
    rules.set(GameRules.ADVANCE_WEATHER, false, server);
    rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 0, server);
    rules.set(GameRules.MOB_GRIEFING, false, server);
    rules.set(GameRules.SPAWN_PATROLS, false, server);
    rules.set(GameRules.SPAWN_WANDERING_TRADERS, false, server);
    rules.set(GameRules.SPAWN_WARDENS, false, server);
    //?} else {
    /*rules.getRule(GameRules.RULE_RANDOMTICKING).set(0, server);
    rules.getRule(GameRules.RULE_SPAWN_RADIUS).set(0, server);
    rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
    rules.getRule(GameRules.RULE_DAYLIGHT).set(false, server);
    rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
    rules.getRule(GameRules.RULE_DOFIRETICK).set(false, server);
    rules.getRule(GameRules.RULE_MOBGRIEFING).set(false, server);
    rules.getRule(GameRules.RULE_DO_PATROL_SPAWNING).set(false, server);
    rules.getRule(GameRules.RULE_DO_TRADER_SPAWNING).set(false, server);
    rules.getRule(GameRules.RULE_DO_WARDEN_SPAWNING).set(false, server);
    *///?}
    //? if >=26.1 {
    server.clockManager().setTotalTicks(level.dimensionType().defaultClock().orElseThrow(), 6000);
    //?} else {
    /*level.setDayTime(6000);
    *///?}
    //? if >=1.21.9 {
    level.setRespawnData(LevelData.RespawnData.of(level.dimension(), new BlockPos(-4, StructureStudioGenerator.FLOOR_Y + 1, -4), 0, 0));
    //?} else {
    /*level.setDefaultSpawnPos(new BlockPos(-4, StructureStudioGenerator.FLOOR_Y + 1, -4), 0);
    *///?}
    data.configured = true;
    data.setDirty();
  }

  public static void teleport(ServerPlayer player, ServerLevel level, double x, double y, double z, float yRot, float xRot) {
    //? if >=1.21.2 {
    player.teleportTo(level, x, y, z, Set.of(), yRot, xRot, true);
    //?} else {
    /*player.teleportTo(level, x, y, z, yRot, xRot);
    *///?}
    if (player.getAbilities().mayfly && !player.getAbilities().flying) {
      player.getAbilities().flying = true;
      player.onUpdateAbilities();
    }
  }

  public static void moveBy(ServerPlayer player, ServerLevel level, BlockPos delta) {
    teleport(player, level, player.getX() + delta.getX(), player.getY() + delta.getY(), player.getZ() + delta.getZ(), player.getYRot(), player.getXRot());
  }

  public static boolean keepsMob(Entity entity) {
    return generator(entity.level()) != null;
  }

  public static boolean skipsTick(Entity entity) {
    if (entity instanceof Player || entity instanceof ItemEntity || generator(entity.level()) == null) return false;
    if (entity.isVehicle()) {
      RIDDEN.add(entity);
      return false;
    }
    return !RIDDEN.remove(entity);
  }
}
