package com.suiranoil.skinrestorer.client;

import java.util.UUID;
import net.minecraft.util.ResourceLocation;

public class ClientSkinEntry {

    private final UUID uuid;
    private final String name;
    private String skinUrl = "";
    private String capeUrl = "";
    private String model = "classic";
    private volatile byte[] skinBytes;
    private volatile byte[] capeBytes;
    private volatile boolean skinReady = false;
    private volatile boolean capeReady = false;
    private volatile boolean downloading = false;
    private ResourceLocation skinLocation;
    private ResourceLocation capeLocation;

    public ClientSkinEntry(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public String getSkinUrl() {
        return skinUrl;
    }

    public void setSkinUrl(String skinUrl) {
        this.skinUrl = skinUrl;
    }

    public String getCapeUrl() {
        return capeUrl;
    }

    public void setCapeUrl(String capeUrl) {
        this.capeUrl = capeUrl;
    }

    public String getModel() {
        return model != null && model.equalsIgnoreCase("slim") ? "slim" : "classic";
    }

    public void setModel(String model) {
        this.model = model != null && model.equalsIgnoreCase("slim") ? "slim" : "classic";
    }

    public byte[] getSkinBytes() {
        return skinBytes;
    }

    public void setSkinBytes(byte[] skinBytes) {
        this.skinBytes = skinBytes;
        this.skinReady = skinBytes != null && skinBytes.length > 0;
    }

    public byte[] getCapeBytes() {
        return capeBytes;
    }

    public void setCapeBytes(byte[] capeBytes) {
        this.capeBytes = capeBytes;
        this.capeReady = capeBytes != null && capeBytes.length > 0;
    }

    public boolean isSkinReady() {
        return skinReady;
    }

    public boolean isCapeReady() {
        return capeReady;
    }

    public boolean isDownloading() {
        return downloading;
    }

    public void setDownloading(boolean downloading) {
        this.downloading = downloading;
    }

    public ResourceLocation getSkinLocation() {
        return skinLocation;
    }

    public void setSkinLocation(ResourceLocation skinLocation) {
        this.skinLocation = skinLocation;
    }

    public ResourceLocation getCapeLocation() {
        return capeLocation;
    }

    public void setCapeLocation(ResourceLocation capeLocation) {
        this.capeLocation = capeLocation;
    }
}
