package com.sovietindustry.tileentities;

/** Tile entity of the 500 kV side-phase mast. */
public class TileEntityLep500SingleSide extends TileEntityLep500Single {
    public TileEntityLep500SingleSide() {
    }

    @Override
    public int getVariant() {
        return SIDE;
    }
}
