package com.sovietindustry.blocks;

import com.sovietindustry.tileentities.TractionLayout;
import java.util.ArrayList;
import java.util.List;

import com.sovietindustry.tileentities.Portal750;
import com.sovietindustry.tileentities.Substation330;
import com.sovietindustry.tileentities.Substation500;
import com.sovietindustry.tileentities.Substation750;

import net.minecraft.block.Block;
import net.minecraft.world.World;

/** Footprint of a multiblock before it is placed and whether it fits there. Never changes the world. */
public final class PlacementPreview {
    public final boolean valid;
    public final List<int[]> cells;

    private PlacementPreview(boolean valid, List<int[]> cells) {
        this.valid = valid;
        this.cells = cells;
    }

    private static PlacementPreview plan(boolean valid, int x, int y, int z, Runnable build) {
        List<int[]> cells = LepMultiblock.record(build);
        cells.add(new int[] { x, y, z });
        return new PlacementPreview(valid, cells);
    }

    public static PlacementPreview of(Block block, final World w, final int x, final int y, final int z, float yaw) {
        final float snapped = LepMultiblock.snapAngle(yaw);
        boolean valid = y > 0 && y < 255 && w.getBlock(x, y, z).isReplaceable(w, x, y, z)
            && block.canPlaceBlockAt(w, x, y, z);

        if (block instanceof BlockLep110v1) {
            return plan(valid, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildV1(w, x, y, z); }
            });
        }
        if (block instanceof BlockLep110Angle) {
            return plan(valid, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildAngle(w, x, y, z); }
            });
        }
        if (block instanceof BlockLep110x2) {
            return plan(valid, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildX2(w, x, y, z); }
            });
        }
        if (block instanceof BlockLep110x2Angle) {
            return plan(valid, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildX2Angle(w, x, y, z); }
            });
        }
        if (block instanceof BlockLep330Angle) {
            return plan(valid, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildA330(w, x, y, z); }
            });
        }
        if (block instanceof BlockLep330Tall) {
            return plan(valid, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildT330(w, x, y, z); }
            });
        }
        if (block instanceof BlockLep330) {
            float picked = LepMultiblock.pickP330Angle(w, x, y, z, snapped);
            final float angle = picked < 0.0F ? snapped : picked;
            return plan(valid && picked >= 0.0F, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildP330(w, x, y, z, angle); }
            });
        }
        if (block instanceof BlockLep500) {
            float picked = LepMultiblock.pickP500Angle(w, x, y, z, snapped);
            final float angle = picked < 0.0F ? snapped : picked;
            return plan(valid && picked >= 0.0F, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildP500(w, x, y, z, angle); }
            });
        }
        if (block instanceof BlockLep500Angle) {
            float picked = LepMultiblock.pickA500Angle(w, x, y, z, snapped);
            final float angle = picked < 0.0F ? snapped : picked;
            return plan(valid && picked >= 0.0F, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildA500(w, x, y, z, angle); }
            });
        }
        if (block instanceof BlockLep750) {
            float picked = LepMultiblock.pickP750Angle(w, x, y, z, snapped);
            final float angle = picked < 0.0F ? snapped : picked;
            return plan(valid && picked >= 0.0F, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildP750(w, x, y, z, angle); }
            });
        }
        if (block instanceof BlockLep750Angle) {
            float picked = LepMultiblock.pickA750Angle(w, x, y, z, snapped);
            final float angle = picked < 0.0F ? snapped : picked;
            return plan(valid && picked >= 0.0F, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildA750(w, x, y, z, angle); }
            });
        }
        if (block instanceof BlockLep500Single) {
            final int tower = ((BlockLep500Single) block).towerIdx();
            return plan(valid, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildS500(w, x, y, z, snapped, tower); }
            });
        }
        if (block instanceof BlockLep750Single) {
            final int tower = ((BlockLep750Single) block).towerIdx();
            return plan(valid, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildS750(w, x, y, z, snapped, tower); }
            });
        }
        if (block instanceof BlockLepExtension) {
            final int type = ((BlockLepExtension) block).type;
            return plan(valid, x, y, z, new Runnable() {
                public void run() { LepMultiblock.buildExtension(w, x, y, z, type); }
            });
        }
        if (block instanceof BlockSubstation330kV) {
            int dir = Math.round(yaw / 90.0F) & 3;
            int k = Substation330.quarter(dir * 90.0F);
            List<int[]> cells = new ArrayList<int[]>();
            for (int lx = Substation330.LX_MIN; lx <= Substation330.LX_MAX; lx++) {
                for (int lz = Substation330.LZ_MIN; lz <= Substation330.LZ_MAX; lz++) {
                    int[] o = Substation330.toWorld(k, lx, lz);
                    for (int dy = 0; dy < Substation330.HEIGHT; dy++) {
                        if (Substation330.hasBlock(lx, dy, lz)) cells.add(new int[] { x + o[0], y + dy, z + o[1] });
                    }
                }
            }
            cells.add(new int[] { x, y, z });
            return new PlacementPreview(valid && BlockSubstation330kV.canBuild(w, x, y, z, k), cells);
        }
        if (block instanceof BlockSubstation500kV) {
            int dir = Math.round(yaw / 90.0F) & 3;
            int k = Substation500.quarter((dir * 90.0F + 180.0F) % 360.0F);
            List<int[]> cells = new ArrayList<int[]>();
            for (int lx = Substation500.LX_MIN; lx <= Substation500.LX_MAX; lx++) {
                for (int lz = Substation500.LZ_MIN; lz <= Substation500.LZ_MAX; lz++) {
                    int[] o = Substation500.toWorld(k, lx, lz);
                    for (int dy = 0; dy < Substation500.HEIGHT; dy++) {
                        if (Substation500.hasBlock(lx, dy, lz)) cells.add(new int[] { x + o[0], y + dy, z + o[1] });
                    }
                }
            }
            cells.add(new int[] { x, y, z });
            return new PlacementPreview(valid && BlockSubstation500kV.canBuild(w, x, y, z, k), cells);
        }
        if (block instanceof BlockSubstation750kV) {
            int dir = Math.round(yaw / 90.0F) & 3;
            int k = Substation750.quarter((dir * 90.0F + 180.0F) % 360.0F);
            List<int[]> cells = new ArrayList<int[]>();
            for (int lx = Substation750.LX_MIN; lx <= Substation750.LX_MAX; lx++) {
                for (int lz = Substation750.LZ_MIN; lz <= Substation750.LZ_MAX; lz++) {
                    int[] o = Substation750.toWorld(k, lx, lz);
                    for (int dy = 0; dy < Substation750.HEIGHT; dy++) {
                        if (Substation750.hasBlock(lx, dy, lz)) cells.add(new int[] { x + o[0], y + dy, z + o[1] });
                    }
                }
            }
            cells.add(new int[] { x, y, z });
            return new PlacementPreview(valid && BlockSubstation750kV.canBuild(w, x, y, z, k), cells);
        }
        if (block instanceof BlockPortal750) {
            int dir = Math.round(yaw / 90.0F) & 3;
            int k = Portal750.quarter(dir * 90.0F);
            List<int[]> cells = new ArrayList<int[]>();
            for (int lx = Portal750.LX_MIN; lx <= Portal750.LX_MAX; lx++) {
                for (int lz = Portal750.LZ_MIN; lz <= Portal750.LZ_MAX; lz++) {
                    int[] o = Portal750.toWorld(k, lx, lz);
                    for (int dy = 0; dy < Portal750.HEIGHT; dy++) {
                        if (Portal750.hasBlock(lx, dy, lz)) cells.add(new int[] { x + o[0], y + dy, z + o[1] });
                    }
                }
            }
            cells.add(new int[] { x, y, z });
            return new PlacementPreview(valid && BlockPortal750.canBuild(w, x, y, z, k), cells);
        }
        if (block instanceof BlockTractionSubstation) {
            float angle = BlockTractionSubstation.angleFor(yaw);
            List<int[]> cells = new ArrayList<int[]>();
            for (int lx = TractionLayout.LX_MIN; lx <= TractionLayout.LX_MAX; lx++) {
                for (int lz = TractionLayout.LZ_MIN; lz <= TractionLayout.LZ_MAX; lz++) {
                    int[] o = TractionLayout.toWorld(angle, lx, lz);
                    for (int dy = 0; dy < TractionLayout.HEIGHT; dy++) {
                        if (TractionLayout.hasBlock(lx, dy, lz)) cells.add(new int[] { x + o[0], y + dy, z + o[1] });
                    }
                }
            }
            return new PlacementPreview(valid && BlockTractionSubstation.canBuild(w, x, y, z, angle), cells);
        }
        if (block instanceof BlockSubstation110kV) {
            List<int[]> cells = new ArrayList<int[]>();
            int half = BlockSubstation110kV.HALF_SIZE;
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    for (int dy = 0; dy < BlockSubstation110kV.HEIGHT; dy++) {
                        cells.add(new int[] { x + dx, y + dy, z + dz });
                    }
                }
            }
            return new PlacementPreview(valid, cells);
        }
        return null;
    }
}
