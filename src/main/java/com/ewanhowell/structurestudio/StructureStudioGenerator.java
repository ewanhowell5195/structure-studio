package com.ewanhowell.structurestudio;

import com.ewanhowell.structurestudio.filter.FactReader;
import com.ewanhowell.structurestudio.filter.KeptStructures;
import com.ewanhowell.structurestudio.filter.StructureCatalog;
import com.ewanhowell.structurestudio.filter.StructureFilter;
import com.ewanhowell.structurestudio.filter.WorldFilter;
import com.ewanhowell.structurestudio.folder.SaveFolder;
import com.ewanhowell.structurestudio.mixin.StructureTemplateAccessor;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
//? if >=26.4 {
import net.minecraft.core.HolderGetter;
//?} else {
/*import net.minecraft.core.RegistryAccess;
*///?}
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
//? if <1.21.5 {
/*import net.minecraft.network.chat.Component;
*///?}
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
//? if <26.4 {
/*import net.minecraft.world.level.NoiseColumn;
*///?}
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StructureBlock;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StructureMode;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
//? if >=26.4 {
import net.minecraft.world.level.levelgen.NoiseColumn;
//?}
import net.minecraft.world.level.levelgen.blending.Blender;
//? if >=26.3 {
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
//?}
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
//? if >=26.3 {
import java.util.Set;
//?}
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
//? if >=26.4 {
import java.util.function.BiConsumer;
//?}

