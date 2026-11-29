package com.sovietindustry.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;

/**
 * Команда з кабіни портового крана на сервер: контролер і напрями по осях.
 * slew: поворот (+1 за годинниковою), luff: виліт стріли (+1 більше), travel: кран уздовж колії
 * (+1 від контролера), hoist: гак (+1 вгору), action: 1 = захопити/відпустити вантаж. Нуль це «стоп».
 */
public class PacketPortCraneControl implements IMessage {

    public int x, y, z;
    public int slew, luff, travel, hoist, action;

    public PacketPortCraneControl() {
    }

    public PacketPortCraneControl(int x, int y, int z, int slew, int luff, int travel, int hoist, int action) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.slew = slew;
        this.luff = luff;
        this.travel = travel;
        this.hoist = hoist;
        this.action = action;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
        slew = dir(buf.readByte());
        luff = dir(buf.readByte());
        travel = dir(buf.readByte());
        hoist = dir(buf.readByte());
        action = buf.readByte() == 1 ? 1 : 0;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        buf.writeByte(slew);
        buf.writeByte(luff);
        buf.writeByte(travel);
        buf.writeByte(hoist);
        buf.writeByte(action);
    }

    private static int dir(int v) {
        return v > 0 ? 1 : (v < 0 ? -1 : 0);
    }

    public static class Handler implements IMessageHandler<PacketPortCraneControl, IMessage> {
        @Override
        public IMessage onMessage(PacketPortCraneControl message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player != null) PortCraneCommandQueue.enqueueControl(player, message);
            return null;
        }
    }
}
