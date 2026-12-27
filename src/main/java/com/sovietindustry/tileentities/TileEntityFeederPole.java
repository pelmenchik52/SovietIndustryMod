package com.sovietindustry.tileentities;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.api.ICatenary;
import com.sovietindustry.api.IPairFeeder;

import net.minecraft.util.Vec3;

/** Pole of a feeder line between the traction substation and the contact network. */
public class TileEntityFeederPole extends TileEntityLepPylon implements ICatenary, IPairFeeder {
    public static final int HEIGHT = 9;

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
}
