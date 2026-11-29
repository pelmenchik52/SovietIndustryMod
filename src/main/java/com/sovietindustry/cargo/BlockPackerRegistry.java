package com.sovietindustry.cargo;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

/** Реєстр упакувальників блоків із даними. Без упакувальника такі блоки у вагони не завантажуються. */
public final class BlockPackerRegistry {

    private static final List<IBlockPacker> PACKERS = new CopyOnWriteArrayList<IBlockPacker>();

    private BlockPackerRegistry() {
    }

    public static void register(IBlockPacker packer) {
        PACKERS.add(0, packer);
    }

    /** Упаковані предмети або порожній список, якщо для цього блока упакувальника немає. */
    public static List<ItemStack> pack(Block block, int meta, TileEntity te) {
        for (IBlockPacker p : PACKERS) {
            if (p.canPack(block, te)) return p.pack(block, meta, te);
        }
        return new ArrayList<ItemStack>();
    }
}
