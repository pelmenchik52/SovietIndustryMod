package com.sovietindustry.tileentities;

import com.sovietindustry.crane.TowerCraneGeo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;

/**
 * Лише для рендера: стоїть у нижньому блоці скафолда й малює всю триблокову конструкцію.
 * Стану й тіків немає.
 */
public class TileEntityTowerScaffold extends TileEntity {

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
