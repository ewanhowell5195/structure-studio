package com.ewanhowell.structurestudio.filter;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class WorldFilter {
  private static final String FILE = "structure_studio_filter";

  private WorldFilter() {}

  public static String encode(StructureFilter filter) {
    return StructureFilter.CODEC.encodeStart(JsonOps.INSTANCE, filter).getOrThrow().toString();
  }

  public static void write(Path root, String encoded) throws IOException {
    Files.writeString(root.resolve(FILE), encoded);
  }

  public static StructureFilter read(MinecraftServer server, StructureFilter created) {
    Path file = server.getWorldPath(LevelResource.ROOT).normalize().resolve(FILE);
    if (!Files.exists(file)) return created;
    try {
      return StructureFilter.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(file))).getOrThrow();
    } catch (IOException exception) {
      throw new UncheckedIOException("could not read " + file, exception);
    }
  }
}
