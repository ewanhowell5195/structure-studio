package com.ewanhowell.structurestudio.mixin;

//? if <1.21.6 {
/*import com.ewanhowell.structurestudio.Nbt;
*///?}
import com.ewanhowell.structurestudio.StructureStudioGenerator;
import com.ewanhowell.structurestudio.tracking.UnsavedTracker;
import com.mojang.logging.LogUtils;
//? if <1.21.6 {
/*import net.minecraft.core.HolderLookup;
*///?}
import net.minecraft.core.Vec3i;
//? if <1.21.6 {
/*import net.minecraft.nbt.CompoundTag;
*///?}
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
//?}
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StructureBlockEntity.class)
public abstract class StructureBlockEntityMixin {
  @Unique
  private static final Logger structureStudio$LOGGER = LogUtils.getLogger();

  @Shadow
  private String author;

  @Shadow
  private Vec3i structureSize;

  @Inject(method = "loadAdditional", at = @At("TAIL"))
  //? if >=1.21.6 {
  private void structureStudio$loaded(ValueInput input, CallbackInfo info) {
    structureStudio$unclamp(input.getIntOr("sizeX", 0), input.getIntOr("sizeY", 0), input.getIntOr("sizeZ", 0));
  }
  //?} else {
  /*private void structureStudio$loaded(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo info) {
    structureStudio$unclamp(Nbt.getInt(tag, "sizeX"), Nbt.getInt(tag, "sizeY"), Nbt.getInt(tag, "sizeZ"));
  }
  *///?}

  @Unique
  private void structureStudio$unclamp(int x, int y, int z) {
    if (StructureStudioGenerator.AUTHOR.equals(author)) structureSize = new Vec3i(Math.max(structureSize.getX(), x), Math.max(structureSize.getY(), y), Math.max(structureSize.getZ(), z));
  }

  @Inject(method = "saveStructure(Z)Z", at = @At("HEAD"), cancellable = true)
  private void structureStudio$saving(boolean writeToDisk, CallbackInfoReturnable<Boolean> info) {
    StructureBlockEntity blockEntity = (StructureBlockEntity) (Object) this;
    if (!UnsavedTracker.active(blockEntity.getLevel())) return;
    ServerLevel level = (ServerLevel) blockEntity.getLevel();
    BoundingBox box = StructureStudioGenerator.boxAt(blockEntity.getBlockPos().offset(blockEntity.getStructurePos()), structureSize);
    if (StructureStudioGenerator.isOversized(structureSize) && box.maxY() > level.getMaxY()) {
      structureStudio$LOGGER.error("Couldn't save {}, it is {} blocks tall and goes past the top of the world", blockEntity.getStructureName(), structureSize.getY());
      info.setReturnValue(false);
      return;
    }
    UnsavedTracker.load(level, box);
  }

  @Inject(method = "saveStructure(Z)Z", at = @At("RETURN"))
  private void structureStudio$saved(boolean writeToDisk, CallbackInfoReturnable<Boolean> info) {
    if (writeToDisk && info.getReturnValueZ()) UnsavedTracker.saved((StructureBlockEntity) (Object) this);
  }
}
