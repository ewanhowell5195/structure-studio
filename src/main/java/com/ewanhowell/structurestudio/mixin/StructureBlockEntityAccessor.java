package com.ewanhowell.structurestudio.mixin;

import net.minecraft.world.level.block.entity.StructureBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StructureBlockEntity.class)
public interface StructureBlockEntityAccessor {
  @Accessor("author")
  String structureStudio$author();
}
