package com.sovietindustry.tileentities;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;

/** State of a crossing barrier. The server reads redstone, both sides run the same animation. */
public class TileEntityBarrier extends TileEntity {
    /** Ticks between the redstone signal and the boom starting to move (2 s). */
    private static final int LOWER_DELAY = 40;
    /** Ticks the boom needs to travel (3 s). */
    private static final float MOVE_TICKS = 60.0F;

    public float angle = 0.0F;
    /** -1: boom along local -X, 1: along local +X. */
    public int side = -1;
    private boolean powered = false;
    private int waited = 0;
    /** 0 = raised, 1 = lowered. */
    private float progress = 0.0F;
    private float prevProgress = 0.0F;

    @Override
    public void updateEntity() {
        if (!worldObj.isRemote) {
            boolean now = worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord);
            if (now != powered) {
                powered = now;
                markDirty();
                worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
            }
        }
        prevProgress = progress;
        if (powered) {
            if (waited < LOWER_DELAY) {
                waited++;
            } else {
                progress = Math.min(1.0F, progress + 1.0F / MOVE_TICKS);
            }
        } else {
            waited = 0;
            progress = Math.max(0.0F, progress - 1.0F / MOVE_TICKS);
        }
    }

    public float getProgress(float partialTicks) {
        return prevProgress + (progress - prevProgress) * partialTicks;
    }

    /** Lamps flash from the signal until the boom is fully raised again. */
    public boolean isWarning() {
        return powered || progress > 0.0F;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setFloat("angle", angle);
        nbt.setInteger("side", side);
        nbt.setBoolean("powered", powered);
        nbt.setInteger("waited", waited);
        nbt.setFloat("progress", progress);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        angle = nbt.getFloat("angle");
        side = nbt.getInteger("side") > 0 ? 1 : -1;
        powered = nbt.getBoolean("powered");
        waited = nbt.getInteger("waited");
        progress = prevProgress = nbt.getFloat("progress");
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound nbt = new NBTTagCompound();
        writeToNBT(nbt);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, nbt);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord - 6, yCoord, zCoord - 6, xCoord + 7, yCoord + 8, zCoord + 7);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 16384.0D;
    }
}
