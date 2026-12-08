package com.sovietindustry.tileentities;

import java.util.ArrayList;
import java.util.List;

import com.hbm.tileentity.network.TileEntityPylonBase;
import com.sovietindustry.api.IGroundWired;
import com.sovietindustry.models.ModelLep110x2;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Vec3;

/**
 * База 6-контактних опор. Усі 6 дротів це два 3-фазні кола (група 0 і група 1).
 */
public abstract class TileEntityLep110x2Base extends TileEntityLepPylon implements IGroundWired {

    public static final int MAX_PER_MOUNT = 2;

    /** Максимальна довжина прольоту 6-контактних опор 110 кВ у блоках. */
    public static final double MAX_SPAN_110_X2 = 125.0D;

    @Override
    public double getMaxWireLength() {
        return MAX_SPAN_110_X2;
    }

    /** Зв'язки з 3-контактними сусідами: {x, y, z, група}. */
    private final List<int[]> groups = new ArrayList<int[]>();

    /** Глибина точки кріплення під траверсою. */
    protected abstract double mountDrop();

    @Override
    protected double[][] getLocalMounts() {
        double[][] r = new double[6][];
        boolean angle = hasAnchorStrings();
        for (int i = 0; i < 6; i++) {
            r[i] = Lep110x2.mount(i, mountDrop(), angle);
        }
        return r;
    }

    @Override
    public Vec3 getGroundMount() {
        double[] w = toWorldOffset(0.0D, Lep110x2.GROUND_Y + ModelLep110x2.H_SHIFT, 0.0D);
        return Vec3.createVectorHelper(0.5D + w[0], w[1], 0.5D + w[2]);
    }

    @Override
    protected double renderHeight() {
        return 20.0D;
    }

    // ------------------------------------------------------------ групи

    private int groupOf(int x, int y, int z) {
        for (int[] g : groups) {
            if (g[0] == x && g[1] == y && g[2] == z) return g[3];
        }
        return -1;
    }

    private void forgetGroup(int x, int y, int z) {
        for (int i = groups.size() - 1; i >= 0; i--) {
            int[] g = groups.get(i);
            if (g[0] == x && g[1] == y && g[2] == z) groups.remove(i);
        }
    }

    @Override
    public int[] getLinkMounts(int x, int y, int z) {
        int g = groupOf(x, y, z);
        if (g >= 0) return Lep110x2.GROUPS[g];
        if (worldObj != null && !(worldObj.getTileEntity(x, y, z) instanceof TileEntityLep110x2Base)) {
            return Lep110x2.GROUPS[0];
        }
        return null;
    }

    private int[] mountUsage(int skipX, int skipY, int skipZ, boolean skip) {
        int[] counts = new int[6];
        for (int[] p : getLinks()) {
            if (skip && p[0] == skipX && p[1] == skipY && p[2] == skipZ) continue;
            int[] m = getLinkMounts(p[0], p[1], p[2]);
            if (m == null) {
                for (int i = 0; i < 6; i++) counts[i]++;
            } else {
                for (int i : m) counts[i]++;
            }
        }
        return counts;
    }

    private static int maxOf(int[] counts, int[] idx) {
        int m = 0;
        for (int i : idx) m = Math.max(m, counts[i]);
        return m;
    }

    private int pickGroup(int[] counts, int x, int y, int z) {
        double th = Math.toRadians(-angle);
        double c = Math.cos(th);
        double s = Math.sin(th);
        double localX = (x - xCoord) * c - (z - zCoord) * s;
        int near = localX >= 0.0D ? 0 : 1;
        int far = 1 - near;
        return maxOf(counts, Lep110x2.GROUPS[near]) <= maxOf(counts, Lep110x2.GROUPS[far]) ? near : far;
    }

    public boolean canAcceptLink(TileEntityPylonBase other) {
        int[] counts = mountUsage(0, 0, 0, false);
        int[] cand;
        if (other instanceof TileEntityLep110x2Base) {
            cand = new int[] { 0, 1, 2, 3, 4, 5 };
        } else {
            cand = Lep110x2.GROUPS[pickGroup(counts, other.xCoord, other.yCoord, other.zCoord)];
        }
        return maxOf(counts, cand) < MAX_PER_MOUNT;
    }

    @Override
    public void addConnection(int x, int y, int z) {
        super.addConnection(x, y, z);
        if (worldObj == null || worldObj.isRemote) return;
        TileEntity other = worldObj.getTileEntity(x, y, z);
        forgetGroup(x, y, z);
        if (other != null && !(other instanceof TileEntityLep110x2Base)) {
            int g = pickGroup(mountUsage(x, y, z, true), x, y, z);
            groups.add(new int[] { x, y, z, g });
        }
        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public void disconnectAndSync() {
        super.disconnectAndSync();
        groups.clear();
    }

    // ------------------------------------------------------------ NBT

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        int[] flat = new int[groups.size() * 4];
        for (int i = 0; i < groups.size(); i++) {
            System.arraycopy(groups.get(i), 0, flat, i * 4, 4);
        }
        nbt.setIntArray("x2groups", flat);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        groups.clear();
        int[] flat = nbt.getIntArray("x2groups");
        for (int i = 0; i + 3 < flat.length; i += 4) {
            groups.add(new int[] { flat[i], flat[i + 1], flat[i + 2], flat[i + 3] });
        }
    }
}