package com.sovietindustry.tileentities;

import net.minecraft.nbt.NBTTagCompound;

/**
 * Tile entity of the KPB-10 track base crane (class name kept for save compatibility).
 * Logic is inherited from the gantry crane controller; only dimensions and default paint differ.
 */
public class TileEntityCraneKKS10 extends TileEntityCraneController {
    public static final int KKS_DEFAULT_HEIGHT = 12;
    public static final int KKS_MIN_HEIGHT = 11;
    public static final int KKS_MAX_HEIGHT = 19;
    public static final double KKS_BOGIE_REACH = 0.9D;
    /** Distance of each of the two hooks from the middle of the spreader, along the span. */
    public static final double HOOK_SPREAD = 0.5D;

    public TileEntityCraneKKS10() {
        super();
        height = KKS_DEFAULT_HEIGHT;
        color = 0xE8B81C;
    }

    @Override
    public double hookSpread() {
        return HOOK_SPREAD;
    }

    /** The two hooks sit on neighbouring blocks and take exactly those two. */
    @Override
    public int pairLimit() {
        return 2;
    }

    @Override
    public int minHeight() {
        return KKS_MIN_HEIGHT;
    }

    @Override
    public int maxHeight() {
        return KKS_MAX_HEIGHT;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("kksLow", true);
        tag.setBoolean("kksRaised", true);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        // cranes saved by earlier versions are moved to the current height once
        if (!tag.hasKey("kksRaised")) {
            int saved = tag.getInteger("height");
            int wanted = tag.hasKey("kksLow") ? saved + 3 : KKS_DEFAULT_HEIGHT;
            height = Math.max(KKS_MIN_HEIGHT, Math.min(KKS_MAX_HEIGHT, wanted));
            h = Math.min(h, maxH());
            targetH = Math.min(targetH, maxH());
            prevH = h;
        }
    }

    /** Depth of the box girder bridge (blocks). */
    public static double kksBridgeDepth(int span) {
        return 1.7D;
    }

    /** Bridge overhang beyond each leg (blocks). */
    public static int kksCantilever(int span) {
        return (int) Math.max(4, Math.min(8, Math.round(span * 0.344D)));
    }

    /** Half of the leg foot length along the track (blocks). */
    public static double kksFootX(int height) {
        return Math.min(7.0D, Math.max(3.5D, 0.28D * height));
    }

    /** Half width of a leg across the track (blocks). */
    public static double kksTopZ(int height) {
        return 1.0D;
    }

    public static double kksTrolleyRange(int span) {
        return span * 0.5D + kksCantilever(span) - 1.3D;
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

    /** Room for the bogies and the ladder at the ends of the track. */
    @Override
    public double halfFoot() {
        return kksFootX(height) + KKS_BOGIE_REACH;
    }
}
