package com.ewanhowell.structurestudio.editor;

import com.ewanhowell.structurestudio.Nbt;
import com.ewanhowell.structurestudio.Platform;
import com.ewanhowell.structurestudio.ValueIo;
import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import com.ewanhowell.structurestudio.loot.LootTargets;
import com.ewanhowell.structurestudio.mixin.AbstractHorseAccessor;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
//? if >=1.21.2 {
import net.minecraft.world.item.equipment.Equippable;
//?} else {
/*import net.minecraft.world.item.Equipable;
*///?}
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class EntityEditorMenu extends AbstractContainerMenu {
  public static final EquipmentSlot[] EQUIPMENT_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.BODY};
  private static final Identifier[] EQUIPMENT_ICONS = {InventoryMenu.EMPTY_ARMOR_SLOT_HELMET, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS, null, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD, null};
  public static final int WIDTH = 230;
  public static final int INVENTORY_X = 35;
  public static final int TOP = 16;
  private static final int ENTITY_INVENTORY_Y = TOP + 84;

  public final int entityId;
  public final Identifier typeId;
  public final boolean hasEquipment;
  public final boolean hasBody;
  public final boolean isMob;
  public final int inventorySize;
  public final int equipmentCount;
  public final int playerLabelY;
  public final int height;
  public CompoundTag snapshot;
  public int snapshotVersion;
  public boolean slotsShown = true;
  private final Entity entity;

  public record OpenData(int entityId, Identifier typeId, boolean hasEquipment, boolean hasBody, boolean isMob, int inventorySize, CompoundTag snapshot) {
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenData> STREAM_CODEC = StreamCodec.of((buf, data) -> {
      buf.writeVarInt(data.entityId());
      buf.writeIdentifier(data.typeId());
      buf.writeBoolean(data.hasEquipment());
      buf.writeBoolean(data.hasBody());
      buf.writeBoolean(data.isMob());
      buf.writeVarInt(data.inventorySize());
      ByteBufCodecs.COMPOUND_TAG.encode(buf, data.snapshot());
    }, buf -> new OpenData(buf.readVarInt(), buf.readIdentifier(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), ByteBufCodecs.COMPOUND_TAG.decode(buf)));

    public static OpenData of(Entity entity) {
      return new OpenData(entity.getId(), BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()), entity instanceof LivingEntity && !(entity instanceof Player), entity instanceof LivingEntity living && living.canUseSlot(EquipmentSlot.BODY), entity instanceof Mob, inventory(entity).getContainerSize(), ValueIo.saveEntity(entity));
    }
  }

  public EntityEditorMenu(int containerId, Inventory playerInventory, Entity entity, OpenData data) {
    super(Platform.entityEditor(), containerId);
    Container inventory = entity == null ? new SimpleContainer(data.inventorySize()) : inventory(entity);
    this.entity = entity;
    this.entityId = data.entityId();
    this.typeId = data.typeId();
    this.hasEquipment = data.hasEquipment();
    this.hasBody = data.hasBody();
    this.isMob = data.isMob();
    this.inventorySize = inventory.getContainerSize();
    this.snapshot = data.snapshot();
    if (hasEquipment) {
      Container equipment = entity instanceof LivingEntity living ? new EquipmentContainer(living) : new SimpleContainer(EQUIPMENT_SLOTS.length);
      for (int i = 0; i < EQUIPMENT_SLOTS.length; i++) {
        addSlot(new EditorSlot(equipment, i, equipmentX(i), equipmentY(i), hasBody || EQUIPMENT_SLOTS[i] != EquipmentSlot.BODY, EQUIPMENT_ICONS[i]));
      }
    }
    equipmentCount = slots.size();
    int columns = Math.min(9, inventorySize);
    int rows = (inventorySize + 8) / 9;
    int entityInventoryX = (WIDTH - columns * 18) / 2 + 1;
    for (int i = 0; i < inventorySize; i++) addSlot(new EditorSlot(inventory, i, entityInventoryX + i % 9 * 18, ENTITY_INVENTORY_Y + i / 9 * 18, true, null));
    playerLabelY = inventorySize > 0 ? ENTITY_INVENTORY_Y + rows * 18 + 3 : TOP + 87;
    int playerY = playerLabelY + 11;
    height = playerY + 82;
    for (int row = 0; row < 3; row++) {
      for (int column = 0; column < 9; column++) addSlot(new EditorSlot(playerInventory, column + row * 9 + 9, INVENTORY_X + column * 18, playerY + row * 18, true, null));
    }
    for (int column = 0; column < 9; column++) addSlot(new EditorSlot(playerInventory, column, INVENTORY_X + column * 18, playerY + 58, true, null));
  }

  public static int equipmentX(int index) {
    return index < 4 ? 8 : 120;
  }

  public static int equipmentY(int index) {
    return TOP + 8 + (index < 4 ? index : index - 4) * 18;
  }

  private static Container inventory(Entity entity) {
    if (entity instanceof AbstractVillager villager) return villager.getInventory();
    if (entity instanceof AbstractHorse horse) return ((AbstractHorseAccessor) horse).structureStudio$inventory();
    return new SimpleContainer(0);
  }

  public void apply(CompoundTag tag) {
    CompoundTag next = tag.copy();
    CompoundTag current = ValueIo.saveEntity(entity);
    if (!Nbt.contains(next, "Pos", Tag.TAG_LIST)) next.put("Pos", current.get("Pos"));
    Nbt.putUuid(next, "UUID", entity.getUUID());
    UnsavedTracker.touchEntity(entity);
    ValueIo.loadEntity(entity, next);
    UnsavedTracker.touchEntity(entity);
  }

  @Override
  public void broadcastChanges() {
    super.broadcastChanges();
    if (entity == null) return;
    CompoundTag tag = ValueIo.saveEntity(entity);
    if (tag.equals(snapshot)) return;
    snapshot = tag;
    UnsavedTracker.touchEntity(entity);
    for (ServerPlayer player : ((ServerLevel) entity.level()).players()) if (player.containerMenu == this) Platform.send(player, new EditorPayloads.Snapshot(containerId, tag));
    if (entity instanceof LivingEntity living) {
      List<Pair<EquipmentSlot, ItemStack>> equipment = new ArrayList<>();
      for (EquipmentSlot slot : EquipmentSlot.values()) equipment.add(Pair.of(slot, living.getItemBySlot(slot).copy()));
      ((ServerLevel) entity.level()).getChunkSource().sendToTrackingPlayers(entity, new ClientboundSetEquipmentPacket(entity.getId(), equipment));
    }
  }

  @Override
  public ItemStack quickMoveStack(Player player, int index) {
    Slot slot = slots.get(index);
    if (!slot.hasItem()) return ItemStack.EMPTY;
    ItemStack stack = slot.getItem();
    ItemStack original = stack.copy();
    int entitySlots = equipmentCount + inventorySize;
    if (index < entitySlots) {
      if (!moveItemStackTo(stack, entitySlots, slots.size(), true)) return ItemStack.EMPTY;
    } else {
      boolean moved = false;
      //? if >=1.21.2 {
      Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
      EquipmentSlot target = equippable == null ? null : equippable.slot();
      //?} else {
      /*Equipable equipable = Equipable.get(stack);
      EquipmentSlot target = equipable == null ? null : equipable.getEquipmentSlot();
      *///?}
      int targetIndex = equipmentCount == 0 || target == null ? -1 : List.of(EQUIPMENT_SLOTS).indexOf(target);
      if (targetIndex >= 0 && slots.get(targetIndex).isActive()) moved = moveItemStackTo(stack, targetIndex, targetIndex + 1, false);
      if (!moved && inventorySize > 0) moved = moveItemStackTo(stack, equipmentCount, entitySlots, false);
      int mainHand = List.of(EQUIPMENT_SLOTS).indexOf(EquipmentSlot.MAINHAND);
      if (!moved && inventorySize == 0 && equipmentCount > 0) moved = moveItemStackTo(stack, mainHand, mainHand + 1, false);
      if (!moved) return ItemStack.EMPTY;
    }
    if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
    else slot.setChanged();
    return original;
  }

  @Override
  public boolean stillValid(Player player) {
    if (entity == null) return true;
    return entity.isAlive() && player.distanceToSqr(entity) < 64 * 64 && player instanceof ServerPlayer serverPlayer && LootTargets.canEdit(serverPlayer);
  }

  public class EditorSlot extends Slot {
    private final boolean usable;
    private final Identifier icon;

    public EditorSlot(Container container, int index, int x, int y, boolean usable, Identifier icon) {
      //? if >=26.4 {
      super(container, index, x, y, section(container, index, icon));
      //?} else {
      /*super(container, index, x, y);
      *///?}
      this.usable = usable;
      this.icon = icon;
    }

    //? if >=26.4 {
    private static Section section(Container container, int index, Identifier icon) {
      if (container instanceof Inventory) return index < 9 ? Section.HOTBAR : Section.INVENTORY;
      return icon == null ? Section.CONTAINER : Section.EQUIPMENT;
    }
    //?}

    @Override
    public boolean isActive() {
      return usable && slotsShown;
    }

    @Override
    //? if >=1.21.4 {
    public Identifier getNoItemIcon() {
      return icon;
    }
    //?} else {
    /*public Pair<Identifier, Identifier> getNoItemIcon() {
      return icon == null ? null : Pair.of(InventoryMenu.BLOCK_ATLAS, icon);
    }
    *///?}
  }
}
