package com.ewanhowell.structurestudio;

import com.ewanhowell.structurestudio.filter.FilterPayloads;
import com.ewanhowell.structurestudio.folder.SaveFolder;
import com.ewanhowell.structurestudio.folder.SaveFolderPayloads;
import com.ewanhowell.structurestudio.tracking.StructureIndex;
import com.ewanhowell.structurestudio.tracking.TrackingPayloads;
import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
//? if >=26.4 {
import net.minecraft.commands.CommandPermissionLevels;
//?}
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
//? if >=26.4 {
import net.minecraft.commands.suggestions.SerializableCustomSuggestion;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestLiteralString;
import net.minecraft.commands.suggestions.SuggestionProviders;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.properties.StructureMode;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class StudioCommands {
  // not "template": on 26.4.1 that leaves tp structure without suggestions too
  private static final String LOCATE_ARGUMENT = "structure_template";
  private static final Pattern TEMPLATE_AT = Pattern.compile("(\\S+) (-?\\d+) (-?\\d+) (-?\\d+)");
  private static final String WORLD_FOLDER = "world";
  private static final String NOTHING_UNSAVED = "No structures have unsaved changes";
  private static final DynamicCommandExceptionType STRUCTURE_NOT_FOUND = new DynamicCommandExceptionType(name -> Component.translatable("commands.locate.structure.not_found", name));

  public static void register(CommandDispatcher<CommandSourceStack> dispatcher, Commands.CommandSelection selection) {
    LiteralArgumentBuilder<CommandSourceStack> folder = Commands.literal("folder")
      .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_OWNERS))
      .executes(StudioCommands::showFolder);
    if (selection == Commands.CommandSelection.DEDICATED) folder.then(Commands.argument("path", StringArgument.greedyString()).executes(StudioCommands::setFolder));
    dispatcher.register(Commands.literal("structurestudio")
      .then(Commands.literal("tp")
        .then(Commands.literal("structure")
          .then(idArgument("template", StudioCommands::templateNames)
            .executes(StudioCommands::tpStructure)))
        .then(Commands.literal("group")
          .then(idArgument("group", StudioCommands::groupNames)
            .executes(StudioCommands::tpGroup))))
      .then(Commands.literal("unsaved")
        .executes(StudioCommands::listUnsaved))
      .then(Commands.literal("saveall")
        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
        .executes(StudioCommands::saveAll))
      .then(folder)
      .then(Commands.literal("filter")
        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_OWNERS))
        .executes(StudioCommands::changeFilter))
      .then(Commands.literal("cleanup")
        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_OWNERS))
        .executes(StudioCommands::cleanup)));
    dispatcher.register(Commands.literal("locate")
      .then(Commands.literal("structure")
        .then(locateArgument())));
  }

  private static RequiredArgumentBuilder<CommandSourceStack, String> idArgument(String name, Function<ServerLevel, Stream<String>> ids) {
    //? if >=26.4 {
    return Commands.argument(name, StringArgument.greedyString()).suggests(SuggestionProviders.serverOnly((server, context, builder) -> suggest(server, ids, builder)));
    //?} else {
    /*return Commands.argument(name, StringArgument.greedyString()).suggests((context, builder) -> suggest(context.getSource().getServer(), ids, builder));
    *///?}
  }

  // the client drops its pending suggestion request when it sends another, and vanilla's structure argument already sends one
  private static ArgumentCommandNode<CommandSourceStack, String> locateArgument() {
    //? if >=26.4 {
    ServerOnlyCustomSuggestion suggestions = new ServerOnlyCustomSuggestion() {
      @Override
      public CompletableFuture<Suggestions> generate(MinecraftServer server, CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
        return suggest(server, StudioCommands::templateNames, builder);
      }

      @Override
      public SerializableCustomSuggestion serializable() {
        return new SuggestLiteralString(List.of());
      }
    };
    return Commands.argument(LOCATE_ARGUMENT, StringArgument.greedyString()).suggests(suggestions.toBrigadier()).executes(StudioCommands::locateTemplate).build();
    //?} else {
    /*return new ArgumentCommandNode<>(LOCATE_ARGUMENT, StringArgument.greedyString(), StudioCommands::locateTemplate, source -> true, null, null, false, null) {
      @Override
      public CompletableFuture<Suggestions> listSuggestions(CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        return suggest(context.getSource().getServer(), StudioCommands::templateNames, builder);
      }
    };
    *///?}
  }

  private static CompletableFuture<Suggestions> suggest(MinecraftServer server, Function<ServerLevel, Stream<String>> ids, SuggestionsBuilder builder) {
    ServerLevel level = server.overworld();
    if (StructureStudio.generator(level) == null) return builder.buildFuture();
    String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
    ids.apply(level).filter(id -> id.startsWith(typed) || matchesName(typed, id.substring(id.indexOf(':') + 1))).forEach(builder::suggest);
    return builder.buildFuture();
  }

  private static boolean matchesName(String typed, String name) {
    return typed.length() > 1 ? name.contains(typed) : SuggestionContext.matchesSubStr(typed, name);
  }

  private static Stream<String> templateNames(ServerLevel level) {
    Stream<String> placed = StructureStudio.generator(level).cells().stream().map(cell -> cell.id().toString());
    return Stream.concat(placed, StructureIndex.get(level).entries().stream().map(entry -> entry.name)).distinct().sorted();
  }

  private static Stream<String> groupNames(ServerLevel level) {
    return StructureStudio.generator(level).labels().stream().map(StructureStudioGenerator.Label::text);
  }

  private static int tpStructure(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    ServerLevel level = requireLevel(context.getSource());
    if (level == null) return 0;
    String typed = StringArgument.getString(context, "template");
    Matcher at = TEMPLATE_AT.matcher(typed);
    if (at.matches()) return tpStructureAt(context.getSource(), level, withNamespace(at.group(1)), new BlockPos(Integer.parseInt(at.group(2)), Integer.parseInt(at.group(3)), Integer.parseInt(at.group(4))));
    return teleportToTemplate(context.getSource(), level, withNamespace(typed));
  }

  private static int tpStructureAt(CommandSourceStack source, ServerLevel level, String name, BlockPos pos) throws CommandSyntaxException {
    if (!structureBlocks(level, name).contains(pos)) {
      source.sendFailure(Component.literal("No structure called " + name + " at " + pos.toShortString()));
      return 0;
    }
    teleport(source.getPlayerOrException(), level, structureBox(level, pos));
    return 1;
  }

  private static int locateTemplate(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    String name = withNamespace(StringArgument.getString(context, LOCATE_ARGUMENT));
    ServerLevel level = context.getSource().getServer().overworld();
    if (StructureStudio.generator(level) == null) throw STRUCTURE_NOT_FOUND.create(name);
    return teleportToTemplate(context.getSource(), level, name);
  }

  public static int teleportToTemplate(CommandSourceStack source, ServerLevel level, String name) throws CommandSyntaxException {
    String template = structureBlocks(level, name).isEmpty() ? firstInFolder(level, name).orElse(name) : name;
    return teleportToTemplates(source, level, template, List.of(template));
  }

  private static Optional<String> firstInFolder(ServerLevel level, String folder) {
    String prefix = folder.endsWith("/") ? folder : folder + "/";
    return templateNames(level).filter(name -> name.startsWith(prefix) && !structureBlocks(level, name).isEmpty()).findFirst();
  }

  public static int teleportToTemplates(CommandSourceStack source, ServerLevel level, String name, Collection<String> templates) throws CommandSyntaxException {
    List<String> names = new ArrayList<>();
    List<BlockPos> positions = new ArrayList<>();
    for (String template : templates) {
      for (BlockPos pos : structureBlocks(level, template)) {
        names.add(template);
        positions.add(pos);
      }
    }
    if (positions.isEmpty()) {
      source.sendFailure(Component.literal("No structure called " + name));
      return 0;
    }
    ServerPlayer player = source.getPlayerOrException();
    if (positions.size() == 1) {
      teleport(player, level, structureBox(level, positions.get(0)));
      return 1;
    }
    StructureIndex index = StructureIndex.get(level);
    if (Platform.canSend(player, TrackingPayloads.Choices.TYPE)) {
      List<Boolean> unsaved = positions.stream().map(pos -> index.entry(pos) != null && index.entry(pos).unsaved).toList();
      Platform.send(player, new TrackingPayloads.Choices(name, names, positions, unsaved));
      return 1;
    }
    source.sendSystemMessage(Component.literal(positions.size() + (templates.size() == 1 ? " structure blocks are called " : " structure blocks can start ") + name + ":"));
    for (int i = 0; i < positions.size(); i++) source.sendSystemMessage(blockLink(names.get(i), positions.get(i)));
    return 1;
  }

  private static int tpGroup(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    ServerLevel level = requireLevel(context.getSource());
    if (level == null) return 0;
    return teleportToGroup(context.getSource(), level, withNamespace(StringArgument.getString(context, "group")));
  }

  public static int teleportToGroup(CommandSourceStack source, ServerLevel level, String name) throws CommandSyntaxException {
    StructureStudioGenerator.Label label = StructureStudio.generator(level).labels().stream().filter(l -> l.text().equals(name)).findFirst().orElse(null);
    if (label == null) {
      source.sendFailure(Component.literal("No group called " + name));
      return 0;
    }
    StructureStudio.teleport(source.getPlayerOrException(), level, label.pos().getX() + 0.5, label.pos().getY() + 2, label.pos().getZ() - 8, -30, 20);
    return 1;
  }

  private static int listUnsaved(CommandContext<CommandSourceStack> context) {
    ServerLevel level = requireLevel(context.getSource());
    if (level == null) return 0;
    List<StructureIndex.Entry> unsaved = UnsavedTracker.unsaved(level);
    if (unsaved.isEmpty()) {
      context.getSource().sendSystemMessage(Component.literal(NOTHING_UNSAVED));
      return 0;
    }
    sendUnsaved(context.getSource(), unsaved);
    return unsaved.size();
  }

  private static void sendUnsaved(CommandSourceStack source, List<StructureIndex.Entry> unsaved, ChatFormatting... style) {
    source.sendSystemMessage(Component.literal(unsaved.size() == 1 ? "1 structure has unsaved changes:" : unsaved.size() + " structures have unsaved changes:").withStyle(style));
    for (StructureIndex.Entry entry : unsaved) source.sendSystemMessage(blockLink(entry.name, entry.pos));
  }

  private static int saveAll(CommandContext<CommandSourceStack> context) {
    ServerLevel level = requireLevel(context.getSource());
    return level == null ? 0 : saveAll(context.getSource(), level);
  }

  static int saveAll(CommandSourceStack source, ServerLevel level) {
    List<StructureIndex.Entry> unsaved = UnsavedTracker.unsaved(level);
    if (unsaved.isEmpty()) {
      source.sendSystemMessage(Component.literal(NOTHING_UNSAVED));
      return 0;
    }
    int saved = 0;
    List<String> failed = new ArrayList<>();
    for (StructureIndex.Entry entry : unsaved) {
      UnsavedTracker.load(level, entry.box());
      if (level.getBlockEntity(entry.pos) instanceof StructureBlockEntity blockEntity && blockEntity.getMode() == StructureMode.SAVE && blockEntity.saveStructure()) saved++;
      else failed.add(entry.name);
    }
    source.sendSystemMessage(Component.literal("Saved " + saved + (saved == 1 ? " structure" : " structures")));
    if (!failed.isEmpty()) source.sendFailure(Component.literal("Could not save " + String.join(", ", failed)));
    return saved;
  }

  private static boolean canSetFolder(CommandSourceStack source) {
    ServerPlayer player = source.getPlayer();
    if (player == null ? source.getEntity() == null : SaveFolder.isHost(player)) return true;
    source.sendFailure(Component.literal(source.getServer().isDedicatedServer() ? "The save folder can only be set from the server console" : "Only the host can set the save folder"));
    return false;
  }

  private static int showFolder(CommandContext<CommandSourceStack> context) {
    CommandSourceStack source = context.getSource();
    if (requireLevel(source) == null || !canSetFolder(source)) return 0;
    if (source.getPlayer() instanceof ServerPlayer player && Platform.canSend(player, SaveFolderPayloads.Open.TYPE)) SaveFolder.prompt(player);
    else source.sendSystemMessage(Component.literal(SaveFolder.active() == null ? "Structures save to this world" : "Structures save to " + SaveFolder.active().path()));
    return 1;
  }

  private static int setFolder(CommandContext<CommandSourceStack> context) {
    if (requireLevel(context.getSource()) == null || !canSetFolder(context.getSource())) return 0;
    String path = StringArgument.getString(context, "path");
    return SaveFolder.set(context.getSource().getServer(), path.equals(WORLD_FOLDER) ? "" : path, false, context.getSource()::sendSystemMessage) ? 1 : 0;
  }

  private static int changeFilter(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    CommandSourceStack source = context.getSource();
    ServerPlayer player = source.getPlayerOrException();
    if (requireLevel(source) == null) return 0;
    if (!SaveFolder.isHost(player)) {
      source.sendFailure(Component.literal(source.getServer().isDedicatedServer() ? "The filter can only be changed in singleplayer" : "Only the host can change the filter"));
      return 0;
    }
    Platform.send(player, new FilterPayloads.Open(StructureStudio.generator(source.getServer().overworld()).filter()));
    return 1;
  }

  private static int cleanup(CommandContext<CommandSourceStack> context) {
    CommandSourceStack source = context.getSource();
    ServerLevel level = requireLevel(source);
    if (level == null) return 0;
    if (source.getPlayer() instanceof ServerPlayer player && Platform.canSend(player, TrackingPayloads.CleanupPrompt.TYPE)) {
      Cleanup.prompt(player, Optional.empty());
      return 1;
    }
    if (Cleanup.confirms(source.getTextName())) {
      Cleanup.run(source.getServer(), Optional.empty());
      return 1;
    }
    List<StructureIndex.Entry> unsaved = UnsavedTracker.unsaved(level);
    if (!unsaved.isEmpty()) sendUnsaved(source, unsaved, ChatFormatting.RED);
    String warning = source.getServer().isDedicatedServer() ? "This stops the server, and it has to be started again to finish." : "This closes and reopens the world.";
    source.sendSystemMessage(Component.literal("Cleanup regenerates the world. Anything not saved to a structure file is lost. " + warning + " Run this again within " + Cleanup.CONFIRM_SECONDS + " seconds to go ahead."));
    return 1;
  }

  public static List<BlockPos> structureBlocks(ServerLevel level, String name) {
    Set<BlockPos> positions = new LinkedHashSet<>();
    for (StructureStudioGenerator.Cell cell : StructureStudio.generator(level).cells()) if (cell.id().toString().equals(name)) positions.add(cell.structureBlock());
    for (StructureIndex.Entry entry : StructureIndex.get(level).named(name)) positions.add(entry.pos);
    positions.removeIf(pos -> {
      StructureIndex.Entry entry = StructureIndex.get(level).entry(pos);
      return entry != null && !entry.name.equals(name);
    });
    return new ArrayList<>(positions);
  }

  private static BoundingBox structureBox(ServerLevel level, BlockPos pos) {
    StructureIndex.Entry entry = StructureIndex.get(level).entry(pos);
    if (entry != null) return entry.box();
    StructureStudioGenerator.Cell cell = StructureStudio.generator(level).cellAt(pos);
    return cell == null ? null : cell.box();
  }

  private static void teleport(ServerPlayer player, ServerLevel level, BoundingBox box) {
    double x = box.minX() + box.getXSpan() / 2.0;
    double y = box.minY() + box.getYSpan() / 2.0;
    StructureStudio.teleport(player, level, x, y, box.minZ() - 6, 0, 15);
  }

  private static MutableComponent blockLink(String name, BlockPos pos) {
    String command = "/structurestudio tp structure " + name + " " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
    return Component.literal(" " + name + " (" + pos.toShortString() + ")").withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA).withClickEvent(new ClickEvent.RunCommand(command)).withHoverEvent(new HoverEvent.ShowText(Component.literal("Teleport"))));
  }

  private static String withNamespace(String id) {
    return id.indexOf(':') < 0 ? "minecraft:" + id : id;
  }

  private static ServerLevel requireLevel(CommandSourceStack source) {
    ServerLevel level = source.getServer().overworld();
    if (StructureStudio.generator(level) != null) return level;
    source.sendFailure(Component.literal("This is not a Structure Studio world"));
    return null;
  }
}
