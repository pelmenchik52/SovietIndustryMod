package com.sovietindustry.network;

import java.util.concurrent.ConcurrentLinkedQueue;

import com.sovietindustry.entity.EntityPortCraneSeat;
import com.sovietindustry.tileentities.TileEntityPortCrane;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Черга команд кабіни портового крана. Пакети приходять у мережевому потоці, тому тут їх лише збираємо,
 * а виконуємо на початку такту сервера, де безпечно чіпати світ. Підписку див. у SovietIndustryMod.
 */
public class PortCraneCommandQueue {

    /** Найбільша відстань від ока гравця до ноги чи платформи, з якої ще можна клацнути по крану, у блоках. */
    private static final double INTERACT_RANGE = 8.0D;

    private static final ConcurrentLinkedQueue<Runnable> QUEUE = new ConcurrentLinkedQueue<Runnable>();

    public static void enqueueControl(final EntityPlayerMP player, final PacketPortCraneControl m) {
        QUEUE.add(new Runnable() {
            @Override
            public void run() {
                control(player, m);
            }
        });
    }

    public static void enqueueInteract(final EntityPlayerMP player, final PacketPortCraneInteract m) {
        QUEUE.add(new Runnable() {
            @Override
            public void run() {
                interact(player, m);
            }
        });
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Runnable r;
        while ((r = QUEUE.poll()) != null) r.run();
    }

    private static TileEntityPortCrane crane(World world, int x, int y, int z) {
        if (world == null || !world.blockExists(x, y, z)) return null;
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof TileEntityPortCrane ? (TileEntityPortCrane) te : null;
    }

    private static void control(EntityPlayerMP player, PacketPortCraneControl m) {
        if (player.isDead || !(player.ridingEntity instanceof EntityPortCraneSeat)) return;
        EntityPortCraneSeat seat = (EntityPortCraneSeat) player.ridingEntity;
        if (seat.cx() != m.x || seat.cy() != m.y || seat.cz() != m.z) return; // керувати можна лише тим краном, у кабіні якого сидиш
        TileEntityPortCrane crane = crane(player.worldObj, m.x, m.y, m.z);
        if (crane == null) return;
        crane.cabCommand(player, m.slew, m.luff, m.travel, m.hoist, m.action);
    }

    private static void interact(EntityPlayerMP player, PacketPortCraneInteract m) {
        if (player.isDead) return;
        TileEntityPortCrane crane = crane(player.worldObj, m.x, m.y, m.z);
        if (crane == null) return;
        double ey = player.posY + player.getEyeHeight();
        if (crane.pickDistanceSq(player.posX, ey, player.posZ) > INTERACT_RANGE * INTERACT_RANGE) return;

        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() == Items.dye) {
            crane.paint(held.getItemDamage());
            if (!player.capabilities.isCreativeMode) {
                player.inventory.decrStackSize(player.inventory.currentItem, 1);
            }
        } else {
            crane.enter(player);
        }
    }
}
