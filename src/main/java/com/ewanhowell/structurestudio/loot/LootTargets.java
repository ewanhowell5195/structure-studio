package com.ewanhowell.structurestudio.loot;

import com.ewanhowell.structurestudio.Platform;
import com.ewanhowell.structurestudio.StructureStudio;
import com.ewanhowell.structurestudio.mixin.CompoundContainerAccessor;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.Stream;

public final class LootTargets {
  private record Target(ServerPlayer player, List<LootHolder> holders) {}

  private static final Map<AbstractContainerMenu, Target> OPEN = new WeakHashMap<>();

  public static void containerOpened(ServerPlayer player, AbstractContainerMenu menu) {
    if (!canEdit(player) || !Platform.canSend(player, LootPayloads.Info.TYPE)) return;
    List<LootHolder> holders = holders(menu, StructureStudio.level(player));
    if (holders.isEmpty()) return;
    OPEN.put(menu, new Target(player, holders));
    Platform.send(player, new LootPayloads.Tables(tableIds(StructureStudio.level(player).getServer()).map(Identifier::toString).sorted().toList()));
    sendInfo(player, menu.containerId, holders);
  }

  public static void itemPlaced(RandomizableContainerBlockEntity container, int slot, ItemStack stack) {
    if (container.getLevel() instanceof ServerLevel level) itemPlaced(new LootHolder.Block(level, container.getBlockPos()), level, slot, stack);
  }

  public static void itemPlaced(ContainerEntity container, int slot, ItemStack stack) {
    itemPlaced(new LootHolder.Entity(container), container.level(), slot, stack);
  }

  private static void itemPlaced(LootHolder holder, Level level, int slot, ItemStack stack) {
    if (stack.isEmpty() || StructureStudio.generator(level) == null || holder.lootTable() == null) return;
    toContainer(holder, slot);
    OPEN.forEach((menu, target) -> {
      if (target.player.containerMenu == menu && target.holders.stream().anyMatch(other -> other.key().equals(holder.key()))) sendInfo(target.player, menu.containerId, target.holders);
    });
  }

  public static void set(LootPayloads.Set payload, ServerPlayer player) {
    Target target = target(player, payload.containerId());
    if (target == null) return;
    ResourceKey<LootTable> key = parse(StructureStudio.level(player).getServer(), payload.table());
    if (key == null && !payload.table().isBlank()) return;
    for (int i = 0; i < target.holders.size(); i++) {
      LootHolder holder = target.holders.get(i);
      if (!holder.exists()) continue;
      if (key == null) {
        if (holder.lootTable() != null) toContainer(holder, -1);
        continue;
      }
      if (holder.lootTable() == null) LootMemory.get(holder.server()).storeItems(holder.key(), holder.takeItems());
      holder.set(key, payload.seed() == 0 ? 0 : payload.seed() + i);
    }
    sendInfo(player, payload.containerId(), target.holders);
  }

  public static void roll(LootPayloads.Roll payload, ServerPlayer player) {
    Target target = target(player, payload.containerId());
    if (target == null) return;
    ResourceKey<LootTable> key = parse(StructureStudio.level(player).getServer(), payload.table());
    LootTable table = key == null ? LootTable.EMPTY : StructureStudio.level(player).getServer().reloadableRegistries().getLootTable(key);
    List<ItemStack> items = new ArrayList<>();
    for (int i = 0; i < target.holders.size(); i++) {
      LootHolder holder = target.holders.get(i);
      if (!holder.exists()) continue;
      SimpleContainer rolled = new SimpleContainer(holder.size());
      LootParams params = new LootParams.Builder(StructureStudio.level(player)).withParameter(LootContextParams.ORIGIN, holder.origin()).withLuck(player.getLuck()).withParameter(LootContextParams.THIS_ENTITY, player).create(LootContextParamSets.CHEST);
      table.fill(rolled, params, payload.seed() + i);
      for (int slot = 0; slot < rolled.getContainerSize(); slot++) items.add(rolled.getItem(slot));
    }
    Platform.send(player, new LootPayloads.Preview(payload.containerId(), items));
  }

  public static boolean canEdit(ServerPlayer player) {
    return !player.isSpectator() && StructureStudio.gamemaster(player) && StructureStudio.generator(player.level()) != null;
  }

  private static Target target(ServerPlayer player, int containerId) {
    AbstractContainerMenu menu = player.containerMenu;
    if (menu.containerId != containerId || !canEdit(player)) return null;
    Target target = OPEN.get(menu);
    return target != null && target.player == player ? target : null;
  }

  private static ResourceKey<LootTable> parse(MinecraftServer server, String text) {
    Identifier id = Identifier.tryParse(text.trim());
    if (text.isBlank() || id == null || tableIds(server).noneMatch(id::equals)) return null;
    return ResourceKey.create(Registries.LOOT_TABLE, id);
  }

  private static Stream<Identifier> tableIds(MinecraftServer server) {
    //? if >=1.21.6 {
    return server.reloadableRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE).listElementIds().map(ResourceKey::identifier);
    //?} else {
    /*return server.reloadableRegistries().getKeys(Registries.LOOT_TABLE).stream();
    *///?}
  }

  private static List<LootHolder> holders(AbstractContainerMenu menu, ServerLevel level) {
    for (Slot slot : menu.slots) {
      if (slot.container instanceof Inventory) continue;
      return holders(slot.container, level);
    }
    return List.of();
  }

  private static List<LootHolder> holders(Container container, ServerLevel level) {
    if (container instanceof RandomizableContainerBlockEntity block) return List.of(new LootHolder.Block(level, block.getBlockPos()));
    if (container instanceof ContainerEntity entity) return List.of(new LootHolder.Entity(entity));
    if (container instanceof CompoundContainerAccessor compound && compound.structureStudio$first() instanceof RandomizableContainerBlockEntity first && compound.structureStudio$second() instanceof RandomizableContainerBlockEntity second) return List.of(new LootHolder.Block(level, first.getBlockPos()), new LootHolder.Block(level, second.getBlockPos()));
    return List.of();
  }

  private static void toContainer(LootHolder holder, int skipSlot) {
    LootMemory memory = LootMemory.get(holder.server());
    memory.remember(holder.key(), holder.lootTable().identifier().toString(), holder.seed());
    holder.set(null, 0);
    NonNullList<ItemStack> stacks = memory.takeItems(holder.key());
    if (stacks != null) holder.restoreItems(stacks, skipSlot);
  }

  public static void structureLoaded(ServerLevel level, BoundingBox box) {
    if (StructureStudio.generator(level) != null) LootMemory.get(level.getServer()).forgetInside(level.dimension(), box);
  }

  private static void sendInfo(ServerPlayer player, int containerId, List<LootHolder> holders) {
    LootHolder holder = holders.getFirst();
    if (!holder.exists()) return;
    LootPayloads.Info info;
    if (holder.lootTable() != null) info = new LootPayloads.Info(containerId, holder.lootTable().identifier().toString(), holder.seed(), true);
    else {
      LootMemory.Remembered remembered = LootMemory.get(holder.server()).remembered(holder.key());
      info = remembered == null ? new LootPayloads.Info(containerId, "", 0, false) : new LootPayloads.Info(containerId, remembered.table(), remembered.seed(), false);
    }
    Platform.send(player, info);
  }
}
