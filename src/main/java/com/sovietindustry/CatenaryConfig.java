package com.sovietindustry;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

/** Sizes of the railway contact mast, read from config/sovietindustry.cfg. */
public final class CatenaryConfig {
    private static final String CAT = "catenary";

    public static int mastHeight = 9;
    public static int flexMastHeight = 13;
    public static double wireHeight = 6.5D;
    public static int trackWidth = 3;
    public static int trackGap = 1;
    public static int maxSpan = 40;
    public static double headspanWireHeight = 7.0D;
    public static double headspanUpperHeight = 10.0D;

    private CatenaryConfig() {
    }

    public static void load(File file) {
        Configuration cfg = new Configuration(file);
        cfg.load();
        // Back to the key "mastHeight" with default 9; a value the player changed is kept.
        int height = 9;
        if (cfg.hasKey(CAT, "contactMastHeight")) {
            int previous = cfg.getCategory(CAT).get("contactMastHeight").getInt(10);
            if (previous != 10) height = previous;
            cfg.getCategory(CAT).remove("contactMastHeight");
        }
        mastHeight = cfg.getInt("mastHeight", CAT, height, 5, 32, "Contact mast height in blocks");
        flexMastHeight = cfg.getInt("flexMastHeight", CAT, 13, 8, 32, "Flexible crossbeam tower height in blocks");
        wireHeight = cfg.getFloat("wireHeight", CAT, 6.5F, 3.0F, 31.0F,
            "Contact wire height above the mast base; at most mastHeight - 1.5");
        trackWidth = cfg.getInt("trackWidth", CAT, 3, 1, 9, "Track width in blocks");
        trackGap = cfg.getInt("trackGap", CAT, 1, 0, 6, "Free blocks between the mast and the track");
        maxSpan = cfg.getInt("maxSpan", CAT, 40, 8, 75, "Maximum distance between masts");
        wireHeight = Math.min(wireHeight, mastHeight - 1.5D);
        headspanWireHeight = cfg.getFloat("headspanWireHeight", CAT, 7.0F, 3.0F, 29.0F,
            "Height of the headspan contact wire above the ground under the towers; the lower cable is slightly higher");
        // the former default 8.5 is dropped, a value the player changed is kept
        float upper = 10.0F;
        if (cfg.hasKey(CAT, "headspanUpperHeight")) {
            double previous = cfg.getCategory(CAT).get("headspanUpperHeight").getDouble(8.5D);
            if (previous != 8.5D) upper = (float) previous;
            cfg.getCategory(CAT).remove("headspanUpperHeight");
        }
        headspanUpperHeight = cfg.getFloat("headspanUpperCableHeight", CAT, upper, 4.0F, 30.0F,
            "Height of the upper headspan fixing cable; at least headspanWireHeight + 1");
        headspanUpperHeight = Math.max(headspanUpperHeight, headspanWireHeight + 1.0D);
        if (cfg.hasChanged()) cfg.save();
    }

    /** Horizontal distance from the mast centre to the track centre. */
    public static double wireOffset() {
        return 0.5D + trackGap + trackWidth / 2.0D;
    }
}
