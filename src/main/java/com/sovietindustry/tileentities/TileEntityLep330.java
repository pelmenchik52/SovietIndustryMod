package com.sovietindustry.tileentities;

/** Tile entity of the 330 kV suspension pylon. */
public class TileEntityLep330 extends TileEntityLep330Base {
    private static final double[][] GROUND = {
        { -Lep330.P_GROUND_X, Lep330.P_GROUND_Y, 0.0D },
        {  Lep330.P_GROUND_X, Lep330.P_GROUND_Y, 0.0D }
    };

    public TileEntityLep330() {
    }

    @Override
    protected double[][] getLocalMounts() {
        return Lep330.pMounts();
    }

    @Override
    protected double[][] getLocalGround() {
        return GROUND;
    }
}
