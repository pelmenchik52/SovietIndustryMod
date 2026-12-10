package com.sovietindustry.tileentities;

/** Tile entity of the 750 kV suspension pylon. */
public class TileEntityLep750 extends TileEntityLep750Base {
    private static final double[][] GROUND = {
        { -Lep750.GROUND_X, Lep750.GROUND_Y, 0.0D },
        {  Lep750.GROUND_X, Lep750.GROUND_Y, 0.0D }
    };

    public TileEntityLep750() {
    }

    @Override
    protected double[][] getLocalMounts() {
        return Lep750.pMounts();
    }

    @Override
    protected double[][] getLocalGround() {
        return GROUND;
    }
}
