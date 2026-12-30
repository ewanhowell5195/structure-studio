package com.ewanhowell.structurestudio.folder;

import com.ewanhowell.structurestudio.Platform;
import com.ewanhowell.structurestudio.StructureStudio;
import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

public final class SaveFolder {
  private static final Logger LOGGER = LogUtils.getLogger();
  private static final String FILE = "structure_studio_folder";
  private static final String EXTENSION = ".nbt";
  //? if >=26.1 {
  private static final String WORLD_FOLDER = "structure";
  //?} else {
  /*private static final String WORLD_FOLDER = "structures";
  *///?}

  public record Folder(Path path) {
    public boolean mod() {
      int names = path.getNameCount();
      return names > 3 && path.endsWith("resources") && path.getName(names - 3).toString().equals("src");
    }

    public String name() {
      return path.getName(path.getNameCount() - (mod() ? 4 : 1)).toString();
    }

    public List<Identifier> structures() {
      return list(path.resolve("data"), "structure");
    }

    public boolean has(Identifier id) {
      Path file = file(id);
      return file != null && Files.isRegularFile(file);
    }

    public Optional<StructureTemplate> load(Identifier id) {
      Path file = file(id);
      try (InputStream stream = Files.newInputStream(file)) {
        return Optional.of(read(stream));
      } catch (Exception exception) {
        LOGGER.error("Couldn't load structure from {}", file, exception);
        return Optional.empty();
      }
    }

    private Path file(Identifier id) {
      Path root = path.resolve("data").resolve(id.getNamespace()).resolve("structure");
      Path file = root.resolve(id.getPath() + EXTENSION);
      return file.normalize().equals(file) && file.startsWith(root) ? file : null;
    }
  }

  private static volatile Folder active;

  public static Optional<Folder> find(String text) {
    String trimmed = text.strip();
    if (trimmed.length() > 1 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) trimmed = trimmed.substring(1, trimmed.length() - 1);
    Path path;
    try {
      path = Path.of(trimmed).normalize();
    } catch (InvalidPathException exception) {
      return Optional.empty();
    }
    if (!path.isAbsolute() || path.getNameCount() == 0) return Optional.empty();
    Path resources = path.resolve("src").resolve("main").resolve("resources");
    if (Files.isDirectory(resources)) return Optional.of(new Folder(resources));
    Folder folder = new Folder(path);
    if (!Files.isDirectory(path) || !folder.mod() && !Files.isRegularFile(path.resolve("pack.mcmeta"))) return Optional.empty();
    return Optional.of(folder);
  }

  public static void reset() {
    active = null;
  }

  public static void open(MinecraftServer server, String initial) {
    Path root = root(server);
    Path file = root.resolve(FILE);
    try {
      String text = Files.exists(file) ? Files.readString(file).strip() : initial;
      if (text.isEmpty()) return;
      active = new Folder(root.resolve(text));
    } catch (IOException exception) {
      throw new UncheckedIOException("could not read " + file, exception);
    }
    if (missing()) LOGGER.warn("The Structure Studio save folder {} is missing", active.path());
    reload(server);
  }

  public static Folder active() {
    return active;
  }

  public static String name() {
    Folder folder = active;
    return folder == null ? "" : folder.name();
  }

  private static boolean missing() {
    return active != null && !Files.isDirectory(active.path());
  }

  public static Stream<Identifier> structures() {
    Folder folder = active;
    return folder == null ? Stream.empty() : folder.structures().stream();
  }

  public static boolean has(Identifier id) {
    Folder folder = active;
    return folder != null && folder.has(id);
  }

  public static Optional<StructureTemplate> load(Identifier id) {
    return active.load(id);
  }

