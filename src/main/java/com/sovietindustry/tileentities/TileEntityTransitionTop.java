package com.sovietindustry.tileentities;

import java.util.ArrayList;
import java.util.List;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.api.ICatenary;
import com.sovietindustry.api.IPairFeeder;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Vec3;

/**
 * Feeder crossarm on top of a transition pole. The crossarm runs along the track,
 * so the wires leave across it: to the substation or over the track.
 */
public class TileEntityTransitionTop extends TileEntityLepPylon implements ICatenary, IPairFeeder {
    /** Local X of the ends of the horizontal insulator strings, where the pair is clamped. */
    public static final double STRING_X = 0.66D;
    public static final double PAIR_Z = 0.65D;
    public static final double PAIR_Y = 0.45D;
    /** The pair from the substation, plus the single feeder along the track in and out. */
    public static final int MAX_FEEDERS = 3;

    private static final double[][] MOUNTS = {
        { 0.0D, 0.45D, -0.65D }, { 0.0D, 0.45D, 0.65D },
        // side arm of the mast, below this block, for the feeder along the track
        { TileEntityContactMast.FEEDER_X, -4.95D, 0.0D }
    };

    private int[] base;

    public void setBase(int x, int y, int z) {
        base = new int[] { x, y, z };
        markDirty();
    }

    public int[] getBase() {
        return base;
    }

    /** Adds or removes the internal link to the pole. Returns true if something changed. */
    public boolean setSwitched(boolean closed) {
        if (base == null || isLinkedTo(base[0], base[1], base[2]) == closed) return false;
        if (closed) {
            connected.add(new int[] { base[0], base[1], base[2] });
        } else {
            for (int i = connected.size() - 1; i >= 0; i--) {
                int[] p = (int[]) connected.get(i);
                if (p[0] == base[0] && p[1] == base[1] && p[2] == base[2]) connected.remove(i);
            }
        }
        return true;
    }

    /** The link through the disconnector is not a wire. */
    @Override
    public List<int[]> getLinks() {
        List<int[]> out = new ArrayList<int[]>();
        for (Object o : connected) {
            int[] p = (int[]) o;
            if (base != null && p[0] == base[0] && p[1] == base[1] && p[2] == base[2]) continue;
            out.add(p);
        }
        return out;
    }

    @Override
    protected double[][] getLocalMounts() {
        return MOUNTS;
    }

    @Override
    public Vec3 getMessengerPos() {
        return null;
    }

    @Override
    public Vec3 getFeederPos() {
        Vec3[] m = getMountPos();
        return m[2];
    }

    @Override
    public Vec3[] getFeederPair() {
        Vec3[] m = getMountPos();
        return new Vec3[] { m[0], m[1] };
    }

    /**
     * Where the wires to the given support are clamped: the pair from the substation or a feeder
     * pole goes on the strings of the top crossarm, a single feeder along the track on the side arm.
     */
    public Vec3[] pointsFor(TileEntity other) {
        if (isAlong(other)) return new Vec3[] { getMountPos()[2] };
        double x = sideOf(other) * STRING_X;
        Vec3[] r = new Vec3[2];
        for (int i = 0; i < 2; i++) {
            double[] w = toWorldOffset(x, PAIR_Y, i == 0 ? -PAIR_Z : PAIR_Z);
            r[i] = Vec3.createVectorHelper(0.5D + w[0], w[1], 0.5D + w[2]);
        }
        return r;
    }

    private double[] localDirection(int x, int z) {
        double th = Math.toRadians(-angle);
        double dx = x - xCoord, dz = z - zCoord;
        return new double[] { dx * Math.cos(th) - dz * Math.sin(th), dx * Math.sin(th) + dz * Math.cos(th) };
    }

    private boolean isAlong(TileEntity other) {
        // between two transition poles the direction decides; local Z is the track
        if (!(other instanceof TileEntityTransitionTop)) return !(other instanceof IPairFeeder);
        double[] d = localDirection(other.xCoord, other.zCoord);
        return Math.abs(d[1]) > Math.abs(d[0]);
    }

    private int sideOf(TileEntity other) {
        return localDirection(other.xCoord, other.zCoord)[0] > 0.0D ? 1 : -1;
    }

    /** Which sides of the crossarm carry a pair: { -X, +X }. A free crossarm shows the -X strings. */
    public boolean[] usedSides() {
        boolean[] used = new boolean[2];
        for (int[] p : getLinks()) {
            TileEntity o = worldObj.getTileEntity(p[0], p[1], p[2]);
            if (o instanceof ICatenary && !isAlong(o)) used[sideOf(o) > 0 ? 1 : 0] = true;
        }
        if (!used[1]) used[0] = true;
        return used;
    }

    @Override
    public ConnectionType getConnectionType() {
        return ConnectionType.SINGLE;
    }

    @Override
    public double getMaxWireLength() {
        return CatenaryConfig.maxSpan;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        if (base != null) nbt.setIntArray("base", base);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        int[] b = nbt.getIntArray("base");
        base = b.length == 3 ? b : null;
    }
}
