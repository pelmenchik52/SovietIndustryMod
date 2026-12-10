package com.sovietindustry.api;

import net.minecraft.util.Vec3;

/** Pylon with side jumper supports. */
public interface ISideSupportPylon {
    Vec3[] getSideSupport(int mount);
}