  public static StructureTemplate read(InputStream stream) throws IOException {
    CompoundTag tag = NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap());
    CompoundTag updated = DataFixTypes.STRUCTURE.updateToCurrentVersion(DataFixers.getDataFixer(), tag, NbtUtils.getDataVersion(tag, 500));
    //? if >=26.4 {
    return StructureTemplate.load(BuiltInRegistries.BLOCK, updated);
    //?} else if >=1.21.2 {
    /*StructureTemplate template = new StructureTemplate();
    template.load(BuiltInRegistries.BLOCK, updated);
    return template;
    *///?} else {
    /*StructureTemplate template = new StructureTemplate();
    template.load(BuiltInRegistries.BLOCK.asLookup(), updated);
    return template;
    *///?}
  }

  public static boolean save(Identifier id, StructureTemplate template) {
    Path file = active.file(id);
    if (file == null) {
      LOGGER.error("{} is not a valid path for a structure", id);
      return false;
    }
    if (missing()) {
      LOGGER.error("Couldn't save {}, the save folder {} is missing", id, active.path());
      return false;
    }
    try {
      Files.createDirectories(file.getParent());
      NbtIo.writeCompressed(template.save(new CompoundTag()), file);
      return true;
    } catch (IOException exception) {
      LOGGER.error("Couldn't save structure to {}", file, exception);
      return false;
    }
  }

  public static void loggedIn(ServerPlayer player) {
    if (Platform.canSend(player, SaveFolderPayloads.Name.TYPE)) Platform.send(player, new SaveFolderPayloads.Name(name()));
    if (missing() && isHost(player)) player.sendSystemMessage(Component.literal("The save folder " + active.path() + " is missing, so saving will not work. Run /structurestudio folder to pick another.").withStyle(ChatFormatting.RED), false);
  }

  public static boolean isHost(ServerPlayer player) {
    return StructureStudio.level(player).getServer().isSingleplayerOwner(player.nameAndId());
  }

  public static void prompt(ServerPlayer player) {
    MinecraftServer server = StructureStudio.level(player).getServer();
    Platform.send(player, new SaveFolderPayloads.Open(active == null ? "" : active.path().toString(), worldSaves(server).stream().map(Identifier::toString).toList()));
  }

  public static void picked(SaveFolderPayloads.Pick payload, ServerPlayer player) {
    if (!isHost(player) || StructureStudio.generator(StructureStudio.overworld(player)) == null) return;
    set(StructureStudio.level(player).getServer(), payload.path(), payload.copy(), message -> player.sendSystemMessage(message, false));
  }

  public static boolean set(MinecraftServer server, String text, boolean copy, Consumer<Component> reply) {
    Folder folder = null;
    if (!text.isEmpty()) {
      folder = find(text).orElse(null);
      if (folder == null) {
        reply.accept(Component.literal(text + " is not a datapack or mod").withStyle(ChatFormatting.RED));
        return false;
      }
    }
    StructureTemplateManager manager = server.getStructureTemplateManager();
    Set<Identifier> affected = new LinkedHashSet<>(structures().toList());
    if (folder != null) affected.addAll(folder.structures());
    Map<Identifier, Integer> before = new HashMap<>();
    for (Identifier id : affected) manager.get(id).ifPresent(template -> before.put(id, UnsavedTracker.fileHash(template)));
    try {
      if (copy && folder != null) copyWorldSaves(server, folder);
      Path root = root(server);
      Path file = root.resolve(FILE);
      if (folder == null) Files.writeString(file, "");
      else Files.writeString(file, (folder.path().startsWith(root) ? root.relativize(folder.path()) : folder.path()).toString());
    } catch (IOException exception) {
      LOGGER.error("Couldn't set the save folder to {}", text, exception);
      reply.accept(Component.literal("Could not set the save folder: " + exception).withStyle(ChatFormatting.RED));
      return false;
    }
    active = folder;
    reload(server);
    for (ServerPlayer player : server.getPlayerList().getPlayers()) {
      if (Platform.canSend(player, SaveFolderPayloads.Name.TYPE)) Platform.send(player, new SaveFolderPayloads.Name(name()));
    }
    reply.accept(Component.literal(folder == null ? "Structures now save to this world" : "Structures now save to " + folder.path()));
    long changed = affected.stream().filter(id -> !manager.get(id).map(UnsavedTracker::fileHash).equals(Optional.ofNullable(before.get(id)))).count();
    if (changed > 0) {
      String command = "/structurestudio cleanup";
      Component link = Component.literal("Clean up the world").withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA).withUnderlined(true).withClickEvent(new ClickEvent.RunCommand(command)));
      reply.accept(Component.literal(changed == 1 ? "1 structure is different now. " : changed + " structures are different now. ").append(link).append(" to show " + (changed == 1 ? "it" : "them")));
    }
    return true;
  }

  public static List<Identifier> worldSaves(MinecraftServer server) {
    return list(server.getWorldPath(LevelResource.GENERATED_DIR), WORLD_FOLDER);
  }

  private static void copyWorldSaves(MinecraftServer server, Folder folder) throws IOException {
    Path generated = server.getWorldPath(LevelResource.GENERATED_DIR);
    for (Identifier id : worldSaves(server)) {
      Path target = folder.file(id);
      Files.createDirectories(target.getParent());
      Files.copy(generated.resolve(id.getNamespace()).resolve(WORLD_FOLDER).resolve(id.getPath() + EXTENSION), target, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  private static void reload(MinecraftServer server) {
    server.getStructureTemplateManager().onResourceManagerReload(server.getResourceManager());
  }

  private static Path root(MinecraftServer server) {
    return server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
  }

  private static List<Identifier> list(Path namespaces, String folder) {
    List<Identifier> ids = new ArrayList<>();
    if (!Files.isDirectory(namespaces)) return ids;
    try (Stream<Path> children = Files.list(namespaces)) {
      for (Path namespace : children.sorted().toList()) {
        Path root = namespace.resolve(folder);
        if (!Files.isDirectory(root)) continue;
        try (Stream<Path> files = Files.walk(root)) {
          for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
            String path = root.relativize(file).toString().replace('\\', '/');
            if (!path.endsWith(EXTENSION)) continue;
            Identifier id = Identifier.tryBuild(namespace.getFileName().toString(), path.substring(0, path.length() - EXTENSION.length()));
            if (id != null) ids.add(id);
          }
        }
      }
    } catch (IOException exception) {
      throw new UncheckedIOException("could not list the structures in " + namespaces, exception);
    }
    return ids;
  }
}
