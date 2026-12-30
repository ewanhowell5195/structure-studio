package com.ewanhowell.structurestudio.client;

import com.ewanhowell.structurestudio.tracking.TrackingPayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
//? if >=1.21.6 {
import net.minecraft.client.multiplayer.ClientLevel;
//?}
import net.minecraft.client.server.IntegratedServer;
//? if >=26.2 {
import net.minecraft.server.MinecraftServer;
//?}
import net.minecraft.server.commands.PublishCommand;
//? if <26.3 {
/*import net.minecraft.world.level.GameType;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelResource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ClientTracking {
  private static final Set<BlockPos> UNSAVED = new HashSet<>();
  private static boolean reopenPending;
  private static Lan lan;
  private static FilterScreen filterScreen;

  //? if >=26.3 {
  private record Lan(boolean commands, int port) {}
  //?} else {
  /*private record Lan(GameType gameType, boolean commands, int port) {}
  *///?}

  public static boolean isUnsaved(BlockPos pos) {
    return UNSAVED.contains(pos);
  }

  public static void reset() {
    UNSAVED.clear();
    reopenPending = false;
    filterScreen = null;
  }

  public static void unsaved(TrackingPayloads.Unsaved payload) {
    UNSAVED.clear();
    UNSAVED.addAll(payload.positions());
  }

  public static void choices(TrackingPayloads.Choices payload) {
    boolean sameName = payload.names().stream().allMatch(payload.name()::equals);
    int shared = sameName ? 0 : sharedFolder(payload.names());
    List<ListScreen.Row> rows = new ArrayList<>();
    for (int i = 0; i < payload.positions().size(); i++) {
      BlockPos pos = payload.positions().get(i);
      String name = payload.names().get(i);
      String text = sameName ? pos.toShortString() : Collections.frequency(payload.names(), name) > 1 ? name.substring(shared) + " (" + pos.toShortString() + ")" : name.substring(shared);
      Component label = payload.unsaved().get(i) ? Component.translatable("structure_studio.list.unsaved_position", text).withStyle(ChatFormatting.RED) : Component.literal(text);
      rows.add(new ListScreen.Row(label, Component.empty(), Component.translatable("structure_studio.list.teleport"), () -> teleport(name, pos)));
    }
    List<Component> before = List.of(Component.translatable(sameName ? "structure_studio.choices.message" : "structure_studio.choices.starts", payload.name()));
    Minecraft.getInstance().gui.setScreen(new ListScreen(Component.translatable("structure_studio.choices.title"), before, rows, List.of(), List.of(new ListScreen.Action(Component.translatable("gui.cancel"), ClientTracking::close))));
  }

  private static int sharedFolder(List<String> names) {
    String first = names.get(0);
    int end = first.lastIndexOf('/') + 1;
    for (String name : names) {
      while (end > 0 && !name.startsWith(first.substring(0, end))) end = first.lastIndexOf('/', end - 2) + 1;
    }
    return end;
  }

  public static void cleanupPrompt(TrackingPayloads.CleanupPrompt payload) {
    boolean unsaved = !payload.positions().isEmpty();
    boolean filtering = payload.filter().isPresent();
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.gui.screen() instanceof FilterScreen open) filterScreen = open;
    if (!filtering) filterScreen = null;
    List<ListScreen.Row> rows = new ArrayList<>();
    for (int i = 0; i < payload.positions().size(); i++) {
      BlockPos pos = payload.positions().get(i);
      String name = payload.names().get(i);
      int cut = Math.max(name.lastIndexOf('/'), name.indexOf(':')) + 1;
      rows.add(new ListScreen.Row(Component.literal(name.substring(cut) + " (" + pos.toShortString() + ")"), Component.literal(name.substring(0, cut)), Component.translatable("structure_studio.list.teleport"), () -> teleport(name, pos)));
    }
    List<Component> before = unsaved ? List.of(Component.translatable(payload.positions().size() == 1 ? "structure_studio.cleanup.unsaved_one" : "structure_studio.cleanup.unsaved", payload.positions().size()).withStyle(ChatFormatting.RED)) : List.of();
    List<Component> after = new ArrayList<>();
    after.add(Component.translatable(!filtering ? "structure_studio.cleanup.message" : payload.filter().get().isEmpty() ? "structure_studio.cleanup.filter_all" : "structure_studio.cleanup.filter"));
    after.add(Component.translatable(payload.dedicated() ? "structure_studio.cleanup.server" : "structure_studio.cleanup.singleplayer").withStyle(payload.dedicated() ? ChatFormatting.GOLD : ChatFormatting.GRAY));
    List<ListScreen.Action> actions = new ArrayList<>();
    if (unsaved) actions.add(new ListScreen.Action(Component.translatable("structure_studio.cleanup.save_all"), () -> ClientPlatform.sendToServer(new TrackingPayloads.CleanupSave(payload.filter()))));
    actions.add(new ListScreen.Action(Component.translatable((filtering ? "structure_studio.cleanup.regenerate" : "structure_studio.cleanup.confirm") + (unsaved ? "_anyway" : "")), () -> {
      close();
      ClientPlatform.sendToServer(new TrackingPayloads.CleanupConfirm(payload.filter()));
    }));
    Screen back = filterScreen;
    actions.add(new ListScreen.Action(Component.translatable("gui.cancel"), () -> minecraft.gui.setScreen(back)));
    minecraft.gui.setScreen(new ListScreen(Component.translatable(filtering ? "structure_studio.cleanup.filter_title" : "structure_studio.cleanup.title"), before, rows, after, actions));
  }

  public static void reopen() {
    reopenPending = true;
  }

  public static void tick() {
    Minecraft minecraft = Minecraft.getInstance();
    if (lan != null && minecraft.player != null && minecraft.getSingleplayerServer() != null) republish(minecraft);
    if (!reopenPending) return;
    reopenPending = false;
    reopenWorld(minecraft);
  }

  private static void republish(Minecraft minecraft) {
    Lan published = lan;
    lan = null;
    //? if >=26.3 {
    boolean success = minecraft.getSingleplayerServer().publishServer(MinecraftServer.MultiplayerScope.LAN, published.commands(), published.port());
    //?} else if >=26.2 {
    /*boolean success = minecraft.getSingleplayerServer().publishServer(MinecraftServer.MultiplayerScope.LAN, published.gameType(), published.commands(), published.port());
    *///?} else {
    /*boolean success = minecraft.getSingleplayerServer().publishServer(published.gameType(), published.commands(), published.port());
    *///?}
    minecraft.gui.hud.getChat().addClientSystemMessage(success ? PublishCommand.getSuccessMessage(published.port()) : Component.translatable("commands.publish.failed"));
    minecraft.updateTitle();
  }

  private static void reopenWorld(Minecraft minecraft) {
    IntegratedServer server = minecraft.getSingleplayerServer();
    if (server == null || minecraft.level == null) return;
    //? if >=26.3 {
    lan = server.isPublished() ? new Lan(server.getGuestCommandAccess(), server.getPort()) : null;
    //?} else {
    /*lan = server.isPublished() ? new Lan(server.getForcedGameType(), server.getPlayerList().isAllowCommandsForAllPlayers(), server.getPort()) : null;
    *///?}
    String levelId = server.getWorldPath(LevelResource.ROOT).normalize().getFileName().toString();
    //? if >=1.21.6 {
    minecraft.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
    minecraft.disconnect(new GenericMessageScreen(Component.translatable("structure_studio.cleanup.working")), false);
    //?} else {
    /*minecraft.level.disconnect();
    minecraft.disconnect(new GenericMessageScreen(Component.translatable("structure_studio.cleanup.working")));
    *///?}
    minecraft.createWorldOpenFlows().openWorld(levelId, () -> minecraft.gui.setScreen(new TitleScreen()));
  }

  private static void teleport(String name, BlockPos pos) {
    close();
    command("structurestudio tp structure " + name + " " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
  }

  private static void close() {
    Minecraft.getInstance().gui.setScreen(null);
  }

  private static void command(String command) {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.player != null) minecraft.player.connection.sendCommand(command);
  }
}
