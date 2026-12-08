package com.sovietindustry.render;

import org.lwjgl.input.Keyboard;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.entity.EntityTowerCraneSeat;
import com.sovietindustry.network.PacketTowerCraneCmd;
import com.sovietindustry.tileentities.TileEntityTowerCrane;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

/**
 * Керування баштовим краном з кабіни: A/D поворот, W/S візок, R/F гак, G захопити/відпустити вантаж.
 */
@SideOnly(Side.CLIENT)
public class TowerCraneClient {

    private int lastSlew, lastTrol, lastRope, keepAlive;
    private boolean lastG;

    public static void init() {
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityTowerCrane.class, new TileEntityTowerCraneRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityTowerScaffold.class,
            new TileEntityTowerScaffoldRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityTowerBase.class,
            new TileEntityTowerBaseRenderer());
        RenderingRegistry.registerEntityRenderingHandler(EntityTowerCraneSeat.class, new SeatRender());
        FMLCommonHandler.instance().bus().register(new TowerCraneClient());
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            net.minecraft.item.Item.getItemFromBlock(com.sovietindustry.crane.TowerCraneSetup.towerScaffold),
            new ItemRenderTowerCraneParts(ItemRenderTowerCraneParts.Part.SCAFFOLD));
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            net.minecraft.item.Item.getItemFromBlock(com.sovietindustry.crane.TowerCraneSetup.towerBase),
            new ItemRenderTowerCraneParts(ItemRenderTowerCraneParts.Part.BASE));
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            net.minecraft.item.Item.getItemFromBlock(com.sovietindustry.crane.TowerCraneSetup.towerCraneTop),
            new ItemRenderTowerCraneParts(ItemRenderTowerCraneParts.Part.CRANE_TOP));
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityClientPlayerMP p = mc.thePlayer;

        if (p == null || !(p.ridingEntity instanceof EntityTowerCraneSeat)) {
            if (lastSlew != 0 || lastTrol != 0 || lastRope != 0) {
                SovietIndustryMod.network.sendToServer(new PacketTowerCraneCmd(0, 0, 0, 0));
                lastSlew = lastTrol = lastRope = 0;
            }
            lastG = false;
            return;
        }

        EntityTowerCraneSeat seat = (EntityTowerCraneSeat) p.ridingEntity;
        TileEntityTowerCrane te = seat.getCrane();

        if (te != null) {
            float d = (float) (te.phi - te.prevPhi);
            if (Math.abs(d) < 5.0F) {
                p.rotationYaw += d;
                p.prevRotationYaw += d;
            }
        }

        int slew = 0, trol = 0, rope = 0;
        boolean g = false;
        if (mc.currentScreen == null) {
            slew = (mc.gameSettings.keyBindRight.getIsKeyPressed() ? 1 : 0)
                 - (mc.gameSettings.keyBindLeft.getIsKeyPressed() ? 1 : 0);
            trol = (mc.gameSettings.keyBindForward.getIsKeyPressed() ? 1 : 0)
                 - (mc.gameSettings.keyBindBack.getIsKeyPressed() ? 1 : 0);
            rope = (Keyboard.isKeyDown(Keyboard.KEY_R) ? 1 : 0)
                 - (Keyboard.isKeyDown(Keyboard.KEY_F) ? 1 : 0);
            g = Keyboard.isKeyDown(Keyboard.KEY_G);
        }

        int action = g && !lastG ? 1 : 0;
        lastG = g;

        boolean changed = slew != lastSlew || trol != lastTrol || rope != lastRope;
        boolean active = slew != 0 || trol != 0 || rope != 0;
        if (changed || action == 1 || (active && ++keepAlive >= 4)) {
            keepAlive = 0;
            SovietIndustryMod.network.sendToServer(new PacketTowerCraneCmd(slew, trol, rope, action));
            lastSlew = slew;
            lastTrol = trol;
            lastRope = rope;
        }
    }

    public static class SeatRender extends Render {
        @Override
        public void doRender(Entity entity, double x, double y, double z, float yaw, float pt) {}

        @Override
        protected ResourceLocation getEntityTexture(Entity entity) {
            return null;
        }
    }
}
