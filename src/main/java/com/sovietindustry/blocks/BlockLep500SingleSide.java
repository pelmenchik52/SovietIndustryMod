package com.sovietindustry.blocks;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.sovietindustry.tileentities.TileEntityLep500SingleSide;

/** 500 kV single-phase angle mast (side phase). */
public class BlockLep500SingleSide extends BlockLep500Single {
    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityLep500SingleSide();
    }

    @Override
    protected int towerIdx() {
        return 1;
    }
}
