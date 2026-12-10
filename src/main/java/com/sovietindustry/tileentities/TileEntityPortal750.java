package com.sovietindustry.tileentities;

import com.sovietindustry.api.IBundledPylon;

/** Tile entity of the 750 kV substation portal. */
public class TileEntityPortal750 extends TileEntityLepPylon implements IBundledPylon {
    public static final int MAX_LINKS = 12;

    public static final double MAX_SPAN_750 = Lep750.MAX_SPAN_750;

    public TileEntityPortal750() {
    }

    @Override
    protected double[][] getLocalMounts() {
        return Portal750.mounts();
    }

    @Override
    public boolean hasAnchorStrings() {
        return true;
    }

    @Override
    public double getStringLength() {
        return Portal750.STRING_LEN;
    }

    @Override
    public double getMaxWireLength() {
        return MAX_SPAN_750;
    }

    public boolean isFull() {
        return getLinks().size() >= MAX_LINKS;
    }

    @Override
    public int getStringsPerMount() {
        return Lep750.STRINGS;
    }

    @Override
    public double getStringSpacing() {
        return Lep750.STRING_SPACING;
    }

    @Override
    public int getWiresPerString() {
        return Lep750.WIRES_PER_STRING;
    }

    @Override
    public double getWireSpacing() {
        return Lep750.WIRE_SPACING;
    }

    @Override
    public double[] getBundleAxis(double spanX, double spanZ) {
        double l = Math.sqrt(spanX * spanX + spanZ * spanZ);
        if (l < 1.0E-6D) return new double[] { 1.0D, 0.0D, 0.0D };
        return new double[] { -spanZ / l, 0.0D, spanX / l };
    }

    @Override
    protected double renderHeight() {
        return 25.0D;
    }
}
