package com.suiranoil.skinrestorer.network;

import java.util.UUID;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import com.suiranoil.skinrestorer.model.SkinData;
import com.suiranoil.skinrestorer.service.SkinService;

public class PacketRequestSkin implements IMessage {

    private UUID uuid;
    private String name = "";

    public PacketRequestSkin() {}

    public PacketRequestSkin(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name != null ? name : "";
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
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
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(this.uuid != null);
        if (this.uuid != null) {
            buf.writeLong(this.uuid.getMostSignificantBits());
            buf.writeLong(this.uuid.getLeastSignificantBits());
        }
        ByteBufUtils.writeUTF8String(buf, this.name != null ? this.name : "");
    }

    public static class Handler implements IMessageHandler<PacketRequestSkin, IMessage> {
        @Override
        public IMessage onMessage(PacketRequestSkin message, MessageContext ctx) {
            if (ctx.side.isServer()) {
                SkinData data = null;
                if (message.getUuid() != null) {
                    data = SkinService.getInstance().getSkin(message.getUuid());
                }
                if (data == null && message.getName() != null && !message.getName().isEmpty()) {
                    data = SkinService.getInstance().getSkinByName(message.getName());
                }
                if (data != null) {
                    return new PacketSyncSkin(data);
                }
            }
            return null;
        }
    }
}
