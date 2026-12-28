package com.ewanhowell.structurestudio.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
//? if >=1.21.9 {
import net.minecraft.client.particle.SingleQuadParticle;
//?} else {
/*import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
*///?}
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Markers {
  private static final int RADIUS = 32;
  private static final int RESCAN = 10;
  private static final int MAX = 4096;
  private static final float VOID_SIZE = 0.25F;
  private static final float SIZE = 0.5F;
  private static final Map<Item, Block> TARGETS = Map.of(Items.STRUCTURE_VOID, Blocks.STRUCTURE_VOID, Items.BARRIER, Blocks.BARRIER, Items.LIGHT, Blocks.LIGHT);

  private static final Map<BlockPos, Particle> PARTICLES = new HashMap<>();
  private static final Map<BlockPos, BlockState> STATES = new HashMap<>();
  private static List<BlockPos> found = new ArrayList<>();
  private static Block target;
  private static int ticks;

  public static void tick() {
    Minecraft minecraft = Minecraft.getInstance();
    Block held = minecraft.level == null || minecraft.player == null || minecraft.gameMode.getPlayerMode() != GameType.CREATIVE ? null : TARGETS.get(minecraft.player.getMainHandItem().getItem());
    if (held != target) reset();
    target = held;
    if (target == null) return;
    if (ticks++ % RESCAN == 0) found = scan(minecraft.level, minecraft.player.blockPosition());
    Set<BlockPos> kept = new HashSet<>();
    for (BlockPos pos : found) {
      BlockState state = minecraft.level.getBlockState(pos);
      if (!state.is(target) || target == Blocks.STRUCTURE_VOID && StructureVoids.shown(pos)) continue;
      kept.add(pos);
      Particle particle = PARTICLES.get(pos);
      if (particle != null && particle.isAlive() && STATES.get(pos) == state) continue;
      if (particle != null) particle.remove();
      particle = new Marker(minecraft.level, pos, state, target == Blocks.STRUCTURE_VOID ? VOID_SIZE : SIZE);
      minecraft.particleEngine.add(particle);
      STATES.put(pos, state);
      PARTICLES.put(pos, particle);
    }
    PARTICLES.entrySet().removeIf(entry -> {
      if (kept.contains(entry.getKey())) return false;
      entry.getValue().remove();
      STATES.remove(entry.getKey());
      return true;
    });
  }

  public static void blockChanged(BlockPos pos, BlockState state) {
    Minecraft minecraft = Minecraft.getInstance();
    if (target == null || !state.is(target) || minecraft.player == null || !pos.closerThan(minecraft.player.blockPosition(), RADIUS) || found.contains(pos)) return;
    found.add(pos.immutable());
  }

  private static List<BlockPos> scan(ClientLevel level, BlockPos center) {
    List<BlockPos> out = new ArrayList<>();
    int minSection = SectionPos.blockToSectionCoord(center.getY() - RADIUS);
    int maxSection = SectionPos.blockToSectionCoord(center.getY() + RADIUS);
    for (int cx = SectionPos.blockToSectionCoord(center.getX() - RADIUS); cx <= SectionPos.blockToSectionCoord(center.getX() + RADIUS); cx++) {
      for (int cz = SectionPos.blockToSectionCoord(center.getZ() - RADIUS); cz <= SectionPos.blockToSectionCoord(center.getZ() + RADIUS); cz++) {
        LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);
        if (chunk == null) continue;
        for (int sy = Math.max(minSection, level.getMinSectionY()); sy <= Math.min(maxSection, level.getMaxSectionY()); sy++) {
          LevelChunkSection section = chunk.getSection(level.getSectionIndexFromSectionY(sy));
          if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(target))) continue;
          for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            BlockState state = section.getBlockState(x, y, z);
            if (!state.is(target)) continue;
            BlockPos pos = new BlockPos(SectionPos.sectionToBlockCoord(cx) + x, SectionPos.sectionToBlockCoord(sy) + y, SectionPos.sectionToBlockCoord(cz) + z);
            if (pos.distManhattan(center) <= RADIUS * 3 && pos.closerThan(center, RADIUS)) out.add(pos);
          }
        }
      }
    }
    if (out.size() > MAX) {
      out.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));
      out = new ArrayList<>(out.subList(0, MAX));
    }
    return out;
  }

  //? if >=1.21.9 {
  private static class Marker extends SingleQuadParticle {
  //?} else {
  /*private static class Marker extends TextureSheetParticle {
  *///?}
    private final float size;

    Marker(ClientLevel level, BlockPos pos, BlockState state, float size) {
      //? if >=1.21.9 {
      super(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sprite(state));
      //?} else {
      /*super(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
      setSprite(sprite(state));
      *///?}
      this.size = size;
      gravity = 0;
      hasPhysics = false;
      lifetime = Integer.MAX_VALUE;
    }

    private static TextureAtlasSprite sprite(BlockState state) {
      //? if >=26.1 {
      return Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(state).sprite();
      //?} else {
      /*return Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(state);
      *///?}
    }

    //? if >=26.1 {
    @Override
    protected SingleQuadParticle.Layer getLayer() {
      return SingleQuadParticle.Layer.bySprite(sprite);
    }
    //?} else if >=1.21.9 {
    /*@Override
    protected SingleQuadParticle.Layer getLayer() {
      return SingleQuadParticle.Layer.TERRAIN;
    }
    *///?} else {
    /*@Override
    public ParticleRenderType getRenderType() {
      return ParticleRenderType.TERRAIN_SHEET;
    }
    *///?}

    @Override
    public float getQuadSize(float partialTick) {
      return size;
    }
  }

  public static void reset() {
    for (Particle particle : PARTICLES.values()) particle.remove();
    PARTICLES.clear();
    STATES.clear();
    found = new ArrayList<>();
    ticks = 0;
  }
}
