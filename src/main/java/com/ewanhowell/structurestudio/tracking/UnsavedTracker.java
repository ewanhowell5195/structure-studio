package com.ewanhowell.structurestudio.tracking;

import com.ewanhowell.structurestudio.Nbt;
import com.ewanhowell.structurestudio.Platform;
import com.ewanhowell.structurestudio.StructureStudio;
import com.ewanhowell.structurestudio.StructureStudioGenerator;
import com.ewanhowell.structurestudio.mixin.ServerLevelAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StructureMode;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;

public final class UnsavedTracker {
  private static final int DELAY = 20;
  private static final int PER_TICK = 8;

  private static final Map<BlockPos, Integer> QUEUE = new LinkedHashMap<>();
  private static final Set<BlockPos> WAITING = new HashSet<>();
  private static final Set<BlockPos> SETTLED = new HashSet<>();
  private static final Map<StructureTemplate, Integer> FILE_HASHES = new WeakHashMap<>();
  private static int suppressed;
  private static int generating;
  private static boolean levelTicking;
  private static boolean syncNeeded;
  private static int ticks;

  public static boolean active(Level level) {
    return level instanceof ServerLevel serverLevel && serverLevel.dimension() == Level.OVERWORLD && StructureStudio.generator(serverLevel) != null;
  }

  public static void suppress(Runnable action) {
    suppress(() -> {
      action.run();
      return null;
    });
  }

  public static <T> T suppress(Supplier<T> action) {
    suppressed++;
    try {
      return action.get();
    } finally {
      suppressed--;
    }
  }

  public static void generating(boolean start) {
    generating += start ? 1 : -1;
  }

  public static void levelTicking(boolean ticking) {
    levelTicking = ticking;
  }

  public static void reset() {
    QUEUE.clear();
    WAITING.clear();
    SETTLED.clear();
    FILE_HASHES.clear();
    syncNeeded = false;
  }

  public static void beforeBlockChange(ServerLevel level, BlockPos pos) {
    if (suppressed > 0 || generating > 0 || levelTicking) return;
    StructureIndex index = StructureIndex.get(level);
    for (StructureIndex.Entry entry : index.containing(pos)) {
      if (!settling(index, entry) || !allLoaded(level, entry.box()) && !loadOversized(level, entry)) continue;
      forget(entry.pos);
      evaluate(level, index, entry);
      for (StructureIndex.Entry copy : editedCopies(index, entry)) recheck(level, copy);
    }
  }

  public static void blockChanged(Level level, BlockPos pos, BlockState old, BlockState now) {
    if (suppressed > 0 || !active(level)) return;
    ServerLevel serverLevel = (ServerLevel) level;
    StructureIndex index = StructureIndex.get(serverLevel);
    if (old.is(Blocks.STRUCTURE_BLOCK) && !now.is(Blocks.STRUCTURE_BLOCK) && index.remove(pos) != null) syncNeeded = true;
    touch(index, pos);
  }

  public static void touch(Level level, BlockPos pos) {
    if (suppressed > 0 || !active(level)) return;
    touch(StructureIndex.get((ServerLevel) level), pos);
  }

  private static void touch(StructureIndex index, BlockPos pos) {
    for (StructureIndex.Entry entry : index.containing(pos)) {
      if (settling(index, entry)) {
        if (!QUEUE.containsKey(entry.pos)) queue(entry.pos);
        continue;
      }
      if (entry.pristine && generating == 0) {
        entry.pristine = false;
        index.setDirty();
      }
      WAITING.remove(entry.pos);
      queue(entry.pos);
    }
  }

  public static void touchEntity(Entity entity) {
    if (entity instanceof Player) return;
    touch(entity.level(), entity.blockPosition());
  }

  public static void structureBlockUpdated(Level level, StructureBlockEntity blockEntity) {
    if (suppressed > 0 || !active(level)) return;
    StructureIndex index = StructureIndex.get((ServerLevel) level);
    BlockPos pos = blockEntity.getBlockPos();
    if (blockEntity.getMode() != StructureMode.SAVE || !blockEntity.hasStructureName()) {
      if (index.remove(pos) != null) syncNeeded = true;
      return;
    }
    if (embedded(index, blockEntity)) {
      drop(index, pos);
      return;
    }
    StructureIndex.Entry entry = index.put(blockEntity, false);
    if (entry != null) {
      entry.pristine = false;
      WAITING.remove(pos);
      queue(pos);
    }
  }

