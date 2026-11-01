package com.suiranoil.skinrestorer.compat;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.google.common.cache.LoadingCache;
import lain.mods.skins.api.SkinProviderAPI;
import lain.mods.skins.api.interfaces.IPlayerProfile;
import lain.mods.skins.api.interfaces.ISkin;
import lain.mods.skins.api.interfaces.ISkinProvider;
import lain.mods.skins.api.interfaces.ISkinProviderService;
import lain.mods.skins.impl.LegacyConversion;
import lain.mods.skins.impl.SkinData;

import com.suiranoil.skinrestorer.client.ClientSkinEntry;
import com.suiranoil.skinrestorer.client.ClientSkinManager;

public class SkinPortCompat {

    private static SkinPortSkinProvider skinProvider;
    private static SkinPortCapeProvider capeProvider;

    public static void init() {
        try {
            skinProvider = new SkinPortSkinProvider();
            capeProvider = new SkinPortCapeProvider();

            registerTopPriority(SkinProviderAPI.SKIN, skinProvider);
            registerTopPriority(SkinProviderAPI.CAPE, capeProvider);
            System.out.println("[SkinRestorer] Successfully integrated with SkinPort API!");
        } catch (Throwable t) {
            System.err.println("[SkinRestorer] Error registering SkinPort providers: " + t.getMessage());
            t.printStackTrace();
        }
    }

    @SuppressWarnings("unchecked")
    private static void registerTopPriority(ISkinProviderService service, ISkinProvider provider) {
        try {
            Field providersField = null;
            for (Field f : service.getClass().getDeclaredFields()) {
                if (List.class.isAssignableFrom(f.getType())) {
                    providersField = f;
                    break;
                }
            }
            if (providersField != null) {
                providersField.setAccessible(true);
                List<ISkinProvider> list = (List<ISkinProvider>) providersField.get(service);
                list.add(0, provider);
                return;
            }
        } catch (Throwable ignored) {}
        service.registerProvider(provider);
    }

    public static String resolveSkinType(ClientSkinEntry entry) {
        if (entry == null) return "default";
        String model = entry.getModel();
        if ("slim".equalsIgnoreCase(model) || "alex".equalsIgnoreCase(model)) {
            return "slim";
        }
        if (entry.getSkinBytes() != null) {
            try {
                String judged = SkinData.judgeSkinType(entry.getSkinBytes());
                if ("slim".equalsIgnoreCase(judged)) {
                    return "slim";
                }
            } catch (Throwable ignored) {}
        }
        return "default";
    }

    public static void notifyProfileUpdated(UUID uuid, String name) {
        if (name != null && !name.trim().isEmpty()) {
            String key = name.trim().toLowerCase();
            ClientSkinEntry entry = ClientSkinManager.getInstance().getSkinDirect(uuid, name);
            if (entry != null) {
                if (skinProvider != null && entry.isSkinReady()) {
                    SkinData sd = skinProvider.skinDataMap.computeIfAbsent(key, k -> {
                        SkinData d = new SkinData();
                        try {
                            d.setSkinFilter(LegacyConversion.createFilter());
                        } catch (Throwable ignored) {}
                        return d;
                    });
                    String skinType = resolveSkinType(entry);
                    sd.put(entry.getSkinBytes(), skinType);
                }
                if (capeProvider != null && entry.isCapeReady()) {
                    SkinData cd = capeProvider.capeDataMap.computeIfAbsent(key, k -> new SkinData());
                    cd.put(entry.getCapeBytes(), "cape");
                }
            } else {
                if (skinProvider != null) skinProvider.skinDataMap.remove(key);
                if (capeProvider != null) capeProvider.capeDataMap.remove(key);
            }
        }
        invalidateCache(SkinProviderAPI.SKIN);
        invalidateCache(SkinProviderAPI.CAPE);
    }

    private static void invalidateCache(ISkinProviderService service) {
        if (service == null) return;
        try {
            for (Field f : service.getClass().getDeclaredFields()) {
                if (LoadingCache.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    LoadingCache<?, ?> cache = (LoadingCache<?, ?>) f.get(service);
                    if (cache != null) {
                        cache.invalidateAll();
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    public static class SkinPortSkinProvider implements ISkinProvider {
        final Map<String, SkinData> skinDataMap = new ConcurrentHashMap<>();

        @Override
        public ISkin getSkin(IPlayerProfile profile) {
            if (profile == null) return null;
            UUID uuid = profile.getPlayerID();
            String name = profile.getPlayerName();
            if (name == null || name.trim().isEmpty()) return null;

            String key = name.trim().toLowerCase();
            SkinData data = skinDataMap.computeIfAbsent(key, k -> {
                SkinData sd = new SkinData();
                try {
                    sd.setSkinFilter(LegacyConversion.createFilter());
                } catch (Throwable ignored) {}
                return sd;
            });

            ClientSkinEntry entry = ClientSkinManager.getInstance().getSkin(uuid, name);
            if (entry != null && entry.isSkinReady()) {
                String skinType = resolveSkinType(entry);
                data.put(entry.getSkinBytes(), skinType);
            }

            return data;
        }
    }

    public static class SkinPortCapeProvider implements ISkinProvider {
        final Map<String, SkinData> capeDataMap = new ConcurrentHashMap<>();

        @Override
        public ISkin getSkin(IPlayerProfile profile) {
            if (profile == null) return null;
            UUID uuid = profile.getPlayerID();
            String name = profile.getPlayerName();
            if (name == null || name.trim().isEmpty()) return null;

            String key = name.trim().toLowerCase();
            SkinData data = capeDataMap.computeIfAbsent(key, k -> new SkinData());

            ClientSkinEntry entry = ClientSkinManager.getInstance().getSkin(uuid, name);
            if (entry != null && entry.isCapeReady()) {
                data.put(entry.getCapeBytes(), "cape");
            }

            return data;
        }
    }
}
