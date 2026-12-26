package com.sovietindustry.api;

/** A wire connection point that belongs to a traction substation. */
public interface ITractionPort {
    void setMaster(int x, int y, int z);

    /** {x, y, z} of the substation block, or null. */
    int[] getMaster();

    /** Adds the substation to this port's links. Returns true if it was missing. */
    boolean linkToMaster();
}