  public static void saved(StructureBlockEntity blockEntity) {
    if (!active(blockEntity.getLevel())) return;
    ServerLevel level = (ServerLevel) blockEntity.getLevel();
    StructureStudio.generator(level).keep(level, blockEntity.getStructureName());
    StructureIndex index = StructureIndex.get(level);
    structureBlockUpdated(level, blockEntity);
    StructureIndex.Entry entry = index.entry(blockEntity.getBlockPos());
    if (entry == null) return;
    Optional<StructureTemplate> file = template(level, entry.name);
    if (file.isEmpty()) return;
    FILE_HASHES.remove(file.get());
    index.capture(entry.name, new StructureIndex.Capture(fileHash(file.get()), captureHash(level, entry)));
    setUnsaved(index, entry, false);
    for (StructureIndex.Entry other : index.named(entry.name)) if (other != entry) recheck(level, other);
  }

  public static void moved(ServerLevel level, BlockPos from, StructureBlockEntity blockEntity) {
    StructureIndex.Entry old = StructureIndex.get(level).entry(from);
    replace(level, from, blockEntity, false, old != null && old.unsaved);
  }

  public static void discarded(ServerLevel level, BlockPos from, StructureBlockEntity blockEntity) {
    replace(level, from, blockEntity, true, false);
  }

  private static void replace(ServerLevel level, BlockPos from, StructureBlockEntity blockEntity, boolean pristine, boolean unsaved) {
    StructureIndex index = StructureIndex.get(level);
    BlockPos to = blockEntity.getBlockPos();
    index.remove(from);
    forget(from);
    index.remove(to);
    index.put(blockEntity, pristine).unsaved = unsaved;
    queue(to);
    syncNeeded = true;
  }

  public static void chunkLoaded(LevelChunk chunk) {
    if (!active(chunk.getLevel())) return;
    ServerLevel level = (ServerLevel) chunk.getLevel();
    StructureIndex index = StructureIndex.get(level);
    StructureStudioGenerator generator = StructureStudio.generator(level);
    for (BlockPos pos : chunk.getBlockEntitiesPos()) {
      if (!(chunk.getBlockEntity(pos) instanceof StructureBlockEntity structureBlock) || structureBlock.getMode() != StructureMode.SAVE || !structureBlock.hasStructureName()) continue;
      if (embedded(index, structureBlock)) {
        drop(index, pos);
        continue;
      }
      boolean restored = generator.restoreSize(structureBlock);
      if (restored) chunk.markUnsaved();
      StructureIndex.Entry known = index.entry(pos);
      if (known != null && !restored) {
        if (!QUEUE.containsKey(pos)) WAITING.add(pos);
        continue;
      }
      StructureIndex.Entry added = index.put(structureBlock, generator.isGeneratedStructureBlock(structureBlock));
      for (StructureIndex.Entry other : index.named(added.name)) if (other != added && added.box().isInside(other.pos)) drop(index, other.pos);
      WAITING.add(pos);
    }
    if (WAITING.isEmpty()) return;
    for (BlockPos pos : new ArrayList<>(WAITING)) {
      StructureIndex.Entry entry = index.entry(pos);
      if (entry == null) WAITING.remove(pos);
      else if (!QUEUE.containsKey(pos) && (settling(index, entry) && StructureStudioGenerator.isOversized(entry.size) || allLoaded(level, entry.box()))) queue(pos);
    }
  }

  public static void entityLeft(Entity entity) {
    Entity.RemovalReason reason = entity.getRemovalReason();
    if (reason == null || reason == Entity.RemovalReason.UNLOADED_TO_CHUNK || reason == Entity.RemovalReason.UNLOADED_WITH_PLAYER) return;
    touchEntity(entity);
  }

  public static void loggedIn(ServerPlayer player) {
    ServerLevel level = StructureStudio.overworld(player);
    if (active(level)) send(player, level);
  }

