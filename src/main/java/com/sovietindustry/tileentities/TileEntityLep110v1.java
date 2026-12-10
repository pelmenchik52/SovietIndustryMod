package com.sovietindustry.tileentities;

/** Tile entity of the 110 kV single-circuit suspension pylon. */
public class TileEntityLep110v1 extends TileEntityLepPylon {
    private static final double[][] MOUNTS = {
        { 44.0D / 16.0D, 152.0D / 16.0D, 0.0D },
        { -75.0D / 16.0D, 152.0D / 16.0D, 0.0D },
        { -44.0D / 16.0D, 196.0D / 16.0D, 0.0D }
    };

    public TileEntityLep110v1() {
    }

    @Override
    protected double[][] getLocalMounts() {
        return MOUNTS;
    }
}
