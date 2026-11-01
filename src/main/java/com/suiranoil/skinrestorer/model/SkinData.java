package com.suiranoil.skinrestorer.model;

import java.util.UUID;

public class SkinData {

    private UUID uuid;
    private String name;
    private String provider = "none";
    private String skinTarget = "";
    private String skinUrl = "";
    private String capeUrl = "";
    private String model = "classic"; // "classic" (steve) or "slim" (alex)
    private long lastUpdated;

    public SkinData() {}

    public SkinData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
        this.lastUpdated = System.currentTimeMillis();
    }

    public UUID getUuid() {
        return uuid;
    }

    public void setUuid(UUID uuid) {
        this.uuid = uuid;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getSkinTarget() {
        return skinTarget;
    }

    public void setSkinTarget(String skinTarget) {
        this.skinTarget = skinTarget;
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

    public long getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(long lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public boolean hasCustomSkin() {
        return skinUrl != null && !skinUrl.trim().isEmpty();
    }

    public boolean hasCustomCape() {
        return capeUrl != null && !capeUrl.trim().isEmpty();
    }

    @Override
    public String toString() {
        return "SkinData{" + "uuid=" + uuid + ", name='" + name + '\'' + ", provider='" + provider + '\'' + ", target='" + skinTarget + '\'' + ", model='" + model + '\'' + ", hasSkin=" + hasCustomSkin() + '}';
    }
}
