package com.sovietindustry.cargo;

import java.util.ArrayList;
import java.util.List;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

/**
 * Універсальний спосіб дізнатися, що дасть блок при ламанні: блок ламається так, як це робить гравець (той самий
 * порядок викликів, що й в ItemInWorldManager), а всі предмети, які він при цьому викинув у світ, перехоплюються
 * й не з'являються на землі.
 *
 * Чому так. Скрині, ящики й бочки різних модів кладуть вміст у предмет по-різному (NTM пише слоти в NBT предмета
 * прямо в removedByPlayer, інші моди роблять це інакше). Формат знає лише сам блок, тож замість окремого
 * упакувальника на кожен мод ми просимо сам блок видати свій дроп. Це працює з будь-яким ящиком, який віддає
 * вміст предметами, і з тими, що розсипають вміст по землі (тоді вміст теж потрапляє у список).
 *
 * Ламає блок по-справжньому: після виклику клітинка вже порожня.
 */
public final class BreakCapture {

    /** Запас навколо клітинки, у блоках: дроп самого блока з'являється всередині неї, а те, що осипалося сусідами, ні. */
    private static final double MARGIN = 0.1D;

    // Активне перехоплення. Усе відбувається синхронно в серверному потоці.
    private static List<ItemStack> sink;
    private static World sinkWorld;
    private static int sinkX, sinkY, sinkZ;

    /** Ламає блок як гравець і повертає предмети, що випали (порожній список, якщо нічого не випало). */
    public static List<ItemStack> breakAndCapture(World world, int x, int y, int z) {
        List<ItemStack> result = new ArrayList<ItemStack>();
        if (!(world instanceof WorldServer) || sink != null) return result;
        Block block = world.getBlock(x, y, z);
        if (block.isAir(world, x, y, z)) return result;
        int meta = world.getBlockMetadata(x, y, z);

        // Гравець у виживанні й без інструмента: у творчому режимі ящики нічого не викидають, а ми не залежимо від
        // режиму того, хто керує краном.
        FakePlayer player = FakePlayerFactory.getMinecraft((WorldServer) world);

        sink = result;
        sinkWorld = world;
        sinkX = x;
        sinkY = y;
        sinkZ = z;
        try {
            block.onBlockHarvested(world, x, y, z, meta, player);
            // willHarvest = true: кран «має правильний інструмент» для будь-якого блока
            if (block.removedByPlayer(world, player, x, y, z, true)) {
                block.onBlockDestroyedByPlayer(world, x, y, z, meta);
                block.harvestBlock(world, player, x, y, z, meta);
            }
        } finally {
            sink = null;
            sinkWorld = null;
        }
        return result;
    }

    @SubscribeEvent
    public void onEntityJoin(EntityJoinWorldEvent event) {
        if (sink == null || event.world != sinkWorld || !(event.entity instanceof EntityItem)) return;
        double px = event.entity.posX;
        double py = event.entity.posY;
        double pz = event.entity.posZ;
        if (px < sinkX - MARGIN || px > sinkX + 1 + MARGIN
            || py < sinkY - MARGIN || py > sinkY + 1 + MARGIN
            || pz < sinkZ - MARGIN || pz > sinkZ + 1 + MARGIN) {
            return;
        }
        ItemStack stack = ((EntityItem) event.entity).getEntityItem();
        if (stack != null && stack.stackSize > 0) sink.add(stack.copy());
        event.setCanceled(true);
    }
}
