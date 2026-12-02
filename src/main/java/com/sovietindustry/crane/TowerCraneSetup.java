package com.sovietindustry.crane;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.blocks.BlockTowerCraneTop;
import com.sovietindustry.entity.EntityTowerCraneSeat;
import com.sovietindustry.network.PacketTowerCraneCmd;
import com.sovietindustry.render.TowerCraneClient;
import com.sovietindustry.tileentities.TileEntityTowerCrane;

import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;

/**
 * Реєстрація. Викликайте з preInit головного класу:
 *   TowerCraneSetup.preInit(this, ВІЛЬНИЙ_ID_ПАКЕТА, ВІЛЬНИЙ_ID_СУТНОСТІ);
 *   if (event.getSide().isClient()) TowerCraneSetup.clientInit();
 */
public final class TowerCraneSetup {

    public static Block towerCraneTop;

    private TowerCraneSetup() {}

    public static void preInit(Object mod, int packetId, int entityId) {
        towerCraneTop = new BlockTowerCraneTop();
        GameRegistry.registerBlock(towerCraneTop, "tower_crane_top");
        GameRegistry.registerTileEntity(TileEntityTowerCrane.class, "sovietTowerCrane");
        EntityRegistry.registerModEntity(EntityTowerCraneSeat.class, "towerCraneSeat", entityId, mod, 80, 1, false);
        SovietIndustryMod.network.registerMessage(
            PacketTowerCraneCmd.Handler.class, PacketTowerCraneCmd.class, packetId, Side.SERVER);
    }

    @SideOnly(Side.CLIENT)
    public static void clientInit() {
        TowerCraneClient.init();
    }
}
