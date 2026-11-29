package com.sovietindustry.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;

/** Гравець клацнув ПКМ по крану (ногам, платформі): сісти в кабіну або, якщо в руці фарба, перефарбувати. */
public class PacketPortCraneInteract implements IMessage {

    public int x, y, z;

    public PacketPortCraneInteract() {
    }

    public PacketPortCraneInteract(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
    }

    public static class Handler implements IMessageHandler<PacketPortCraneInteract, IMessage> {
        @Override
        public IMessage onMessage(PacketPortCraneInteract message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player != null) PortCraneCommandQueue.enqueueInteract(player, message);
            return null;
        }
    }
}
