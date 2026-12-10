package com.sovietindustry.cargo;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import com.hbm.blocks.generic.BlockStorageCrate;

import net.minecraft.block.Block;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

/** Block packer based on break capture. */
public class BreakCapturePacker implements IBlockPacker {
    private static final List<Class<? extends Block>> CLASSES = new CopyOnWriteArrayList<Class<? extends Block>>();
    private static final Set<String> NAMES = new HashSet<String>();

    static {
        CLASSES.add(BlockStorageCrate.class);
    }

    public static void allowClass(Class<? extends Block> blockClass) {
        CLASSES.add(blockClass);
    }

    public static synchronized void allowBlock(String registryName) {
        NAMES.add(registryName);
    }

    private static synchronized boolean allowed(Block block) {
        for (Class<? extends Block> k : CLASSES) {
            if (k.isInstance(block)) return true;
        }
        Object name = Block.blockRegistry.getNameForObject(block);
        return name != null && NAMES.contains(name.toString());
    }

    @Override
    public boolean canPack(Block block, TileEntity te) {
        return te instanceof IInventory && te.getWorldObj() != null && !te.getWorldObj().isRemote && allowed(block);
    }

    @Override
    public List<ItemStack> pack(Block block, int meta, TileEntity te) {
        return BreakCapture.breakAndCapture(te.getWorldObj(), te.xCoord, te.yCoord, te.zCoord);
    }
}
