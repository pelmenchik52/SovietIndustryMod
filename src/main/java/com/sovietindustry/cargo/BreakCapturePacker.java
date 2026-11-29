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

/**
 * Загальний упакувальник ящиків, що зберігають вміст у предметі при ламанні. Не знає формату жодного мода: ламає
 * блок так, як гравець, і забирає те, що випало (див. BreakCapture).
 *
 * Працює ЛИШЕ для блоків зі списку дозволених. Усі інші блоки з даними (печі, машини тощо) кран бере по-старому,
 * без ламання. За замовчуванням у списку NTM BlockStorageCrate (iron, steel, desh, tungsten, template crate, safe).
 * Ящик іншого мода додається одним рядком: BreakCapturePacker.allowClass(...) або allowBlock("modid:name").
 *
 * Реєструється першим, тож має найнижчий пріоритет: окремий упакувальник, зареєстрований пізніше, його перекриє.
 */
public class BreakCapturePacker implements IBlockPacker {

    private static final List<Class<? extends Block>> CLASSES = new CopyOnWriteArrayList<Class<? extends Block>>();
    private static final Set<String> NAMES = new HashSet<String>();

    static {
        CLASSES.add(BlockStorageCrate.class);
    }

    /** Дозволяє пакувати всі блоки цього класу (і підкласів). */
    public static void allowClass(Class<? extends Block> blockClass) {
        CLASSES.add(blockClass);
    }

    /** Дозволяє пакувати один блок за іменем із реєстру, наприклад "somemod:steel_chest". */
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
