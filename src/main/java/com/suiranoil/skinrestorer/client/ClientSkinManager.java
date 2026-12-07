package com.suiranoil.skinrestorer.client;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import cpw.mods.fml.common.Loader;
import com.suiranoil.skinrestorer.compat.SkinPortCompat;
import com.suiranoil.skinrestorer.model.SkinData;
import com.suiranoil.skinrestorer.network.PacketHandler;
import com.suiranoil.skinrestorer.network.PacketRequestSkin;
import com.suiranoil.skinrestorer.network.PacketSyncSkin;
import com.suiranoil.skinrestorer.service.SkinFetcher;
import com.suiranoil.skinrestorer.util.HttpHelper;

public class ClientSkinManager {

    private static final ClientSkinManager INSTANCE = new ClientSkinManager();

    private final Map<UUID, ClientSkinEntry> skinsByUuid = new ConcurrentHashMap<>();
    private final Map<String, ClientSkinEntry> skinsByName = new ConcurrentHashMap<>();
    private final Set<String> requestedSkins = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean dirty = new AtomicBoolean(false);

    private final File cacheDir = new File("cachedImages/skinrestorer");
    private final ExecutorService downloadExecutor = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "SkinRestorer-Client-Download");
        t.setDaemon(true);
        return t;
    });

    private ClientSkinManager() {
        if (!cacheDir.exists()) {
            cacheDir.mkdirs();
        }
    }

    public static ClientSkinManager getInstance() {
        return INSTANCE;
    }

    public void markDirty() {
        dirty.set(true);
    }

    public boolean consumeDirty() {
        return dirty.getAndSet(false);
    }

    public void clearAll() {
        skinsByUuid.clear();
        skinsByName.clear();
        requestedSkins.clear();
        dirty.set(false);
    }

    public void onSyncReceived(PacketSyncSkin packet) {
        if (packet == null) return;
        UUID uuid = packet.getUuid();
        String name = packet.getName();

        ClientSkinEntry entry = getSkinDirect(uuid, name);
        if (entry == null) {
            entry = new ClientSkinEntry(uuid, name);
        }
        if (uuid != null) skinsByUuid.put(uuid, entry);
        if (name != null && !name.isEmpty()) skinsByName.put(name.toLowerCase(), entry);

        entry.setServerAuthoritative(true);

        if (packet.isClear()) {
            entry.setCleared(true);
            entry.setSkinUrl("");
            entry.setCapeUrl("");
            entry.setSkinBytes(null);
            entry.setCapeBytes(null);
            entry.bumpRevision();
            markDirty();
            if (Loader.isModLoaded("skinport")) {
                SkinPortCompat.notifyProfileUpdated(uuid, name);
            }
            return;
        }

        entry.setCleared(false);
        entry.setSkinUrl(packet.getSkinUrl());
        entry.setCapeUrl(packet.getCapeUrl());
        entry.setModel(packet.getModel());
        entry.bumpRevision();
        markDirty();

        // Only pre-download raw bytes for SkinPort; native SkinManager / SimpleSkinBackport downloads and caches directly.
        if (Loader.isModLoaded("skinport")) {
            String skinUrl = entry.getSkinUrl();
            if (skinUrl != null && !skinUrl.trim().isEmpty()) {
                loadOrDownloadSkin(entry, skinUrl, false);
            } else {
                entry.setSkinBytes(null);
            }

            String capeUrl = entry.getCapeUrl();
            if (capeUrl != null && !capeUrl.trim().isEmpty()) {
                loadOrDownloadSkin(entry, capeUrl, true);
            } else {
                entry.setCapeBytes(null);
            }
            SkinPortCompat.notifyProfileUpdated(entry.getUuid(), entry.getName());
        }
    }

    public void loadOrDownloadSkin(ClientSkinEntry entry, String url, boolean isCape) {
        String hash = hashUrl(url);
        File cachedFile = new File(cacheDir, (isCape ? "cape_" : "skin_") + hash + ".png");

        if (cachedFile.exists() && cachedFile.length() > 0) {
            try {
                byte[] bytes = Files.readAllBytes(cachedFile.toPath());
                if (isCape) {
                    entry.setCapeBytes(bytes);
                } else {
                    entry.setSkinBytes(bytes);
                }
                if (Loader.isModLoaded("skinport")) {
                    SkinPortCompat.notifyProfileUpdated(entry.getUuid(), entry.getName());
                }
                return;
            } catch (Exception ignored) {}
        }

        downloadExecutor.submit(() -> {
            try {
                byte[] bytes = HttpHelper.downloadBytes(url);
                if (bytes != null && bytes.length > 0) {
                    try (FileOutputStream fos = new FileOutputStream(cachedFile)) {
                        fos.write(bytes);
                    }
                    if (isCape) {
                        entry.setCapeBytes(bytes);
                    } else {
                        entry.setSkinBytes(bytes);
                    }
                    if (Loader.isModLoaded("skinport")) {
                        SkinPortCompat.notifyProfileUpdated(entry.getUuid(), entry.getName());
                    }
                }
            } catch (Exception e) {
                System.err.println(
                    "[SkinRestorer] Failed to download " + (isCape ? "cape" : "skin")
                        + " from "
                        + url
                        + ": "
                        + e.getMessage());
            }
        });
    }

    public ClientSkinEntry getSkinDirect(UUID uuid, String name) {
        if (uuid != null && skinsByUuid.containsKey(uuid)) {
            return skinsByUuid.get(uuid);
        }
        if (name != null && skinsByName.containsKey(name.toLowerCase())) {
            return skinsByName.get(name.toLowerCase());
        }
        return null;
    }

    public ClientSkinEntry getSkin(UUID uuid, String name) {
        if (uuid == null && (name == null || name.isEmpty())) return null;

        ClientSkinEntry entry = getSkinDirect(uuid, name);

        if (entry == null) {
            final ClientSkinEntry newEntry = new ClientSkinEntry(uuid, name);
            if (uuid != null) skinsByUuid.put(uuid, newEntry);
            if (name != null && !name.isEmpty()) skinsByName.put(name.toLowerCase(), newEntry);
            entry = newEntry;

            String key = (uuid != null ? uuid.toString() : "") + ":" + (name != null ? name.toLowerCase() : "");
            if (requestedSkins.add(key)) {
                // 1. Request from server (if server has SkinRestorer mod installed)
                try {
                    PacketHandler.sendToServer(new PacketRequestSkin(uuid, name));
                } catch (Throwable ignored) {}

                // 2. Client-side proactive resolution (fallback when server lacks mod or is offline-mode)
                if (name != null && !name.trim().isEmpty()) {
                    final String fetchName = name.trim();
                    downloadExecutor.submit(() -> {
                        try {
                            if (newEntry.isServerAuthoritative() || newEntry.hasSkinUrl() || newEntry.isCleared()) {
                                return;
                            }
                            SkinData fetched = SkinFetcher.autoFetch(fetchName);
                            if (fetched != null && fetched.hasCustomSkin()) {
                                if (newEntry.isServerAuthoritative() || newEntry.hasSkinUrl() || newEntry.isCleared()) {
                                    return;
                                }
                                newEntry.setSkinUrl(fetched.getSkinUrl());
                                newEntry.setCapeUrl(fetched.getCapeUrl());
                                newEntry.setModel(fetched.getModel());
                                newEntry.bumpRevision();
                                markDirty();
                                if (Loader.isModLoaded("skinport")) {
                                    if (newEntry.hasSkinUrl()) {
                                        loadOrDownloadSkin(newEntry, newEntry.getSkinUrl(), false);
                                    }
                                    if (newEntry.hasCapeUrl()) {
                                        loadOrDownloadSkin(newEntry, newEntry.getCapeUrl(), true);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            System.err.println(
                                "[SkinRestorer] Client auto-fetch failed for " + fetchName + ": " + e.getMessage());
                        }
                    });
                }
            }
        }
        return entry;
    }

    private String hashUrl(String url) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(url.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(url.hashCode());
        }
    }
}
