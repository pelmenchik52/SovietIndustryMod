package com.sovietindustry.blocks;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.sovietindustry.tileentities.TileEntityLep750SingleRight;

/** 750 kV single-phase angle mast (right phase). */
public class BlockLep750SingleRight extends BlockLep750Single {
    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityLep750SingleRight();
    }

    @Override
    protected int towerIdx() {
        return 1;
    }
}
