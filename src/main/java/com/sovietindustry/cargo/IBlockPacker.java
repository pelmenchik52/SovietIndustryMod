package com.sovietindustry.cargo;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

/**
 * Вміє упакувати блок із даними (ящик, що зберігає вміст у предметі) у готові предмети, які можна покласти у вагон.
 * Для кожного такого блока або мода пишеться окрема реалізація й реєструється в BlockPackerRegistry.
 */
public interface IBlockPacker {

    /** Чи вміє ця реалізація пакувати цей блок. */
    boolean canPack(Block block, TileEntity te);

    /**
     * Предмети, у які блок упаковується разом із вмістом. Викликається до того, як кран очистить блок, тож
     * TileEntity ще містить усі дані. Нічого не повинна змінювати у світі.
     */
    List<ItemStack> pack(Block block, int meta, TileEntity te);
}
