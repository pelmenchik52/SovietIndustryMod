package com.sovietindustry.api;

import java.util.List;

import net.minecraft.util.Vec3;

/** Anything that wires can be attached to. */
public interface IWiredPylon {
    List<int[]> getLinks();

    Vec3[] getMountPos();

    boolean hasAnchorStrings();

    double getStringLength();

    int[] getLinkMounts(int x, int y, int z);
}
