package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.folder.SaveFolder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.stream.Stream;

@Mixin(StructureTemplateManager.class)
public abstract class StructureTemplateManagerMixin {
  @Shadow
  public abstract Optional<StructureTemplate> get(Identifier id);

  @Inject(method = "tryLoad", at = @At("HEAD"), cancellable = true)
  private void structureStudio$load(Identifier id, CallbackInfoReturnable<Optional<StructureTemplate>> info) {
    if (SaveFolder.has(id)) info.setReturnValue(SaveFolder.load(id));
  }

  @Inject(method = "listTemplates", at = @At("RETURN"), cancellable = true)
  private void structureStudio$list(CallbackInfoReturnable<Stream<Identifier>> info) {
    if (SaveFolder.active() != null) info.setReturnValue(Stream.concat(SaveFolder.structures(), info.getReturnValue()).distinct());
  }

  @Inject(method = "save(Lnet/minecraft/resources/Identifier;)Z", at = @At("HEAD"), cancellable = true)
  private void structureStudio$save(Identifier id, CallbackInfoReturnable<Boolean> info) {
    if (SaveFolder.active() != null) info.setReturnValue(get(id).map(template -> SaveFolder.save(id, template)).orElse(false));
  }
}
