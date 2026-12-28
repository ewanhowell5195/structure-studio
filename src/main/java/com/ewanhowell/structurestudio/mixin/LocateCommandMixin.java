package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.LocateStructure;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
//? if >=26.4 {
import net.minecraft.commands.arguments.ResourceOrTagArgument;
//?} else {
/*import net.minecraft.commands.arguments.ResourceOrTagKeyArgument;
*///?}
import net.minecraft.server.commands.LocateCommand;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocateCommand.class)
public class LocateCommandMixin {
  @Inject(method = "locateStructure", at = @At("HEAD"), cancellable = true)
  //? if >=26.4 {
  private static void structureStudio$locateTemplates(CommandSourceStack source, ResourceOrTagArgument.Result<Structure> structure, CallbackInfoReturnable<Integer> info) throws CommandSyntaxException {
  //?} else {
  /*private static void structureStudio$locateTemplates(CommandSourceStack source, ResourceOrTagKeyArgument.Result<Structure> structure, CallbackInfoReturnable<Integer> info) throws CommandSyntaxException {
  *///?}
    Integer result = LocateStructure.locate(source, structure.asPrintable());
    if (result != null) info.setReturnValue(result);
  }
}