  public static void tick(MinecraftServer server) {
    ServerLevel level = server.overworld();
    if (!active(level)) return;
    ticks++;
    StructureIndex index = StructureIndex.get(level);
    int done = 0;
    List<BlockPos> requeue = new ArrayList<>();
    List<StructureIndex.Entry> copies = new ArrayList<>();
    for (BlockPos pos : new ArrayList<>(QUEUE.keySet())) {
      if (done >= PER_TICK) break;
      if (QUEUE.getOrDefault(pos, Integer.MAX_VALUE) > ticks) continue;
      QUEUE.remove(pos);
      StructureIndex.Entry entry = index.entry(pos);
      if (entry == null) {
        forget(pos);
        continue;
      }
      boolean whole = allLoaded(level, entry.box());
      if (!whole && !(settling(index, entry) && loadOversized(level, entry))) {
        SETTLED.remove(entry.pos);
        postpone(index, entry);
        continue;
      }
      if (!entitiesLoaded(level, entry.box())) {
        requeue.add(entry.pos);
        continue;
      }
      if (settling(index, entry)) {
        boolean ticking = !whole || allTicking(level, entry.box());
        if (!ticking || SETTLED.add(entry.pos)) {
          if (!ticking) SETTLED.remove(entry.pos);
          requeue.add(entry.pos);
          continue;
        }
      }
      SETTLED.remove(entry.pos);
      WAITING.remove(entry.pos);
      evaluate(level, index, entry);
      if (entry.pristine) copies.addAll(editedCopies(index, entry));
      done++;
    }
    requeue.forEach(UnsavedTracker::queue);
    for (StructureIndex.Entry copy : copies) recheck(level, copy);
    if (syncNeeded) {
      syncNeeded = false;
      for (ServerPlayer player : server.getPlayerList().getPlayers()) send(player, level);
    }
  }

  public static List<StructureIndex.Entry> unsaved(ServerLevel level) {
    StructureIndex index = StructureIndex.get(level);
    for (BlockPos pos : new ArrayList<>(QUEUE.keySet())) {
      StructureIndex.Entry entry = index.entry(pos);
      if (entry == null || entry.pristine) continue;
      if (!allLoaded(level, entry.box()) || !entitiesLoaded(level, entry.box())) {
        postpone(index, entry);
        continue;
      }
      forget(pos);
      evaluate(level, index, entry);
    }
    return flagged(level);
  }

  private static List<StructureIndex.Entry> flagged(ServerLevel level) {
    List<StructureIndex.Entry> out = new ArrayList<>();
    for (StructureIndex.Entry entry : StructureIndex.get(level).entries()) if (entry.unsaved) out.add(entry);
    return out;
  }

  private static void send(ServerPlayer player, ServerLevel level) {
    if (Platform.canSend(player, TrackingPayloads.Unsaved.TYPE)) Platform.send(player, new TrackingPayloads.Unsaved(flagged(level).stream().map(entry -> entry.pos).toList()));
  }

  private static void queue(BlockPos pos) {
    QUEUE.put(pos.immutable(), ticks + DELAY);
  }

  private static void recheck(ServerLevel level, StructureIndex.Entry entry) {
    if (allLoaded(level, entry.box())) queue(entry.pos);
    else WAITING.add(entry.pos);
  }

  private static void forget(BlockPos pos) {
    QUEUE.remove(pos);
    WAITING.remove(pos);
    SETTLED.remove(pos);
  }

  private static void postpone(StructureIndex index, StructureIndex.Entry entry) {
    if (WAITING.add(entry.pos) && !entry.pristine) setUnsaved(index, entry, true);
  }

  private static boolean embedded(StructureIndex index, StructureBlockEntity blockEntity) {
    return index.containing(blockEntity.getBlockPos()).stream().anyMatch(entry -> !entry.pos.equals(blockEntity.getBlockPos()) && entry.name.equals(blockEntity.getStructureName()));
  }

  private static void drop(StructureIndex index, BlockPos pos) {
    if (index.remove(pos) != null) syncNeeded = true;
    forget(pos);
  }

  private static boolean settling(StructureIndex index, StructureIndex.Entry entry) {
    return entry.pristine && index.capture(entry.name) == null;
  }

  private static boolean loadOversized(ServerLevel level, StructureIndex.Entry entry) {
    if (!StructureStudioGenerator.isOversized(entry.size)) return false;
    load(level, entry.box());
    return true;
  }

  public static void load(ServerLevel level, BoundingBox box) {
    if (allLoaded(level, box) && entitiesLoaded(level, box)) return;
    box.intersectingChunks().forEach(chunk -> level.getChunk(chunk.x(), chunk.z()));
    level.getServer().managedBlock(() -> {
      while (level.getChunkSource().pollTask()) continue;
      ((ServerLevelAccessor) level).structureStudio$getEntityManager().tick();
      return entitiesLoaded(level, box);
    });
  }

