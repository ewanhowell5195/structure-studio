package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.StructureStudio;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;
import java.util.function.Predicate;

@Mixin(StructureTemplate.class)
public abstract class StructureTemplateMixin {
  @Redirect(method = "fillEntityList", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
  private <T extends Entity> List<T> structureStudio$skipItems(Level level, Class<T> type, AABB box, Predicate<? super T> filter) {
    if (StructureStudio.generator(level) == null) return level.getEntitiesOfClass(type, box, filter);
    return level.getEntitiesOfClass(type, box, entity -> filter.test(entity) && !(entity instanceof ItemEntity));
  }
}
