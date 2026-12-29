package com.sovietindustry.blocks;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.sovietindustry.tileentities.TileEntitySignalDwarf;

/** Small shunting signal: blue without redstone, lunar white with it. */
public class BlockSignalDwarf extends BlockSignalMast {
    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntitySignalDwarf();
    }
}
