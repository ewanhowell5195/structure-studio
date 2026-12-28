package com.ewanhowell.structurestudio.mixin;

//? if >=26.4 {
import com.ewanhowell.structurestudio.client.StructureStudioClient;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
//?}
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
//? if >=26.4 {
import net.minecraft.world.level.block.entity.BlockEntityTypes;
//?}
import org.spongepowered.asm.mixin.Mixin;
//? if >=26.4 {
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;
//?}

@Mixin(BlockEntityRenderers.class)
public abstract class BlockEntityRenderersMixin {
  //? if >=26.4 {
  @Inject(method = "createEntityRenderers", at = @At("RETURN"), cancellable = true)
  private static void structureStudio$labelStructureBlocks(BlockEntityRendererProvider.Context context, CallbackInfoReturnable<Map<net.minecraft.world.level.block.entity.BlockEntityType<?>, BlockEntityRenderer<?, ?>>> info) {
    var renderers = new HashMap<>(info.getReturnValue());
    renderers.put(BlockEntityTypes.STRUCTURE_BLOCK, new StructureStudioClient.LabelledStructureBlockRenderer(context));
    info.setReturnValue(renderers);
  }
  //?}
}
