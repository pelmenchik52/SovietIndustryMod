package com.sovietindustry.tileentities;

import com.sovietindustry.crane.TowerCraneGeo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.util.AxisAlignedBB;

/** TileEntity нижньої частини крана (5x5): усе (зсув, напрямок, колір) успадковано, змінено лише ділянку рендера. */
public class TileEntityTowerBase extends TileEntityTowerScaffold {

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        double r = TowerCraneGeo.BASE_HW + 0.3D;
        return AxisAlignedBB.getBoundingBox(xCoord + 0.5D - r, yCoord, zCoord + 0.5D - r,
            xCoord + 0.5D + r, yCoord + TowerCraneGeo.BASE_BLOCKS, zCoord + 0.5D + r);
    }
}
