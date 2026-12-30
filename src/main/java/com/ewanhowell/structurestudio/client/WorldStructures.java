package com.ewanhowell.structurestudio.client;

import com.ewanhowell.structurestudio.filter.StructureCatalog;
import com.ewanhowell.structurestudio.folder.SaveFolder;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.world.level.WorldDataConfiguration;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class WorldStructures {
  private static final int MAX_REMEMBERED = 8;
  private static final LinkedHashMap<List<String>, CloseableResourceManager> RESOURCES = new LinkedHashMap<>();

  private WorldStructures() {}

  public static void remember(WorldDataConfiguration packs, CloseableResourceManager resources) {
    synchronized (RESOURCES) {
      RESOURCES.putLast(packs.dataPacks().getEnabled(), resources);
      if (RESOURCES.size() > MAX_REMEMBERED) RESOURCES.pollFirstEntry();
    }
  }

  static CompletableFuture<StructureCatalog> read(MinecraftServer server) {
    return CompletableFuture.supplyAsync(() -> StructureCatalog.read(server));
  }

  static CompletableFuture<StructureCatalog> read(WorldCreationContext settings, SaveFolder.Folder folder) {
    List<String> packs = settings.dataConfiguration().dataPacks().getEnabled();
    CloseableResourceManager resources;
    synchronized (RESOURCES) {
      resources = RESOURCES.get(packs);
    }
    if (resources == null) throw new IllegalStateException("no data packs loaded for " + packs);
    return CompletableFuture.supplyAsync(() -> {
      synchronized (resources) {
        try (resources) {
          return StructureCatalog.read(resources, settings.worldgenLoadContext(), folder);
        }
      }
    });
  }
}
