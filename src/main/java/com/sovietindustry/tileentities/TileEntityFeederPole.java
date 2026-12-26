package com.sovietindustry.tileentities;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.api.ICatenary;

import net.minecraft.util.Vec3;

/** Pole of a feeder line between the traction substation and the contact network. */
public class TileEntityFeederPole extends TileEntityLepPylon implements ICatenary {
    public static final int HEIGHT = 9;

    private static final double[][] MOUNTS = { { 0.0D, 8.45D, 0.25D } };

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
        return getMountPos()[0];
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
