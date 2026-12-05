package com.sovietindustry.tileentities;

import com.sovietindustry.crane.TowerCraneGeo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;

/**
 * Є в кожній клітинці мультиблока нижньої частини крана. Зберігає зсув клітинки від центральної (dx, dy, dz)
 * і напрямок входу. Лише центральна клітинка (0, 0, 0) малює модель. Колір і синхронізація успадковані
 * від скафолда (колір має сенс лише в центральній клітинці).
 */
public class TileEntityTowerBase extends TileEntityTowerScaffold {

    public int dx, dy, dz;
    /** 0 = вхід на +Z, 1 = -X, 2 = -Z, 3 = +X. */
    public int facing;

    public boolean isMaster() {
        return dx == 0 && dy == 0 && dz == 0;
    }

    public void setCell(int dx, int dy, int dz, int facing) {
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.facing = facing & 3;
        markDirty();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setByte("bdx", (byte) dx);
        tag.setByte("bdy", (byte) dy);
        tag.setByte("bdz", (byte) dz);
        tag.setByte("bfc", (byte) facing);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        dx = tag.getByte("bdx");
        dy = tag.getByte("bdy");
        dz = tag.getByte("bdz");
        facing = tag.getByte("bfc") & 3;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        double r = TowerCraneGeo.BASE_HW + 0.3D;
        return AxisAlignedBB.getBoundingBox(xCoord + 0.5D - r, yCoord, zCoord + 0.5D - r,
            xCoord + 0.5D + r, yCoord + TowerCraneGeo.BASE_BLOCKS, zCoord + 0.5D + r);
    }
}
