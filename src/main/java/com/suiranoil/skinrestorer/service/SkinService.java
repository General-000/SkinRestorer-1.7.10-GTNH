package com.suiranoil.skinrestorer.service;

import java.io.File;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import net.minecraft.entity.player.EntityPlayerMP;
import com.suiranoil.skinrestorer.config.SkinConfig;
import com.suiranoil.skinrestorer.model.SkinData;
import com.suiranoil.skinrestorer.network.PacketHandler;
import com.suiranoil.skinrestorer.network.PacketSyncSkin;
import com.suiranoil.skinrestorer.storage.SkinStorage;

public class SkinService {

    private static final SkinService INSTANCE = new SkinService();

    private SkinStorage storage;
    private final ExecutorService executor = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "SkinRestorer-Worker");
        t.setDaemon(true);
        return t;
    });

    private SkinService() {}

    public static SkinService getInstance() {
        return INSTANCE;
    }

    public void init(File configDir) {
        this.storage = new SkinStorage(configDir);
    }

    public SkinData getSkin(UUID uuid) {
        return storage != null ? storage.get(uuid) : null;
    }

    public SkinData getSkinByName(String name) {
        return storage != null ? storage.getByName(name) : null;
    }

    public void handlePlayerJoin(EntityPlayerMP player) {
        if (player == null) return;
        UUID uuid = player.getUniqueID();
        String name = player.getCommandSenderName();

        // 1. Send all currently stored skins to joining player
        if (storage != null) {
            for (SkinData data : storage.getAll().values()) {
                if (data.hasCustomSkin()) {
                    PacketHandler.sendToPlayer(new PacketSyncSkin(data), player);
                }
            }
        }

        // 2. Check if this player has skin
        SkinData playerSkin = getSkin(uuid);
        if (playerSkin == null) {
            playerSkin = getSkinByName(name);
        }

        if (playerSkin != null && playerSkin.hasCustomSkin()) {
            playerSkin.setUuid(uuid);
            playerSkin.setName(name);
            storage.save(playerSkin);
            PacketHandler.sendToAll(new PacketSyncSkin(playerSkin));
        } else if (SkinConfig.joinAutoFetch) {
            // Auto fetch in background
            executor.submit(() -> {
                SkinData fetched = SkinFetcher.autoFetch(name);
                if (fetched != null && fetched.hasCustomSkin()) {
                    fetched.setUuid(uuid);
                    fetched.setName(name);
                    fetched.setLastUpdated(System.currentTimeMillis());
                    storage.save(fetched);
                    PacketHandler.sendToAll(new PacketSyncSkin(fetched));
                    System.out.println(
                        "[SkinRestorer] Auto-fetched skin for " + name + " via " + fetched.getProvider());
                }
            });
        }
    }

    public void handleStartTracking(EntityPlayerMP tracker, EntityPlayerMP target) {
        if (tracker == null || target == null) return;
        SkinData targetSkin = getSkin(target.getUniqueID());
        if (targetSkin == null) {
            targetSkin = getSkinByName(target.getCommandSenderName());
        }
        if (targetSkin != null && targetSkin.hasCustomSkin()) {
            PacketHandler.sendToPlayer(new PacketSyncSkin(targetSkin), tracker);
        }
    }

    public void setSkinAutoAsync(UUID uuid, String name, String targetUsername, SkinCallback callback) {
        executor.submit(() -> {
            try {
                SkinData data = SkinFetcher.autoFetch(targetUsername);
                if (data != null && data.hasCustomSkin()) {
                    data.setUuid(uuid);
                    data.setName(name);
                    data.setLastUpdated(System.currentTimeMillis());
                    storage.save(data);
                    PacketHandler.sendToAll(new PacketSyncSkin(data));
                    if (callback != null) {
                        callback.onSuccess(data);
                    }
                } else {
                    if (callback != null) {
                        callback.onFailure("未能在 Mojang / LittleSkin / Ely.by 找到 \"" + targetUsername + "\" 的皮肤。");
                    }
                }
            } catch (Exception e) {
                if (callback != null) {
                    callback.onFailure("拉取皮肤出错：" + e.getMessage());
                }
            }
        });
    }

    public void setSkinAsync(UUID uuid, String name, String provider, String target, String model,
        SkinCallback callback) {
        executor.submit(() -> {
            try {
                SkinData data = null;
                if ("mojang".equalsIgnoreCase(provider)) {
                    data = SkinFetcher.fetchMojang(target);
                } else if ("littleskin".equalsIgnoreCase(provider) || "ls".equalsIgnoreCase(provider)) {
                    data = SkinFetcher.fetchLittleSkin(target);
                } else if ("ely.by".equalsIgnoreCase(provider) || "elyby".equalsIgnoreCase(provider)) {
                    data = SkinFetcher.fetchElyBy(target);
                } else if ("web".equalsIgnoreCase(provider)) {
                    data = SkinFetcher.fetchWeb(target, model);
                } else {
                    if (callback != null) {
                        callback.onFailure("不支持的皮肤源：" + provider + "（可选：mojang / littleskin / ely.by / web）");
                    }
                    return;
                }

                if (data != null && data.hasCustomSkin()) {
                    data.setUuid(uuid);
                    data.setName(name);
                    data.setLastUpdated(System.currentTimeMillis());
                    storage.save(data);

                    // Broadcast to clients
                    PacketHandler.sendToAll(new PacketSyncSkin(data));

                    if (callback != null) {
                        callback.onSuccess(data);
                    }
                } else {
                    if (callback != null) {
                        callback.onFailure("未在 " + provider + " 找到对应皮肤或链接无法访问。");
                    }
                }
            } catch (Exception e) {
                if (callback != null) {
                    callback.onFailure("拉取皮肤出错：" + e.getMessage());
                }
            }
        });
    }

    public void clearSkin(UUID uuid, String name) {
        if (storage != null) {
            storage.remove(uuid);
            if (name != null && !name.isEmpty()) {
                storage.removeByName(name);
            }
        }
        PacketHandler.sendToAll(new PacketSyncSkin(uuid, name, "", "", "classic", true));
    }

    public void refreshSkinAsync(UUID uuid, String name, SkinCallback callback) {
        SkinData current = getSkin(uuid);
        if (current == null) {
            current = getSkinByName(name);
        }

        if (current != null && current.hasCustomSkin()) {
            setSkinAsync(uuid, name, current.getProvider(), current.getSkinTarget(), current.getModel(), callback);
        } else {
            setSkinAutoAsync(uuid, name, name, callback);
        }
    }

    public interface SkinCallback {
        void onSuccess(SkinData data);
        void onFailure(String reason);
    }
}
