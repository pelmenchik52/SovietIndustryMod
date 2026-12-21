package com.sovietindustry.tileentities;

import java.util.ArrayList;
import java.util.List;

import com.sovietindustry.blocks.BlockCraneRail;
import com.sovietindustry.entity.EntityGantryCabSeat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;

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

    /** Cab position in model space (X along the track, Z along the bridge); shared with the model. */
    public static final double CAB_X = 1.92D;
    public static final double CAB_Z = 2.8D;          // cab centre, inboard from the +Z leg
    public static final double CAB_DROP = 1.10D;      // cab floor below the girders
    public static final double SEAT_BACK = 0.25D;     // seat behind the cab centre
    /** Leg shape, shared with the model so that clicks match what is drawn. */
    public static final double LEG_TOP_X = 1.36D;
    public static final double LEG_TOP_ABOVE = 2.85D; // leg top above the girder bottom

    private int seatEntityId = -1;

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

    /** Leg centre along the track at model height y. */
    public static double kksLegX(double y, int height, int span) {
        double base = BlockCraneRail.HEIGHT + 0.55D;
        double top = height - kksBridgeDepth(span) + LEG_TOP_ABOVE;
        return kksFootX(height) + (LEG_TOP_X - kksFootX(height)) * (y - base) / (top - base);
    }

    private double[] worldPos(double mx, double y, double mz) {
        int[] dx = { 1, 0, -1, 0 };
        int[] dz = { 0, 1, 0, -1 };
        int d = dir & 3;
        double across = centerOffset() + mz;
        return new double[] { xCoord + 0.5D + dx[d] * (s + mx) - dz[d] * across, yCoord + y,
            zCoord + 0.5D + dz[d] * (s + mx) + dx[d] * across };
    }

    public double[] seatFloorPos() {
        return worldPos(CAB_X, height - kksBridgeDepth(span()) - CAB_DROP, span() * 0.5D - CAB_Z + SEAT_BACK);
    }

    /** The operator faces along the bridge, away from the leg. */
    public float seatYaw() {
        int[] dx = { 1, 0, -1, 0 };
        int[] dz = { 0, 1, 0, -1 };
        return (float) Math.toDegrees(Math.atan2(-dz[dir & 3], -dx[dir & 3]));
    }

    private AxisAlignedBB worldBox(double x1, double y1, double z1, double x2, double y2, double z2) {
        double[] a = worldPos(x1, y1, z1);
        double[] b = worldPos(x2, y2, z2);
        return AxisAlignedBB.getBoundingBox(Math.min(a[0], b[0]), a[1], Math.min(a[2], b[2]),
            Math.max(a[0], b[0]), b[1], Math.max(a[2], b[2]));
    }

    /** Clickable volumes: the four legs, cut into short pieces to follow their slope. */
    public List<AxisAlignedBB> pickBoxes() {
        List<AxisAlignedBB> out = new ArrayList<AxisAlignedBB>();
        double gauge = span() * 0.5D;
        double top = height - kksBridgeDepth(span());
        int n = 8;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int k = 0; k < n; k++) {
                    double ya = top * k / n, yb = top * (k + 1) / n;
                    double xa = kksLegX(ya, height, span()), xb = kksLegX(yb, height, span());
                    out.add(worldBox(sx * (Math.min(xa, xb) - 0.4D), ya, sz * gauge - 0.45D,
                        sx * (Math.max(xa, xb) + 0.4D), yb, sz * gauge + 0.45D));
                }
            }
        }
        return out;
    }

    public double pickDistanceSq(double px, double py, double pz) {
        double best = Double.MAX_VALUE;
        for (AxisAlignedBB b : pickBoxes()) {
            double dx = px < b.minX ? b.minX - px : (px > b.maxX ? px - b.maxX : 0.0D);
            double dy = py < b.minY ? b.minY - py : (py > b.maxY ? py - b.maxY : 0.0D);
            double dz = pz < b.minZ ? b.minZ - pz : (pz > b.maxZ ? pz - b.maxZ : 0.0D);
            best = Math.min(best, dx * dx + dy * dy + dz * dz);
        }
        return best;
    }

    /** Puts the player on the operator seat. */
    public void enter(EntityPlayer player) {
        if (worldObj == null || worldObj.isRemote || player == null) return;
        if (!assembled) {
            player.addChatMessage(new ChatComponentTranslation("gui.crane.notAssembled"));
            return;
        }
        if (player.ridingEntity != null) return;
        Entity e = seatEntityId < 0 ? null : worldObj.getEntityByID(seatEntityId);
        EntityGantryCabSeat seat = e instanceof EntityGantryCabSeat && !e.isDead ? (EntityGantryCabSeat) e : null;
        if (seat != null && seat.riddenByEntity != null && seat.riddenByEntity != player) {
            player.addChatMessage(new ChatComponentTranslation("msg.portcrane.occupied"));
            return;
        }
        if (seat == null) {
            seat = new EntityGantryCabSeat(worldObj, xCoord, yCoord, zCoord);
            double[] p = seatFloorPos();
            seat.setPosition(p[0], p[1] + EntityGantryCabSeat.RIDE_OFFSET, p[2]);
            seat.rotationYaw = seatYaw();
            seat.prevRotationYaw = seat.rotationYaw;
            worldObj.spawnEntityInWorld(seat);
            seatEntityId = seat.getEntityId();
        }
        player.mountEntity(seat);
        player.addChatMessage(new ChatComponentTranslation("msg.gantrycab.hint"));
    }

    /** Halts whatever the operator was driving when he leaves the seat. */
    public void stopCab() {
        if (worldObj != null && !worldObj.isRemote) remoteCommand(null, 0, 0, 0, 0);
    }

    /** Ground spot next to the cab-side leg where the operator steps out. */
    public double[] exitPos() {
        double gauge = span() * 0.5D;
        double[][] cand = { { 0.0D, gauge - 1.8D }, { 0.0D, gauge + 2.0D }, { kksFootX(height) + 2.0D, gauge } };
        for (double[] c : cand) {
            double[] w = worldPos(c[0], 0.0D, c[1]);
            int bx = (int) Math.floor(w[0]);
            int bz = (int) Math.floor(w[2]);
            for (int y = yCoord + 3; y >= yCoord - 3; y--) {
                if (!worldObj.blockExists(bx, y, bz)) break;
                if (worldObj.getBlock(bx, y - 1, bz).getMaterial().blocksMovement()
                    && !worldObj.getBlock(bx, y, bz).getMaterial().blocksMovement()
                    && !worldObj.getBlock(bx, y + 1, bz).getMaterial().blocksMovement()) {
                    return new double[] { w[0], y + 0.05D, w[2] };
                }
            }
        }
        return new double[] { xCoord + 0.5D, yCoord + 1.05D, zCoord + 0.5D };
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
