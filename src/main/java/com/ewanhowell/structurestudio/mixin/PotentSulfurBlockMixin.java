package com.ewanhowell.structurestudio.mixin;

//? if >=26.2 {
import com.ewanhowell.structurestudio.StructureStudio;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PotentSulfurBlock;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.PotentSulfurBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//?} else {
/*import net.minecraft.world.level.block.FallingBlock;
*///?}
import org.spongepowered.asm.mixin.Mixin;
//? if >=26.2 {
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
//?}

//? if >=26.2 {
@Mixin(PotentSulfurBlock.class)
//?} else {
/*@Mixin(FallingBlock.class)
*///?}
public class PotentSulfurBlockMixin {
  //? if >=26.2 {
  @Redirect(method = "getTicker", at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/block/entity/PotentSulfurBlockEntity;SERVER_WAITING_COUNTDOWN_TICKER:Lnet/minecraft/world/level/block/entity/BlockEntityTicker;"))
  private BlockEntityTicker<PotentSulfurBlockEntity> structureStudio$noCountdown(Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<?> type) {
    if (StructureStudio.generator(level) != null) return (tickLevel, pos, tickState, entity) -> {};
    return PotentSulfurBlockEntity.SERVER_WAITING_COUNTDOWN_TICKER;
  }
  //?}
}
