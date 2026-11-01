package com.suiranoil.skinrestorer.network;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.entity.player.EntityPlayerMP;

public class PacketHandler {

    public static final SimpleNetworkWrapper INSTANCE = NetworkRegistry.INSTANCE.newSimpleChannel("skinrestorer");
    private static int packetId = 0;

    public static void init() {
        INSTANCE.registerMessage(PacketSyncSkin.Handler.class, PacketSyncSkin.class, packetId++, Side.CLIENT);
        INSTANCE.registerMessage(PacketRequestSkin.Handler.class, PacketRequestSkin.class, packetId++, Side.SERVER);
    }

    public static void sendToAll(IMessage message) {
        INSTANCE.sendToAll(message);
    }

    public static void sendToPlayer(IMessage message, EntityPlayerMP player) {
        if (player != null && player.playerNetServerHandler != null) {
            INSTANCE.sendTo(message, player);
        }
    }

    public static void sendToServer(IMessage message) {
        INSTANCE.sendToServer(message);
    }
}
