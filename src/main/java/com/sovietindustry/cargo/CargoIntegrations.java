package com.sovietindustry.cargo;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import net.minecraftforge.common.MinecraftForge;

/** Підключає приймачі вантажу для інших модів, лише якщо ці моди встановлені. Кран про них нічого не знає. */
public final class CargoIntegrations {

    private CargoIntegrations() {
    }

    public static void init() {
        // Загальний упакувальник ящиків: першим, щоб мати найнижчий пріоритет (пізніші його перекривають).
        MinecraftForge.EVENT_BUS.register(new BreakCapture());
        BlockPackerRegistry.register(new BreakCapturePacker());
        if (Loader.isModLoaded("immersiverailroading")) {
            CargoRegistry.register(new ImmersiveRailroadingCargoTarget());
            FMLLog.info("[SovietIndustry] Immersive Railroading found: freight cars can be loaded by the crane");
        }
    }
}
