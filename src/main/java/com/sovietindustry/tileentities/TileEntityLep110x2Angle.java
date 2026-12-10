package com.sovietindustry.tileentities;

/** Tile entity of the 110 kV double-circuit angle pylon. */
public class TileEntityLep110x2Angle extends TileEntityLep110x2Base {
    public TileEntityLep110x2Angle() {
    }

    @Override
    protected double mountDrop() {
        return Lep110x2.TENSION_DROP;
    }

    @Override
    public boolean hasAnchorStrings() {
        return true;
    }
}
