package com.suiranoil.skinrestorer.proxy;

import java.io.File;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import com.suiranoil.skinrestorer.command.CommandSkin;
import com.suiranoil.skinrestorer.config.SkinConfig;
import com.suiranoil.skinrestorer.network.PacketHandler;
import com.suiranoil.skinrestorer.service.SkinService;

public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
        SkinConfig.init(event.getSuggestedConfigurationFile());
        PacketHandler.init();

        MinecraftForge.EVENT_BUS.register(this);
        FMLCommonHandler.instance().bus().register(this);

        File skinConfigDir = new File(event.getModConfigurationDirectory(), "skinrestorer");
        SkinService.getInstance().init(skinConfigDir);
    }

    public void init(FMLInitializationEvent event) {}

    public void postInit(FMLPostInitializationEvent event) {}

    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandSkin());
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            SkinService.getInstance().handlePlayerJoin((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public void onStartTracking(StartTracking event) {
        if (event.entityPlayer instanceof EntityPlayerMP && event.target instanceof EntityPlayerMP) {
            SkinService.getInstance().handleStartTracking((EntityPlayerMP) event.entityPlayer, (EntityPlayerMP) event.target);
        }
    }
}
