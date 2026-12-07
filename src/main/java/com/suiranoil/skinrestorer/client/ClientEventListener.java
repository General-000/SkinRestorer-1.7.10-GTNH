package com.suiranoil.skinrestorer.client;

import java.util.UUID;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

public class ClientEventListener {

    @SubscribeEvent
    public void onClientConnect(FMLNetworkEvent.ClientConnectedToServerEvent event) {
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.getSession() != null) {
                String username = mc.getSession().getUsername();
                UUID uuid = mc.getSession().func_148256_e() != null ? mc.getSession().func_148256_e().getId() : null;
                ClientSkinManager.getInstance().getSkin(uuid, username);
            }
        } catch (Throwable ignored) {}
    }

    @SubscribeEvent
    public void onClientDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        ClientSkinManager.getInstance().clearAll();
        NativeSkinApplier.reset();
    }

    @SubscribeEvent
    public void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.world != null && event.world.isRemote && event.entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) event.entity;
            ClientSkinManager.getInstance().getSkin(player.getUniqueID(), player.getCommandSenderName());
            ClientSkinManager.getInstance().markDirty();
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        NativeSkinApplier.onClientTick(event);
    }
}
