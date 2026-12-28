package com.ewanhowell.structurestudio.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.MappingResolver;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
*///?}

import java.util.Set;

public final class ClientPlatform {
  public static void sendToServer(CustomPacketPayload payload) {
    ClientPlayNetworking.send(payload);
  }

  public static Set<String> entitySaveMethods() {
    //? if >=26.1 {
    return Set.of("addAdditionalSaveData", "saveWithoutId");
    //?} else if >=1.21.6 {
    /*MappingResolver resolver = FabricLoader.getInstance().getMappingResolver();
    String entity = resolver.unmapClassName("intermediary", Entity.class.getName());
    String output = descriptor(resolver, ValueOutput.class);
    return Set.of(resolver.mapMethodName("intermediary", entity, "method_5652", "(" + output + ")V"), resolver.mapMethodName("intermediary", entity, "method_5647", "(" + output + ")V"));
    *///?} else {
    /*MappingResolver resolver = FabricLoader.getInstance().getMappingResolver();
    String entity = resolver.unmapClassName("intermediary", Entity.class.getName());
    String tag = descriptor(resolver, CompoundTag.class);
    return Set.of(resolver.mapMethodName("intermediary", entity, "method_5652", "(" + tag + ")V"), resolver.mapMethodName("intermediary", entity, "method_5647", "(" + tag + ")" + tag));
    *///?}
  }

  private static String descriptor(MappingResolver resolver, Class<?> type) {
    return "L" + resolver.unmapClassName("intermediary", type.getName()).replace('.', '/') + ";";
  }
}
