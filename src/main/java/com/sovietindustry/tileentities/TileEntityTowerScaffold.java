package com.sovietindustry.tileentities;

import com.sovietindustry.crane.TowerCraneGeo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;

/**
 * Лише для рендера: стоїть у нижньому блоці скафолда й малює всю триблокову конструкцію.
 * Стану й тіків немає.
 */
public class TileEntityTowerScaffold extends TileEntity {

    /** Базовий колір скафолда: оранжевий. */
    public static final int DEFAULT_COLOR = 0xE8761A;

    private static final int[] DYE_COLORS = {
        0x2B2B2B, 0xB3312C, 0x3B7A1A, 0x6B4226, 0x2C3FB5, 0x7B2FBE, 0x2E8FA8, 0xABABAB,
        0x5A5A5A, 0xD88198, 0x41CD34, 0xFAC814, 0x6689D3, 0xC354CD, 0xEB8844, 0xF0F0F0 };

    public int color = DEFAULT_COLOR;

    public void paint(int dyeDamage) {
        color = DYE_COLORS[dyeDamage & 15];
        markDirty();
        if (worldObj != null) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("color", color);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        color = tag.hasKey("color") ? tag.getInteger("color") : DEFAULT_COLOR;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readFromNBT(pkt.func_148857_g());
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        double r = TowerCraneGeo.SCAF_HW + 0.2D;
        return AxisAlignedBB.getBoundingBox(xCoord + 0.5D - r, yCoord, zCoord + 0.5D - r,
            xCoord + 0.5D + r, yCoord + TowerCraneGeo.SCAF_BLOCKS, zCoord + 0.5D + r);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 128.0D * 128.0D;
    }
}
