package com.suiranoil.skinrestorer.client;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.resources.SkinManager;

/**
 * Applies restored skins and capes directly through Minecraft's native {@link SkinManager},
 * which seamlessly triggers GTNH 2.9.0's SimpleSkinBackport (64x64 dual-layer + slim/Alex arms)
 * without requiring SkinPort or any Mixins/Coremods.
 */
@SideOnly(Side.CLIENT)
public class NativeSkinApplier {

    private static final Map<AbstractClientPlayer, String> APPLIED_SIGNATURES = new WeakHashMap<>();
    private static int tickCounter = 0;

    public static void reset() {
        APPLIED_SIGNATURES.clear();
        tickCounter = 0;
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        // If SkinPort is installed, SkinPortCompat handles rendering.
        if (Loader.isModLoaded("skinport")) {
            return;
        }

        boolean dirty = ClientSkinManager.getInstance().consumeDirty();
        tickCounter++;
        if (!dirty && (tickCounter % 10 != 0)) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.theWorld == null) {
            return;
        }

        SkinManager skinManager = mc.func_152342_ad();
        if (skinManager == null) {
            return;
        }

        @SuppressWarnings("unchecked")
        List<Object> players = mc.theWorld.playerEntities;
        if (players != null) {
            for (int i = 0; i < players.size(); i++) {
                Object obj = players.get(i);
                if (obj instanceof AbstractClientPlayer) {
                    applyIfNeeded(skinManager, (AbstractClientPlayer) obj);
                }
            }
        }

        if (mc.thePlayer != null) {
            applyIfNeeded(skinManager, mc.thePlayer);
        }
    }

    private static void applyIfNeeded(SkinManager skinManager, AbstractClientPlayer player) {
        if (player == null) {
            return;
        }

        ClientSkinEntry entry = ClientSkinManager.getInstance()
            .getSkin(player.getUniqueID(), player.getCommandSenderName());
        if (entry == null) {
            return;
        }

        if (entry.isCleared()) {
            String clearSig = "CLEAR|r" + entry.getRevision();
            if (!clearSig.equals(APPLIED_SIGNATURES.get(player))) {
                player.func_152121_a(MinecraftProfileTexture.Type.SKIN, null);
                player.func_152121_a(MinecraftProfileTexture.Type.CAPE, null);
                APPLIED_SIGNATURES.put(player, clearSig);
            }
            return;
        }

        if (!entry.hasSkinUrl()) {
            return;
        }

        String skinUrl = entry.getSkinUrl().trim();
        String capeUrl = entry.hasCapeUrl() ? entry.getCapeUrl().trim() : "";
        String model = entry.getModel();
        int revision = entry.getRevision();
        String signature = skinUrl + "|" + capeUrl + "|" + model + "|r" + revision;

        if (signature.equals(APPLIED_SIGNATURES.get(player))) {
            return;
        }

        try {
            Map<String, String> metadata = "slim".equalsIgnoreCase(model)
                ? Collections.singletonMap("model", "slim")
                : null;
            String skinHash = sha256Hex("skin|" + skinUrl + "|" + model + "|r" + revision);
            MinecraftProfileTexture skinTexture = new HashedProfileTexture(skinUrl, metadata, skinHash);
            skinManager.func_152789_a(skinTexture, MinecraftProfileTexture.Type.SKIN, player);

            if (!capeUrl.isEmpty()) {
                String capeHash = sha256Hex("cape|" + capeUrl + "|r" + revision);
                MinecraftProfileTexture capeTexture = new HashedProfileTexture(capeUrl, null, capeHash);
                skinManager.func_152789_a(capeTexture, MinecraftProfileTexture.Type.CAPE, player);
            } else {
                player.func_152121_a(MinecraftProfileTexture.Type.CAPE, null);
            }

            APPLIED_SIGNATURES.put(player, signature);
        } catch (Throwable t) {
            System.err.println(
                "[SkinRestorer] Failed to apply native skin for " + player.getCommandSenderName()
                    + ": "
                    + t.getMessage());
        }
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            String fallback = Integer.toHexString(input.hashCode());
            return fallback.length() >= 4 ? fallback : ("sr" + fallback + "00");
        }
    }

    /**
     * Subclass of {@link MinecraftProfileTexture} that guarantees a collision-free,
     * >= 2-char hex hash for {@link SkinManager}'s 2-char subdirectory cache even when
     * custom URLs have short or identical filenames.
     */
    private static final class HashedProfileTexture extends MinecraftProfileTexture {

        private final String customHash;

        HashedProfileTexture(String url, Map<String, String> metadata, String customHash) {
            super(url, metadata != null ? new HashMap<>(metadata) : null);
            this.customHash = customHash;
        }

        @Override
        public String getHash() {
            return customHash;
        }
    }
}
