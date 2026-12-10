package com.sovietindustry.cargo;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

/** Converts a block into carried cargo and back. */
public interface IBlockPacker {
    boolean canPack(Block block, TileEntity te);

    List<ItemStack> pack(Block block, int meta, TileEntity te);
}
