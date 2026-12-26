package com.sovietindustry.tileentities;

import java.util.ArrayList;
import java.util.List;

import com.sovietindustry.api.ITractionPort;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

/**
 * 110 kV input portal: six wires from a double-circuit angle pylon.
 * Extends the 6-wire pylon base so that the wire code treats all six contacts alike.
 */
public class TileEntityTractionInput extends TileEntityLep110x2Base implements ITractionPort {
    private static final double[] PHASE_X = { 2.75D, 1.75D, 0.75D, -2.75D, -1.75D, -0.75D };
    public static final double MOUNT_Y = 7.4D;
    public static final double GROUND_MOUNT_Y = 9.0D;

    @Override
    protected double[][] getLocalMounts() {
        double[][] r = new double[6][];
        for (int i = 0; i < 6; i++) r[i] = new double[] { PHASE_X[i], MOUNT_Y, 0.0D };
        return r;
    }

    @Override
    protected double mountDrop() {
        return 0.0D;
    }

    @Override
    public boolean hasAnchorStrings() {
        return true;
    }

    @Override
    public double getStringLength() {
        return 0.95D;
    }

    @Override
    public Vec3 getGroundMount() {
        return Vec3.createVectorHelper(0.5D, GROUND_MOUNT_Y, 0.5D);
    }

    private int[] master;

    @Override
    public void setMaster(int x, int y, int z) {
        master = new int[] { x, y, z };
        markDirty();
    }

    @Override
    public int[] getMaster() {
        return master;
    }

    @Override
    public boolean linkToMaster() {
        if (master == null || isLinkedTo(master[0], master[1], master[2])) return false;
        connected.add(new int[] { master[0], master[1], master[2] });
        return true;
    }

    /** The internal link to the substation is not a wire. */
    @Override
    public List<int[]> getLinks() {
        List<int[]> out = new ArrayList<int[]>();
        for (Object o : connected) {
            int[] p = (int[]) o;
            if (master != null && p[0] == master[0] && p[1] == master[1] && p[2] == master[2]) continue;
            out.add(p);
        }
        return out;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        if (master != null) nbt.setIntArray("master", master);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        int[] m = nbt.getIntArray("master");
        master = m.length == 3 ? m : null;
    }
}

