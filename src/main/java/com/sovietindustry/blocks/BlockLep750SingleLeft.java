package com.sovietindustry.blocks;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.sovietindustry.tileentities.TileEntityLep750SingleLeft;

/** 750 kV single-phase angle mast (left phase). */
public class BlockLep750SingleLeft extends BlockLep750Single {
    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityLep750SingleLeft();
    }

    @Override
    protected int towerIdx() {
        return -1;
    }
}