  private static boolean allTicking(ServerLevel level, BoundingBox box) {
    return box.intersectingChunks().allMatch(chunk -> level.shouldTickBlocksAt(chunk.pack()));
  }

  private static boolean allLoaded(ServerLevel level, BoundingBox box) {
    return box.intersectingChunks().allMatch(chunk -> level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) != null);
  }

  private static boolean entitiesLoaded(ServerLevel level, BoundingBox box) {
    return box.intersectingChunks().allMatch(chunk -> level.areEntitiesLoaded(chunk.pack()));
  }

  private static void evaluate(ServerLevel level, StructureIndex index, StructureIndex.Entry entry) {
    Optional<StructureTemplate> file = template(level, entry.name);
    if (file.isEmpty()) {
      setUnsaved(index, entry, true);
      return;
    }
    int fileHash = fileHash(file.get());
    int hash = captureHash(level, entry);
    StructureIndex.Capture capture = index.capture(entry.name);
    if (entry.pristine) {
      index.capture(entry.name, new StructureIndex.Capture(fileHash, hash));
      setUnsaved(index, entry, false);
      return;
    }
    boolean matches = hash == fileHash || capture != null && capture.fileHash() == fileHash && capture.capturedHash() == hash;
    setUnsaved(index, entry, !matches);
  }

  private static List<StructureIndex.Entry> editedCopies(StructureIndex index, StructureIndex.Entry entry) {
    return index.named(entry.name).stream().filter(other -> !other.pristine).toList();
  }

  private static void setUnsaved(StructureIndex index, StructureIndex.Entry entry, boolean unsaved) {
    if (entry.unsaved == unsaved) return;
    entry.unsaved = unsaved;
    index.setDirty();
    syncNeeded = true;
  }

  private static Optional<StructureTemplate> template(ServerLevel level, String name) {
    Identifier id = Identifier.tryParse(name);
    if (id == null) return Optional.empty();
    return level.getStructureTemplateManager().get(id);
  }

  public static int fileHash(StructureTemplate template) {
    return FILE_HASHES.computeIfAbsent(template, key -> normalizedHash(key.save(new CompoundTag())));
  }

  private static int captureHash(ServerLevel level, StructureIndex.Entry entry) {
    //? if >=26.4 {
    StructureTemplate template = StructureTemplate.createFromWorld(level, entry.pos.offset(entry.offset), entry.size, "?", !entry.ignoreEntities, List.of(Blocks.STRUCTURE_VOID));
    //?} else if >=1.21.6 {
    /*StructureTemplate template = new StructureTemplate();
    template.fillFromWorld(level, entry.pos.offset(entry.offset), entry.size, !entry.ignoreEntities, List.of(Blocks.STRUCTURE_VOID));
    *///?} else {
    /*StructureTemplate template = new StructureTemplate();
    template.fillFromWorld(level, entry.pos.offset(entry.offset), entry.size, !entry.ignoreEntities, Blocks.STRUCTURE_VOID);
    *///?}
    return normalizedHash(template.save(new CompoundTag()));
  }

  private static int normalizedHash(CompoundTag tag) {
    CompoundTag copy = tag.copy();
    copy.remove("DataVersion");
    copy.remove("author");
    for (Tag element : Nbt.getList(copy, "entities", Tag.TAG_COMPOUND)) normalizeEntity(Nbt.getCompound((CompoundTag) element, "nbt"));
    return copy.hashCode();
  }

  private static void normalizeEntity(CompoundTag nbt) {
    nbt.remove("UUID");
    nbt.remove("Pos");
    sortList(nbt, "Attributes");
    sortList(nbt, "active_effects");
    for (Tag attribute : Nbt.getList(nbt, "Attributes", Tag.TAG_COMPOUND)) sortList((CompoundTag) attribute, "modifiers");
    for (Tag passenger : Nbt.getList(nbt, "Passengers", Tag.TAG_COMPOUND)) normalizeEntity((CompoundTag) passenger);
  }

  private static void sortList(CompoundTag tag, String key) {
    if (!Nbt.contains(tag, key, Tag.TAG_LIST)) return;
    List<Tag> sorted = new ArrayList<>(Nbt.getList(tag, key, Tag.TAG_COMPOUND));
    sorted.sort(Comparator.comparing(Tag::toString));
    ListTag list = new ListTag();
    list.addAll(sorted);
    tag.put(key, list);
  }
}
