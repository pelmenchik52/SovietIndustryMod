package com.sovietindustry.tileentities;

/** Tile entity of the 330 kV tall crossing pylon. */
public class TileEntityLep330Tall extends TileEntityLep330Base {
    public TileEntityLep330Tall() {
    }

    @Override
    protected double[][] getLocalMounts() {
        return Lep330Tall.mounts();
    }

    @Override
    protected double[][] getLocalGround() {
        return Lep330Tall.ground();
    }

    @Override
    public double getWireSpacing() {
        return Lep330Tall.WIRE_SPACING;
    }

    @Override
    public int getWiresPerString() {
        return Lep330Tall.WIRES_PER_STRING;
    }

    @Override
    protected double renderHeight() {
        return Lep330Tall.TOP + 2.0D;
    }
}
