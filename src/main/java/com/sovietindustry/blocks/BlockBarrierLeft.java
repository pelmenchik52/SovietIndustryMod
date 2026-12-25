package com.sovietindustry.blocks;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.sovietindustry.tileentities.TileEntityBarrier;
import com.sovietindustry.tileentities.TileEntityBarrierLeft;

/** Left half of the level crossing: mirrored boom, no lamp mast, same redstone behaviour. */
public class BlockBarrierLeft extends BlockBarrier {
    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityBarrierLeft();
    }

    /** The boom goes to the right, or to the left when sneaking. */
    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, x, y, z, placer, stack);
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityBarrier) {
            TileEntityBarrier barrier = (TileEntityBarrier) te;
            barrier.side = -barrier.side;
            barrier.markDirty();
            world.markBlockForUpdate(x, y, z);
        }
    }
}