public class StructureStudioGenerator extends ChunkGenerator {
  public static final MapCodec<StructureStudioGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(RegistryOps.retrieveElement(Biomes.THE_VOID), Codec.STRING.optionalFieldOf("save_folder", "").forGetter(StructureStudioGenerator::saveFolder), StructureFilter.CODEC.optionalFieldOf("filter", StructureFilter.NONE).forGetter(StructureStudioGenerator::filter)).apply(instance, instance.stable(StructureStudioGenerator::new)));

  public static final String AUTHOR = "Structure Studio";
  public static final int FLOOR_Y = 60;
  public static final int BASE_Y = 64;
  static final int FRONT = 1;
  private static final int GAP = 3;
  private static final int GROUP_GAP = 12;
  private static final int GROUP_LABEL_DEPTH = 6;

  public record Cell(Identifier id, StructureTemplate template, BoundingBox box, BoundingBox area) {
    Cell(Identifier id, StructureTemplate template, BoundingBox box) {
      this(id, template, box, areaOf(box));
    }

    public BlockPos origin() {
      return new BlockPos(box.minX(), box.minY(), box.minZ());
    }

    public BlockPos structureBlock() {
      return structureBlockFor(box);
    }
  }

  public record Label(String text, BlockPos pos) {}

  private record Group(String name, List<Identifier> ids, Skyline.Packing packing) {
    Skyline.Rect footprint() {
      return new Skyline.Rect(packing.size().width() + GROUP_GAP, packing.size().depth() + GROUP_LABEL_DEPTH + GROUP_GAP);
    }
  }

  private volatile List<Cell> cells;
  private volatile List<Label> labels;
  private final Map<Identifier, boolean[]> filled = new ConcurrentHashMap<>();
  private final Holder.Reference<Biome> biome;
  private final String saveFolder;
  private volatile StructureFilter filter;

  public StructureStudioGenerator(Holder.Reference<Biome> biome, String saveFolder, StructureFilter filter) {
    super(new FixedBiomeSource(biome));
    this.biome = biome;
    this.saveFolder = saveFolder;
    this.filter = filter;
  }

  public String saveFolder() {
    return saveFolder;
  }

  public StructureFilter filter() {
    return filter;
  }

  public StructureStudioGenerator with(String saveFolder, StructureFilter filter) {
    return new StructureStudioGenerator(biome, saveFolder, filter);
  }

  public List<Cell> cells() {
    if (cells == null) throw new IllegalStateException("Structure Studio layout used before the overworld loaded");
    return cells;
  }

  public static BoundingBox boxAt(BlockPos min, Vec3i size) {
    return BoundingBox.fromCorners(min, min.offset(Math.max(size.getX(), 1) - 1, Math.max(size.getY(), 1) - 1, Math.max(size.getZ(), 1) - 1));
  }

  static BoundingBox areaOf(BoundingBox box) {
    return new BoundingBox(box.minX(), box.minY(), box.minZ() - FRONT, box.maxX(), box.maxY(), box.maxZ());
  }

  static BlockPos structureBlockFor(BoundingBox box) {
    return new BlockPos(box.minX(), BASE_Y, box.minZ() - FRONT);
  }

  public boolean isGeneratedStructureBlock(StructureBlockEntity blockEntity) {
    Cell cell = cellAt(blockEntity.getBlockPos());
    return cell != null && cell.id().toString().equals(blockEntity.getStructureName()) && cell.template().getSize().equals(blockEntity.getStructureSize()) && blockEntity.getStructurePos().equals(new BlockPos(0, 0, FRONT));
  }

  public boolean restoreSize(StructureBlockEntity blockEntity) {
    Cell cell = cellAt(blockEntity.getBlockPos());
    if (cell == null || !cell.id().toString().equals(blockEntity.getStructureName())) return false;
    Vec3i size = blockEntity.getStructureSize();
    Vec3i restored = keepOversized(cell.template().getSize(), size);
    if (restored.equals(size)) return false;
    blockEntity.setStructureSize(restored);
    return true;
  }

  public static boolean isOversized(Vec3i size) {
    return size.getX() > StructureBlockEntity.MAX_SIZE_PER_AXIS || size.getY() > StructureBlockEntity.MAX_SIZE_PER_AXIS || size.getZ() > StructureBlockEntity.MAX_SIZE_PER_AXIS;
  }

  public static Vec3i keepOversized(Vec3i real, Vec3i received) {
    return new Vec3i(keepOversized(real.getX(), received.getX()), keepOversized(real.getY(), received.getY()), keepOversized(real.getZ(), received.getZ()));
  }

  // ServerboundSetStructureBlockPacket sends each side as one signed byte, then clamps it to 0 to 48 when read
  private static int keepOversized(int real, int received) {
    int max = StructureBlockEntity.MAX_SIZE_PER_AXIS;
    return real > max && (received == max || received == Math.clamp((byte) real, 0, max)) ? real : received;
  }

  public Cell cellAt(BlockPos structureBlock) {
    for (Cell cell : cells()) if (cell.structureBlock().equals(structureBlock)) return cell;
    return null;
  }

  public Cell cellWithBox(BoundingBox box) {
    for (Cell cell : cells()) if (cell.box().equals(box)) return cell;
    return null;
  }

  public boolean overlapsOther(Cell self, BoundingBox box) {
    BoundingBox area = areaOf(box);
    for (Cell cell : cells()) if (cell != self && cell.area().intersects(area)) return true;
    return false;
  }

  public synchronized Cell replaceCell(ServerLevel level, Cell old, StructureTemplate template, BoundingBox box) {
    Cell replacement = new Cell(old.id(), template, box);
    List<Cell> updated = new ArrayList<>(cells());
    updated.set(updated.indexOf(old), replacement);
    cells = List.copyOf(updated);
    LayoutData data = LayoutData.get(level);
    data.origins.put(old.id().toString(), new int[] {box.minX(), box.minZ()});
    data.setDirty();
    return replacement;
  }

  public synchronized int reserveRow(ServerLevel level, int depth) {
    LayoutData data = LayoutData.get(level);
    int z = data.nextZ + FRONT;
    data.nextZ += depth + FRONT + GAP;
    data.setDirty();
    return z;
  }

  public List<Label> labels() {
    if (labels == null) throw new IllegalStateException("Structure Studio layout used before the overworld loaded");
    return labels;
  }

  public synchronized void init(ServerLevel level) {
    if (cells != null) return;
    SaveFolder.open(level.getServer(), saveFolder);
    filter = WorldFilter.read(level.getServer(), filter);
    StructureTemplateManager manager = level.getServer().getStructureTemplateManager();
    LayoutData data = LayoutData.get(level);
    Map<Identifier, StructureTemplate> templates = new LinkedHashMap<>();
    manager.listTemplates().sorted(Comparator.comparing(Identifier::toString)).forEach(id -> manager.get(id).ifPresent(template -> {
      if (StructureCatalog.hasBlocks(template)) templates.put(id, template);
    }));
    if (!filter.isEmpty()) {
      FactReader reader = new FactReader(level.getServer().getResourceManager(), level.registryAccess());
      KeptStructures kept = KeptStructures.get(level);
      templates.entrySet().removeIf(entry -> !kept.has(entry.getKey().toString()) && !filter.matches(reader.read(entry.getKey(), entry.getValue())));
      for (Identifier id : templates.keySet()) kept.add(id.toString());
    }

    Map<String, List<Identifier>> newGroups = new LinkedHashMap<>();
    for (Identifier id : templates.keySet()) if (!data.origins.containsKey(id.toString())) newGroups.computeIfAbsent(group(id), key -> new ArrayList<>()).add(id);
    if (!newGroups.isEmpty()) layoutNew(data, templates, newGroups);

    List<Cell> outCells = new ArrayList<>();
    templates.forEach((id, template) -> {
      int[] saved = data.origins.get(id.toString());
      outCells.add(new Cell(id, template, boxAt(new BlockPos(saved[0], BASE_Y, saved[1]), template.getSize())));
    });
    List<Label> outLabels = new ArrayList<>();
    data.groups.forEach((name, pos) -> outLabels.add(new Label(name, new BlockPos(pos[0], BASE_Y + 2, pos[1]))));
    cells = List.copyOf(outCells);
    labels = List.copyOf(outLabels);
  }

  public void keep(ServerLevel level, String name) {
    if (!filter.isEmpty()) KeptStructures.get(level).add(name);
  }

  private static String group(Identifier id) {
    int slash = id.getPath().indexOf('/');
    return id.getNamespace() + ":" + (slash < 0 ? id.getPath() : id.getPath().substring(0, slash));
  }

  private static void layoutNew(LayoutData data, Map<Identifier, StructureTemplate> templates, Map<String, List<Identifier>> newGroups) {
    List<Group> groups = new ArrayList<>();
    newGroups.forEach((name, members) -> {
      List<Identifier> ids = members.stream().sorted(Comparator.comparingInt((Identifier id) -> -templates.get(id).getSize().getZ()).thenComparing(Identifier::toString)).toList();
      groups.add(new Group(name, ids, Skyline.pack(ids.stream().map(id -> footprint(templates.get(id).getSize())).toList())));
    });
    groups.sort(Comparator.comparingInt((Group group) -> -group.footprint().depth()).thenComparing(Group::name));
    Skyline.Packing world = Skyline.pack(groups.stream().map(Group::footprint).toList());

    for (int i = 0; i < groups.size(); i++) {
      Group group = groups.get(i);
      int groupX = world.spots().get(i).x();
      int groupZ = world.spots().get(i).z() + data.nextZ;
      String label = group.name();
      while (data.groups.containsKey(label)) label = label + "+";
      data.groups.put(label, new int[] {groupX, groupZ + 2});
      for (int j = 0; j < group.ids().size(); j++) {
        Skyline.Spot spot = group.packing().spots().get(j);
        data.origins.put(group.ids().get(j).toString(), new int[] {groupX + spot.x(), groupZ + spot.z() + FRONT + GROUP_LABEL_DEPTH});
      }
    }
    data.nextZ += world.size().depth();
    data.setDirty();
  }

  private static Skyline.Rect footprint(Vec3i size) {
    return new Skyline.Rect(size.getX() + GAP, size.getZ() + FRONT + GAP);
  }

  @Override
  protected MapCodec<? extends ChunkGenerator> codec() {
    return CODEC;
  }

  @Override
  public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
    if (cells == null) init(level.getLevel());
    BoundingBox chunkBox = new BoundingBox(chunk.getPos().getMinBlockX(), level.getMinY(), chunk.getPos().getMinBlockZ(), chunk.getPos().getMaxBlockX(), level.getMaxY(), chunk.getPos().getMaxBlockZ());
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    BlockState barrier = Blocks.BARRIER.defaultBlockState();
    for (int x = chunkBox.minX(); x <= chunkBox.maxX(); x++) for (int z = chunkBox.minZ(); z <= chunkBox.maxZ(); z++) level.setBlock(pos.set(x, FLOOR_Y, z), barrier, 2);
    for (Cell cell : cells()) if (cell.area().intersects(chunkBox)) place(level, cell, chunkBox, Block.UPDATE_CLIENTS, filled.computeIfAbsent(cell.id(), id -> filledPositions(cell)));
    for (Label label : labels) if (chunkBox.isInside(label.pos())) spawnText(level, label.pos(), label.text(), 4);
  }

  public void placeCell(ServerLevel level, Cell cell) {
    place(level, cell, cell.area(), Relocation.FLAGS, filledPositions(cell));
  }

  private static void place(WorldGenLevel level, Cell cell, BoundingBox within, int flags, boolean[] filledPositions) {
    StructurePlaceSettings settings = new StructurePlaceSettings().setBoundingBox(within).setIgnoreEntities(false).setKnownShape(true);
    cell.template().placeInWorld(level, cell.origin(), cell.origin(), settings, RandomSource.create(0), flags);
    placeVoids(level, cell, within, flags, filledPositions);
    restoreLootSeeds(level, cell, within);
    if (within.isInside(cell.structureBlock())) placeStructureBlock(level, cell, flags);
  }

  private static void placeVoids(WorldGenLevel level, Cell cell, BoundingBox within, int flags, boolean[] filledPositions) {
    BoundingBox box = cell.box();
    Vec3i size = cell.template().getSize();
    BlockState structureVoid = Blocks.STRUCTURE_VOID.defaultBlockState();
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    int minX = Math.max(box.minX(), within.minX());
    int maxX = Math.min(box.maxX(), within.maxX());
    int minZ = Math.max(box.minZ(), within.minZ());
    int maxZ = Math.min(box.maxZ(), within.maxZ());
    for (int x = minX; x <= maxX; x++) {
      for (int z = minZ; z <= maxZ; z++) {
        for (int y = box.minY(); y <= box.maxY(); y++) {
          if (!filledPositions[index(size, x - box.minX(), y - box.minY(), z - box.minZ())]) level.setBlock(pos.set(x, y, z), structureVoid, flags);
        }
      }
    }
  }

  private static void restoreLootSeeds(WorldGenLevel level, Cell cell, BoundingBox within) {
    for (StructureTemplate.StructureBlockInfo info : blocks(cell)) {
      BlockPos pos = cell.origin().offset(info.pos());
      if (info.nbt() == null || !within.isInside(pos) || !(level.getBlockEntity(pos) instanceof RandomizableContainer container)) continue;
      container.setLootTableSeed(Nbt.getLong(info.nbt(), "LootTableSeed"));
      level.getChunk(pos).markUnsaved();
    }
  }

  private static List<StructureTemplate.StructureBlockInfo> blocks(Cell cell) {
    List<StructureTemplate.Palette> palettes = ((StructureTemplateAccessor) cell.template()).structureStudio$palettes();
    return palettes.isEmpty() ? List.of() : new StructurePlaceSettings().getRandomPalette(palettes, cell.origin()).blocks();
  }

  private static boolean[] filledPositions(Cell cell) {
    Vec3i size = cell.template().getSize();
    boolean[] out = new boolean[size.getX() * size.getY() * size.getZ()];
    for (StructureTemplate.StructureBlockInfo info : blocks(cell)) {
      BlockPos p = info.pos();
      if (p.getX() < 0 || p.getY() < 0 || p.getZ() < 0 || p.getX() >= size.getX() || p.getY() >= size.getY() || p.getZ() >= size.getZ()) continue;
      out[index(size, p.getX(), p.getY(), p.getZ())] = true;
    }
    return out;
  }

  private static int index(Vec3i size, int x, int y, int z) {
    return (y * size.getZ() + z) * size.getX() + x;
  }

  private static void placeStructureBlock(WorldGenLevel level, Cell cell, int flags) {
    BlockPos pos = cell.structureBlock();
    Vec3i size = cell.template().getSize();
    level.setBlock(pos, Blocks.STRUCTURE_BLOCK.defaultBlockState().setValue(StructureBlock.MODE, StructureMode.SAVE), flags);
    if (!(level.getBlockEntity(pos) instanceof StructureBlockEntity structureBlock)) throw new IllegalStateException("no structure block entity at " + pos);
    CompoundTag tag = new CompoundTag();
    tag.putString("name", cell.id().toString());
    tag.putString("author", AUTHOR);
    tag.putString("metadata", "");
    tag.putInt("posX", 0);
    tag.putInt("posY", 0);
    tag.putInt("posZ", FRONT);
    tag.putInt("sizeX", size.getX());
    tag.putInt("sizeY", size.getY());
    tag.putInt("sizeZ", size.getZ());
    tag.putString("rotation", "NONE");
    tag.putString("mirror", "NONE");
    tag.putString("mode", StructureMode.SAVE.name());
    tag.putBoolean("ignoreEntities", false);
    tag.putBoolean("showboundingbox", true);
    tag.putFloat("integrity", 1);
    ValueIo.loadCustomOnly(structureBlock, tag, level.registryAccess());
  }

  private static void spawnText(WorldGenLevel level, BlockPos pos, String text, float scale) {
    Display.TextDisplay display = new Display.TextDisplay(EntityTypes.TEXT_DISPLAY, level.getLevel());
    CompoundTag tag = new CompoundTag();
    //? if >=1.21.5 {
    tag.putString("text", text);
    //?} else {
    /*tag.putString("text", Component.Serializer.toJson(Component.literal(text), level.registryAccess()));
    *///?}
    tag.putString("billboard", "center");
    tag.putString("alignment", "center");
    tag.putInt("line_width", 1000);
    CompoundTag brightness = new CompoundTag();
    brightness.putInt("sky", 15);
    brightness.putInt("block", 15);
    tag.put("brightness", brightness);
    CompoundTag transformation = new CompoundTag();
    transformation.put("left_rotation", floats(0, 0, 0, 1));
    transformation.put("right_rotation", floats(0, 0, 0, 1));
    transformation.put("translation", floats(0, 0, 0));
    transformation.put("scale", floats(scale, scale, scale));
    tag.put("transformation", transformation);
    ValueIo.loadEntity(display, tag);
    display.snapTo(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 0, 0);
    level.addFreshEntity(display);
  }

  private static ListTag floats(float... values) {
    ListTag list = new ListTag();
    for (float value : values) list.add(FloatTag.valueOf(value));
    return list;
  }

  //? if >=26.4 {
  @Override
  public CompletableFuture<ChunkAccess> createStructures(HolderGetter.Provider registryAccess, ChunkGeneratorStructureState structureState, StructureManager structureManager, ChunkAccess chunk, StructureTemplateManager structureTemplateManager, ResourceKey<Level> dimension) {
    return CompletableFuture.completedFuture(chunk);
  }
  //?} else if >=1.21.4 {
  /*@Override
  public void createStructures(RegistryAccess registryAccess, ChunkGeneratorStructureState structureState, StructureManager structureManager, ChunkAccess chunk, StructureTemplateManager structureTemplateManager, ResourceKey<Level> dimension) {
  }
  *///?} else {
  /*@Override
  public void createStructures(RegistryAccess registryAccess, ChunkGeneratorStructureState structureState, StructureManager structureManager, ChunkAccess chunk, StructureTemplateManager structureTemplateManager) {
  }
  *///?}

  //? if >=26.4 {
  @Override
  public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState randomState, StructureManager structureManager, WorldGenRegion carverBiomeRegion, Set<Holder<Biome>> possibleBiomes) {
    return CompletableFuture.completedFuture(chunk);
  }
  //?} else if >=26.3 {
  /*@Override
  public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState randomState, StructureManager structureManager, BiomeManager biomeManager, WorldGenRegion carverBiomeRegion, Set<Holder<Biome>> possibleBiomes) {
    return CompletableFuture.completedFuture(chunk);
  }
  *///?} else {
  /*@Override
  public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess chunk) {
    return CompletableFuture.completedFuture(chunk);
  }

  @Override
  public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState random, ChunkAccess chunk) {
  }
  *///?}

  //? if >=1.21.2 && <26.3 {
  /*@Override
  public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomeManager, StructureManager structureManager, ChunkAccess chunk) {
  }
  *///?} else if <1.21.2 {
  /*@Override
  public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomeManager, StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
  }
  *///?}

  @Override
  public void spawnOriginalMobs(WorldGenRegion level) {
  }

  //? if >=26.4 {
  @Override
  public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor height, RandomState random) {
    NoiseColumn column = new NoiseColumn(height.getMinY(), height.getHeight());
    column.setSolid(FLOOR_Y);
    return column;
  }
  //?} else {
  /*@Override
  public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
    return FLOOR_Y + 1;
  }

  @Override
  public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor height, RandomState random) {
    return new NoiseColumn(height.getMinY(), new BlockState[0]);
  }
  *///?}

  @Override
  //? if >=26.4 {
  public void addDebugScreenInfo(BiConsumer<String, String> info, RandomState random, BlockPos pos, SamplerContext samplerContext) {
  //?} else if >=26.3 {
  /*public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos, SamplerContext samplerContext) {
  *///?} else {
  /*public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
  *///?}
  }

  @Override
  public int getMinY() {
    return -64;
  }

  @Override
  public int getGenDepth() {
    return 384;
  }

  @Override
  public int getSeaLevel() {
    return -64;
  }
}
