package com.sovietindustry.tileentities;

/** Tile entity of the 750 kV left-phase mast. */
public class TileEntityLep750SingleLeft extends TileEntityLep750Single {
    public TileEntityLep750SingleLeft() {
    }

    @Override
    public int getVariant() {
        return LEFT;
    }
}
