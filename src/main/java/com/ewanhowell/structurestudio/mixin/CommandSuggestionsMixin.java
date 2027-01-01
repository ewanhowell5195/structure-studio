package com.ewanhowell.structurestudio.mixin;

import com.ewanhowell.structurestudio.StudioWorldPayload;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {
  @Shadow
  @Final
  EditBox input;

  @Inject(method = "sortSuggestions", at = @At("RETURN"))
  private void structureStudio$closestFirst(Suggestions suggestions, CallbackInfoReturnable<List<Suggestion>> info) {
    if (!StudioWorldPayload.clientInStudioWorld) return;
    String command = input.getValue().substring(0, input.getCursorPosition());
    String typed = command.substring(command.lastIndexOf(' ') + 1).toLowerCase(Locale.ROOT);
    info.getReturnValue().sort(Comparator.comparingInt(suggestion -> structureStudio$distance(suggestion.getText(), typed)));
  }

  @Unique
  private static int structureStudio$distance(String id, String typed) {
    String name = id.substring(id.indexOf(':') + 1);
    if (id.startsWith(typed) || name.startsWith(typed)) return 0;
    return SuggestionContext.matchesSubStr(typed, name) ? 1 : 2;
  }
}
