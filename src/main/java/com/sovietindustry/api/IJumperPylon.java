package com.sovietindustry.api;

import net.minecraft.util.Vec3;

/** Angle pylon that connects its two sides with jumpers. */
public interface IJumperPylon {
    int getJumperMount();

    Vec3[][] getJumperStrings();

    double[] getJumperAxis();
}
