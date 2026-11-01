package com.suiranoil.skinrestorer.network;

import java.util.UUID;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import com.suiranoil.skinrestorer.client.ClientSkinManager;
import com.suiranoil.skinrestorer.model.SkinData;

public class PacketSyncSkin implements IMessage {

    private UUID uuid;
    private String name = "";
    private String skinUrl = "";
    private String capeUrl = "";
    private String model = "classic";
    private boolean clear = false;

    public PacketSyncSkin() {}

    public PacketSyncSkin(SkinData data) {
        if (data != null) {
            this.uuid = data.getUuid();
            this.name = data.getName() != null ? data.getName() : "";
            this.skinUrl = data.getSkinUrl() != null ? data.getSkinUrl() : "";
            this.capeUrl = data.getCapeUrl() != null ? data.getCapeUrl() : "";
            this.model = data.getModel() != null ? data.getModel() : "classic";
            this.clear = !data.hasCustomSkin();
        }
    }

    public PacketSyncSkin(UUID uuid, String name, String skinUrl, String capeUrl, String model, boolean clear) {
        this.uuid = uuid;
        this.name = name != null ? name : "";
        this.skinUrl = skinUrl != null ? skinUrl : "";
        this.capeUrl = capeUrl != null ? capeUrl : "";
        this.model = model != null ? model : "classic";
        this.clear = clear;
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

    public String getCapeUrl() {
        return capeUrl;
    }

    public String getModel() {
        return model;
    }

    public boolean isClear() {
        return clear;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        boolean hasUuid = buf.readBoolean();
        if (hasUuid) {
            long most = buf.readLong();
            long least = buf.readLong();
            this.uuid = new UUID(most, least);
        }
        this.name = ByteBufUtils.readUTF8String(buf);
        this.skinUrl = ByteBufUtils.readUTF8String(buf);
        this.capeUrl = ByteBufUtils.readUTF8String(buf);
        this.model = ByteBufUtils.readUTF8String(buf);
        this.clear = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(this.uuid != null);
        if (this.uuid != null) {
            buf.writeLong(this.uuid.getMostSignificantBits());
            buf.writeLong(this.uuid.getLeastSignificantBits());
        }
        ByteBufUtils.writeUTF8String(buf, this.name != null ? this.name : "");
        ByteBufUtils.writeUTF8String(buf, this.skinUrl != null ? this.skinUrl : "");
        ByteBufUtils.writeUTF8String(buf, this.capeUrl != null ? this.capeUrl : "");
        ByteBufUtils.writeUTF8String(buf, this.model != null ? this.model : "classic");
        buf.writeBoolean(this.clear);
    }

    public static class Handler implements IMessageHandler<PacketSyncSkin, IMessage> {
        @Override
        public IMessage onMessage(PacketSyncSkin message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                handleClient(message);
            }
            return null;
        }

        @SideOnly(Side.CLIENT)
        private void handleClient(PacketSyncSkin message) {
            ClientSkinManager.getInstance().onSyncReceived(message);
        }
    }
}
