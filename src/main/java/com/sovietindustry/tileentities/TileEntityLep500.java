package com.sovietindustry.tileentities;

/** Tile entity of the 500 kV suspension pylon. */
public class TileEntityLep500 extends TileEntityLep500Base {
    private static final double[][] GROUND = {
        { -Lep500.GROUND_X, Lep500.GROUND_Y, 0.0D },
        {  Lep500.GROUND_X, Lep500.GROUND_Y, 0.0D }
    };

    public TileEntityLep500() {
    }

    @Override
    protected double[][] getLocalMounts() {
        return Lep500.pMounts();
    }

    @Override
    protected double[][] getLocalGround() {
        return GROUND;
    }
}
