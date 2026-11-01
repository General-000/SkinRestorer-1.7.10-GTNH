package com.suiranoil.skinrestorer.config;

import java.io.File;
import net.minecraftforge.common.config.Configuration;

public class SkinConfig {

    public static boolean joinAutoFetch = true;
    public static String[] joinAutoFetchProviders = new String[] { "mojang", "ely.by" };
    public static boolean commandEnabled = true;
    public static int commandPermissionLevel = 0;
    public static int commandTargetsPermissionLevel = 2;
    public static int requestTimeoutMs = 6000;

    private static Configuration config;

    public static void init(File configFile) {
        if (config == null) {
            config = new Configuration(configFile);
            load();
        }
    }

    public static void load() {
        try {
            config.load();

            joinAutoFetch = config.getBoolean(
                "joinAutoFetch",
                "join",
                true,
                "Automatically fetch skins on player join if they don't have one set"
            );

            joinAutoFetchProviders = config.getStringList(
                "joinAutoFetchProviders",
                "join",
                new String[] { "mojang", "ely.by" },
                "Ordered list of skin providers to try during auto-fetch (supported: mojang, ely.by)"
            );

            commandEnabled = config.getBoolean(
                "commandEnabled",
                "command",
                true,
                "Enable /skin commands"
            );

            commandPermissionLevel = config.getInt(
                "commandPermissionLevel",
                "command",
                0,
                0,
                4,
                "Permission level required to change your own skin (0: everyone, 2: OP)"
            );

            commandTargetsPermissionLevel = config.getInt(
                "commandTargetsPermissionLevel",
                "command",
                2,
                0,
                4,
                "Permission level required to change skins of other players (2: OP)"
            );

            requestTimeoutMs = config.getInt(
                "requestTimeoutMs",
                "network",
                6000,
                1000,
                30000,
                "HTTP request timeout in milliseconds for skin API lookups"
            );

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (config.hasChanged()) {
                config.save();
            }
        }
    }
}
