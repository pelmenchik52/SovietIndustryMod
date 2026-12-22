package com.sovietindustry;

import com.sovietindustry.blocks.ModBlocks;
import com.sovietindustry.crane.TowerCraneSetup;
import com.sovietindustry.items.ModItems;
import com.sovietindustry.network.CraneCommandQueue;
import com.sovietindustry.network.PacketCraneControl;
import com.sovietindustry.network.PacketRequestPylonSync;
import com.sovietindustry.network.PacketPortCraneControl;
import com.sovietindustry.network.PacketPortCraneInteract;
import com.sovietindustry.network.PortCraneCommandQueue;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.creativetab.CreativeTabs;

/** Main mod class: network channel, blocks, items, entities and GUI registration. */
@Mod(modid = SovietIndustryMod.MODID, name = "Soviet Industry", version = "1.0.1", dependencies = "required-after:hbm;after:immersiverailroading")
public class SovietIndustryMod {
    public static final String MODID = "sovietindustry";

    @Mod.Instance(MODID)
    public static SovietIndustryMod instance;

    public static CreativeTabs tabSoviet = new SovietIndustryTab("tabSovietIndustry");
    public static SimpleNetworkWrapper network;

    @SidedProxy(clientSide = "com.sovietindustry.ClientProxy", serverSide = "com.sovietindustry.CommonProxy")
    public static CommonProxy proxy;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        network = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        network.registerMessage(PacketRequestPylonSync.Handler.class, PacketRequestPylonSync.class, 0, Side.SERVER);
        network.registerMessage(PacketCraneControl.Handler.class, PacketCraneControl.class, 1, Side.SERVER);
        FMLCommonHandler.instance().bus().register(new CraneCommandQueue());
        network.registerMessage(PacketPortCraneControl.Handler.class, PacketPortCraneControl.class, 2, Side.SERVER);
        network.registerMessage(PacketPortCraneInteract.Handler.class, PacketPortCraneInteract.class, 3, Side.SERVER);
        FMLCommonHandler.instance().bus().register(new PortCraneCommandQueue());
        FMLCommonHandler.instance().bus().register(new com.sovietindustry.network.ServerTaskQueue());
        EntityRegistry.registerModEntity(com.sovietindustry.entity.EntityPortCraneSeat.class, "PortCraneSeat", 0, this, 160, 20, false);
        // entity id 1 belongs to the tower crane seat
        EntityRegistry.registerModEntity(com.sovietindustry.entity.EntityGantryCabSeat.class, "GantryCabSeat", 2, this, 160, 20, false);

        CatenaryConfig.load(event.getSuggestedConfigurationFile());

        ModBlocks.init();
        ModItems.init();
        TowerCraneSetup.preInit(this, 4, 1);
        proxy.registerTileEntities();
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new com.sovietindustry.gui.GuiHandler());
        com.sovietindustry.cargo.CargoIntegrations.init();
        proxy.registerRenderers();
        ModRecipes.init();
    }
}
