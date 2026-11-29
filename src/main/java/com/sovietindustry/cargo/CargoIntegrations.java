package com.sovietindustry.cargo;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;

/** Підключає приймачі вантажу для інших модів, лише якщо ці моди встановлені. Кран про них нічого не знає. */
public final class CargoIntegrations {

    private CargoIntegrations() {
    }

    public static void init() {
        if (Loader.isModLoaded("immersiverailroading")) {
            CargoRegistry.register(new ImmersiveRailroadingCargoTarget());
            FMLLog.info("[SovietIndustry] Immersive Railroading found: freight cars can be loaded by the crane");
        }
    }
}
