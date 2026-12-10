package com.sovietindustry.api;

import net.minecraft.util.Vec3;

/** Pylon with several ground wire attachment points. */
public interface IMultiGroundWired extends IGroundWired {
    Vec3[] getGroundMounts();
}
