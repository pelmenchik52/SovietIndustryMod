package com.sovietindustry.network;

import com.sovietindustry.entity.EntityTowerCraneSeat;
import com.sovietindustry.tileentities.TileEntityTowerCrane;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;

/** Клієнт -> сервер: осі керування краном з кабіни (-1/0/+1). */
public class PacketTowerCraneCmd implements IMessage {

    public byte slew, trol, rope;

    public PacketTowerCraneCmd() {}

    public PacketTowerCraneCmd(int slew, int trol, int rope) {
        this.slew = (byte) slew;
        this.trol = (byte) trol;
        this.rope = (byte) rope;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        slew = buf.readByte();
        trol = buf.readByte();
        rope = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(slew);
        buf.writeByte(trol);
        buf.writeByte(rope);
    }

    public static class Handler implements IMessageHandler<PacketTowerCraneCmd, IMessage> {
        @Override
        public IMessage onMessage(PacketTowerCraneCmd m, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().playerEntity;
            if (p != null && p.ridingEntity instanceof EntityTowerCraneSeat) {
                TileEntityTowerCrane te = ((EntityTowerCraneSeat) p.ridingEntity).getCrane();
                if (te != null) te.cabCommand(p, m.slew, m.trol, m.rope);
            }
            return null;
        }
    }
}
