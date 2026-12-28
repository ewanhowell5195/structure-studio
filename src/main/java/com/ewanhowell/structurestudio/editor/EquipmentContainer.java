package com.ewanhowell.structurestudio.editor;

import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class EquipmentContainer implements Container {
  private final LivingEntity entity;

  public EquipmentContainer(LivingEntity entity) {
    this.entity = entity;
  }

  @Override
  public int getContainerSize() {
    return EntityEditorMenu.EQUIPMENT_SLOTS.length;
  }

  @Override
  public boolean isEmpty() {
    for (EquipmentSlot slot : EntityEditorMenu.EQUIPMENT_SLOTS) if (!entity.getItemBySlot(slot).isEmpty()) return false;
    return true;
  }

  @Override
  public ItemStack getItem(int index) {
    return entity.getItemBySlot(EntityEditorMenu.EQUIPMENT_SLOTS[index]);
  }

  @Override
  public ItemStack removeItem(int index, int count) {
    ItemStack stack = getItem(index);
    if (stack.isEmpty()) return ItemStack.EMPTY;
    ItemStack removed = stack.split(count);
    setItem(index, stack);
    return removed;
  }

  @Override
  public ItemStack removeItemNoUpdate(int index) {
    ItemStack stack = getItem(index);
    setItem(index, ItemStack.EMPTY);
    return stack;
  }

  @Override
  public void setItem(int index, ItemStack stack) {
    entity.setItemSlot(EntityEditorMenu.EQUIPMENT_SLOTS[index], stack);
  }

  @Override
  public void setChanged() {
  }

  @Override
  public boolean stillValid(Player player) {
    return entity.isAlive();
  }

  @Override
  public void clearContent() {
    for (EquipmentSlot slot : EntityEditorMenu.EQUIPMENT_SLOTS) entity.setItemSlot(slot, ItemStack.EMPTY);
  }
}
