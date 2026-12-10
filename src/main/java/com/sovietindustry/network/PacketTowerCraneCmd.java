package com.sovietindustry.network;

import com.sovietindustry.entity.EntityTowerCraneSeat;
import com.sovietindustry.tileentities.TileEntityTowerCrane;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;

/** Client to server: tower crane cab controls. */
public class PacketTowerCraneCmd implements IMessage {
    public byte slew, trol, rope, action;

    public PacketTowerCraneCmd() {}

    public PacketTowerCraneCmd(int slew, int trol, int rope) {
        this(slew, trol, rope, 0);
    }

    public PacketTowerCraneCmd(int slew, int trol, int rope, int action) {
        this.slew = (byte) slew;
        this.trol = (byte) trol;
        this.rope = (byte) rope;
        this.action = (byte) (action == 1 ? 1 : 0);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        slew = buf.readByte();
        trol = buf.readByte();
        rope = buf.readByte();
        action = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(slew);
        buf.writeByte(trol);
        buf.writeByte(rope);
        buf.writeByte(action);
    }

    public static class Handler implements IMessageHandler<PacketTowerCraneCmd, IMessage> {
        @Override
        public IMessage onMessage(final PacketTowerCraneCmd m, MessageContext ctx) {
            final EntityPlayerMP p = ctx.getServerHandler().playerEntity;
            if (p == null) return null;
            ServerTaskQueue.add(new Runnable() {
                @Override
                public void run() {
                    if (p.isDead || !(p.ridingEntity instanceof EntityTowerCraneSeat)) return;
                    TileEntityTowerCrane te = ((EntityTowerCraneSeat) p.ridingEntity).getCrane();
                    if (te != null) te.cabCommand(p, m.slew, m.trol, m.rope, m.action);
                }
            });
            return null;
        }
    }
}
