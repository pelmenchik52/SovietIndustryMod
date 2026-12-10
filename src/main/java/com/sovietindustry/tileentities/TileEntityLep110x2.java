package com.sovietindustry.tileentities;

/** Tile entity of the 110 kV double-circuit suspension pylon. */
public class TileEntityLep110x2 extends TileEntityLep110x2Base {
    public TileEntityLep110x2() {
    }

    @Override
    protected double mountDrop() {
        return Lep110x2.SUSPENSION_DROP;
    }
}
