package com.sovietindustry.cargo;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import net.minecraftforge.common.MinecraftForge;

/** Optional integration with other mods for cargo handling. */
public final class CargoIntegrations {
    private CargoIntegrations() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new BreakCapture());
        BlockPackerRegistry.register(new BreakCapturePacker());
        if (Loader.isModLoaded("immersiverailroading")) {
            CargoRegistry.register(new ImmersiveRailroadingCargoTarget());
            FMLLog.info("[SovietIndustry] Immersive Railroading found: freight cars can be loaded by the crane");
        }
    }
}
