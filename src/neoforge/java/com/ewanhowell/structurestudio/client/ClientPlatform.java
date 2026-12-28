package com.ewanhowell.structurestudio.client;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//? if >=1.21.6 {
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
//?} else {
/*import net.neoforged.neoforge.network.PacketDistributor;
*///?}

import java.util.Set;

public final class ClientPlatform {
  public static void sendToServer(CustomPacketPayload payload) {
    //? if >=1.21.6 {
    ClientPacketDistributor.sendToServer(payload);
    //?} else {
    /*PacketDistributor.sendToServer(payload);
    *///?}
  }

  public static Set<String> entitySaveMethods() {
    return Set.of("addAdditionalSaveData", "saveWithoutId");
  }
}
