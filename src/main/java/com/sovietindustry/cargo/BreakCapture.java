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

/** Captures a block and its drops when a crane lifts it. */
public final class BreakCapture {
    private static final double MARGIN = 0.1D;

    private static List<ItemStack> sink;
    private static World sinkWorld;
    private static int sinkX, sinkY, sinkZ;

    public static List<ItemStack> breakAndCapture(World world, int x, int y, int z) {
        List<ItemStack> result = new ArrayList<ItemStack>();
        if (!(world instanceof WorldServer) || sink != null) return result;
        Block block = world.getBlock(x, y, z);
        if (block.isAir(world, x, y, z)) return result;
        int meta = world.getBlockMetadata(x, y, z);

        FakePlayer player = FakePlayerFactory.getMinecraft((WorldServer) world);

        sink = result;
        sinkWorld = world;
        sinkX = x;
        sinkY = y;
        sinkZ = z;
        try {
            block.onBlockHarvested(world, x, y, z, meta, player);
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
