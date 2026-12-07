package com.suiranoil.skinrestorer.service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.suiranoil.skinrestorer.model.SkinData;
import com.suiranoil.skinrestorer.util.HttpHelper;

public class SkinFetcher {

    private static final JsonParser PARSER = new JsonParser();

    public static SkinData fetchMojang(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        username = username.trim();

        try {
            // 1. Get UUID from Mojang API
            String profileUrl = "https://api.mojang.com/users/profiles/minecraft/"
                + HttpHelper.encodePathSegment(username);
            String profileJson = HttpHelper.getJson(profileUrl);
            if (profileJson == null || profileJson.isEmpty()) {
                return null;
            }

            JsonObject profileObj = PARSER.parse(profileJson).getAsJsonObject();
            if (!profileObj.has("id")) {
                return null;
            }
            String rawId = profileObj.get("id").getAsString();
            String exactName = profileObj.has("name") ? profileObj.get("name").getAsString() : username;

            // 2. Get session profile textures
            String sessionUrl = "https://sessionserver.mojang.com/session/minecraft/profile/" + rawId
                + "?unsigned=false";
            String sessionJson = HttpHelper.getJson(sessionUrl);
            if (sessionJson == null || sessionJson.isEmpty()) {
                return null;
            }

            JsonObject sessionObj = PARSER.parse(sessionJson).getAsJsonObject();
            if (!sessionObj.has("properties")) {
                return null;
            }

            JsonArray properties = sessionObj.getAsJsonArray("properties");
            for (JsonElement elem : properties) {
                JsonObject prop = elem.getAsJsonObject();
                if ("textures".equals(prop.get("name").getAsString())) {
                    String base64Value = prop.get("value").getAsString();
                    byte[] decodedBytes = Base64.getDecoder().decode(base64Value);
                    String texturesJson = new String(decodedBytes, StandardCharsets.UTF_8);

                    JsonObject texturesObj = PARSER.parse(texturesJson).getAsJsonObject();
                    if (texturesObj.has("textures")) {
                        JsonObject tex = texturesObj.getAsJsonObject("textures");
                        SkinData data = new SkinData();
                        data.setProvider("mojang");
                        data.setSkinTarget(exactName);

                        if (tex.has("SKIN")) {
                            JsonObject skinObj = tex.getAsJsonObject("SKIN");
                            if (skinObj.has("url")) {
                                data.setSkinUrl(skinObj.get("url").getAsString());
                            }
                            if (skinObj.has("metadata") && skinObj.getAsJsonObject("metadata").has("model")) {
                                String model = skinObj.getAsJsonObject("metadata").get("model").getAsString();
                                data.setModel(model);
                            } else {
                                data.setModel("classic");
                            }
                        }

                        if (tex.has("CAPE")) {
                            JsonObject capeObj = tex.getAsJsonObject("CAPE");
                            if (capeObj.has("url")) {
                                data.setCapeUrl(capeObj.get("url").getAsString());
                            }
                        }

                        if (data.hasCustomSkin()) {
                            return data;
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[SkinRestorer] Error fetching Mojang skin for " + username + ": " + e.getMessage());
        }
        return null;
    }

    public static SkinData fetchLittleSkin(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        username = username.trim();

        try {
            String url = "https://littleskin.cn/csl/" + HttpHelper.encodePathSegment(username) + ".json";
            String jsonStr = HttpHelper.getJson(url);
            if (jsonStr == null || jsonStr.trim().isEmpty()) {
                return null;
            }

            JsonElement rootElem = PARSER.parse(jsonStr);
            if (!rootElem.isJsonObject()) {
                return null;
            }

            JsonObject root = rootElem.getAsJsonObject();
            if (!root.has("skins") || !root.get("skins").isJsonObject()) {
                return null;
            }

            JsonObject skins = root.getAsJsonObject("skins");
            String skinHash = null;
            String model = "classic";

            if (skins.has("slim") && !skins.get("slim").isJsonNull()) {
                String h = skins.get("slim").getAsString().trim();
                if (!h.isEmpty()) {
                    skinHash = h;
                    model = "slim";
                }
            }
            if (skinHash == null && skins.has("default") && !skins.get("default").isJsonNull()) {
                String h = skins.get("default").getAsString().trim();
                if (!h.isEmpty()) {
                    skinHash = h;
                    model = "classic";
                }
            }
            if (skinHash == null) {
                return null;
            }

            SkinData data = new SkinData();
            data.setProvider("littleskin");
            String exactName = (root.has("username") && !root.get("username").isJsonNull())
                ? root.get("username").getAsString()
                : username;
            data.setSkinTarget(exactName);
            data.setSkinUrl("https://littleskin.cn/textures/" + skinHash);
            data.setModel(model);

            if (root.has("cape") && !root.get("cape").isJsonNull()) {
                String capeHash = root.get("cape").getAsString().trim();
                if (!capeHash.isEmpty()) {
                    data.setCapeUrl("https://littleskin.cn/textures/" + capeHash);
                }
            }

            if (data.hasCustomSkin()) {
                return data;
            }
        } catch (Exception e) {
            System.err.println(
                "[SkinRestorer] Error fetching LittleSkin skin for " + username + ": " + e.getMessage());
        }
        return null;
    }

    public static SkinData fetchElyBy(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        username = username.trim();
        String encoded = HttpHelper.encodePathSegment(username);

        try {
            // 1. Try Ely.by textures JSON endpoint
            String texturesEndpoint = "http://skinsystem.ely.by/textures/" + encoded;
            String jsonStr = HttpHelper.getJson(texturesEndpoint);
            if (jsonStr == null || jsonStr.trim().isEmpty()) {
                jsonStr = HttpHelper.getJson(texturesEndpoint + "?proxy=true");
            }

            if (jsonStr != null && !jsonStr.trim().isEmpty()) {
                JsonElement rootElem = PARSER.parse(jsonStr);
                if (rootElem.isJsonObject()) {
                    JsonObject root = rootElem.getAsJsonObject();
                    SkinData data = new SkinData();
                    data.setProvider("ely.by");
                    data.setSkinTarget(username);

                    if (root.has("SKIN")) {
                        JsonObject skinObj = root.getAsJsonObject("SKIN");
                        if (skinObj.has("url")) {
                            data.setSkinUrl(skinObj.get("url").getAsString());
                        }
                        if (skinObj.has("metadata") && skinObj.getAsJsonObject("metadata").has("model")) {
                            data.setModel(skinObj.getAsJsonObject("metadata").get("model").getAsString());
                        } else {
                            data.setModel("classic");
                        }
                    }

                    if (root.has("CAPE")) {
                        JsonObject capeObj = root.getAsJsonObject("CAPE");
                        if (capeObj.has("url")) {
                            data.setCapeUrl(capeObj.get("url").getAsString());
                        }
                    }

                    if (data.hasCustomSkin()) {
                        return data;
                    }
                }
            }

            // 2. Direct PNG check fallback
            String directPngUrl = "http://skinsystem.ely.by/skins/" + encoded + ".png";
            if (HttpHelper.checkUrlExists(directPngUrl)) {
                SkinData data = new SkinData();
                data.setProvider("ely.by");
                data.setSkinTarget(username);
                data.setSkinUrl(directPngUrl);
                data.setModel("classic");

                String capePngUrl = "http://skinsystem.ely.by/cloaks/" + encoded + ".png";
                if (HttpHelper.checkUrlExists(capePngUrl)) {
                    data.setCapeUrl(capePngUrl);
                }
                return data;
            }
        } catch (Exception e) {
            System.err.println("[SkinRestorer] Error fetching Ely.by skin for " + username + ": " + e.getMessage());
        }
        return null;
    }

    public static SkinData fetchWeb(String url, String model) {
        if (url == null || url.trim().isEmpty()) {
            return null;
        }
        url = url.trim();
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return null;
        }

        try {
            if (HttpHelper.checkUrlExists(url)) {
                SkinData data = new SkinData();
                data.setProvider("web");
                data.setSkinTarget(url);
                data.setSkinUrl(url);
                data.setModel(model != null && model.equalsIgnoreCase("slim") ? "slim" : "classic");
                return data;
            }
        } catch (Exception e) {
            System.err.println("[SkinRestorer] Error checking web skin URL " + url + ": " + e.getMessage());
        }
        return null;
    }

    public static SkinData autoFetch(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }

        String[] providers = com.suiranoil.skinrestorer.config.SkinConfig.joinAutoFetchProviders;
        if (providers == null || providers.length == 0) {
            providers = new String[] { "mojang", "littleskin", "ely.by" };
        }

        for (String p : providers) {
            if ("mojang".equalsIgnoreCase(p)) {
                SkinData mojangData = fetchMojang(username);
                if (mojangData != null && mojangData.hasCustomSkin()) {
                    return mojangData;
                }
            } else if ("littleskin".equalsIgnoreCase(p) || "ls".equalsIgnoreCase(p)) {
                SkinData lsData = fetchLittleSkin(username);
                if (lsData != null && lsData.hasCustomSkin()) {
                    return lsData;
                }
            } else if ("ely.by".equalsIgnoreCase(p) || "elyby".equalsIgnoreCase(p)) {
                SkinData elyData = fetchElyBy(username);
                if (elyData != null && elyData.hasCustomSkin()) {
                    return elyData;
                }
            }
        }

        return null;
    }
}
