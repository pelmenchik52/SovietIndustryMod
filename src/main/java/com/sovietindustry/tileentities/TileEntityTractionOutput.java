package com.sovietindustry.tileentities;

import java.util.ArrayList;
import java.util.List;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.api.ICatenary;
import com.sovietindustry.api.IPairFeeder;
import com.sovietindustry.api.ITractionPort;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

/** Feeder output of the traction substation. */
public class TileEntityTractionOutput extends TileEntityLepPylon implements ICatenary, IPairFeeder, ITractionPort {
    private static final double[][] MOUNTS = { { -0.65D, 8.42D, 0.0D }, { 0.65D, 8.42D, 0.0D } };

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
        return Vec3.createVectorHelper((m[0].xCoord + m[1].xCoord) / 2.0D, m[0].yCoord,
            (m[0].zCoord + m[1].zCoord) / 2.0D);
    }

    @Override
    public Vec3[] getFeederPair() {
        return getMountPos();
    }

    @Override
    public ConnectionType getConnectionType() {
        return ConnectionType.SINGLE;
    }

    @Override
    public double getMaxWireLength() {
        return CatenaryConfig.maxSpan;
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

