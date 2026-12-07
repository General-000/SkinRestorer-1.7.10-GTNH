package com.suiranoil.skinrestorer.storage;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.suiranoil.skinrestorer.model.SkinData;

public class SkinStorage {

    private final File storageDir;
    private final Gson gson;
    private final Map<UUID, SkinData> uuidCache = new ConcurrentHashMap<>();
    private final Map<String, SkinData> nameCache = new ConcurrentHashMap<>();
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "SkinRestorer-Storage-IO");
        t.setDaemon(true);
        return t;
    });

    public SkinStorage(File configDir) {
        this.storageDir = new File(configDir, "saved_skins");
        if (!storageDir.exists()) {
            storageDir.mkdirs();
        }
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        loadAll();
    }

    public void loadAll() {
        uuidCache.clear();
        nameCache.clear();

        File[] files = storageDir.listFiles((dir, name) -> name.endsWith(".json"));
        if (files == null) {
            return;
        }

        for (File file : files) {
            try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
                SkinData data = gson.fromJson(reader, SkinData.class);
                if (data != null && data.getUuid() != null) {
                    uuidCache.put(data.getUuid(), data);
                    if (data.getName() != null) {
                        nameCache.put(data.getName().toLowerCase(), data);
                    }
                }
            } catch (Exception e) {
                System.err.println(
                    "[SkinRestorer] Failed to load skin file: " + file.getName() + " - " + e.getMessage());
            }
        }
        System.out.println("[SkinRestorer] Loaded " + uuidCache.size() + " saved player skins.");
    }

    public SkinData get(UUID uuid) {
        if (uuid == null) return null;
        return uuidCache.get(uuid);
    }

    public SkinData getByName(String name) {
        if (name == null) return null;
        return nameCache.get(name.toLowerCase());
    }

    public void save(SkinData data) {
        if (data == null || data.getUuid() == null) return;

        uuidCache.put(data.getUuid(), data);
        if (data.getName() != null) {
            nameCache.put(data.getName().toLowerCase(), data);
        }

        ioExecutor.submit(() -> {
            File file = new File(storageDir, data.getUuid().toString() + ".json");
            try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
                gson.toJson(data, writer);
            } catch (Exception e) {
                System.err.println(
                    "[SkinRestorer] Failed to save skin file: " + file.getName() + " - " + e.getMessage());
            }
        });
    }

    public void remove(UUID uuid) {
        if (uuid == null) return;
        SkinData removed = uuidCache.remove(uuid);
        if (removed != null && removed.getName() != null) {
            nameCache.remove(removed.getName().toLowerCase());
        }

        ioExecutor.submit(() -> {
            File file = new File(storageDir, uuid.toString() + ".json");
            if (file.exists()) {
                file.delete();
            }
        });
    }

    public void removeByName(String name) {
        if (name == null || name.isEmpty()) return;
        SkinData removed = nameCache.remove(name.toLowerCase());
        if (removed != null && removed.getUuid() != null) {
            remove(removed.getUuid());
        }
    }

    public Map<UUID, SkinData> getAll() {
        return uuidCache;
    }
}
