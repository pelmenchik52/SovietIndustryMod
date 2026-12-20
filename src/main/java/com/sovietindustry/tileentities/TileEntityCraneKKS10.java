package com.sovietindustry.tileentities;

/**
 * Tile entity of the KKS-10 gantry crane (Soviet 10 t tube-leg gantry crane).
 * All logic (track scan, movement, load handling, energy, remote, GUI) is inherited from the gantry crane controller;
 * only the dimensions differ: the KKS-10 is taller in the legs, has a deeper bridge and longer cantilevers.
 */
public class TileEntityCraneKKS10 extends TileEntityCraneController {
    public static final int KKS_DEFAULT_HEIGHT = 24;
    public static final double KKS_BOGIE_REACH = 1.45D;

    public TileEntityCraneKKS10() {
        super();
        height = KKS_DEFAULT_HEIGHT;
    }

    /** Depth of the triangular lattice bridge (blocks). */
    public static double kksBridgeDepth(int span) {
        return Math.min(5.0D, Math.max(3.2D, 2.4D + span * 0.07D));
    }

    /** Bridge overhang beyond each leg (blocks). */
    public static int kksCantilever(int span) {
        return (int) Math.ceil(3.0D * kksBridgeDepth(span) - 0.6D);
    }

    /** Half of the leg foot length along the track (blocks). */
    public static double kksFootX(int height) {
        return Math.min(11.0D, Math.max(5.0D, 0.34D * height + 1.4D));
    }

    /** Half width of the leg head across the track (blocks). */
    public static double kksTopZ(int height) {
        return Math.min(3.2D, Math.max(1.6D, 0.12D * height));
    }

    public static double kksTrolleyRange(int span) {
        return span * 0.5D + 2.2D * kksBridgeDepth(span) - 0.8D;
    }

    @Override
    public double bridgeDepthOf(int span) {
        return kksBridgeDepth(span);
    }

    @Override
    public int cantileverOf(int span) {
        return kksCantilever(span);
    }

    @Override
    public double footXOf(int height) {
        return kksFootX(height);
    }

    @Override
    public double topZOf(int height) {
        return kksTopZ(height);
    }

    @Override
    public double trolleyRangeOf(int span) {
        return kksTrolleyRange(span);
    }

    /** The KKS-10 bogies are longer (2 axles + buffers), so the crane needs more room at the ends of the track. */
    @Override
    public double halfFoot() {
        return kksFootX(height) + KKS_BOGIE_REACH;
    }
}
