package com.sovietindustry.tileentities;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.api.ICatenary;

import net.minecraft.util.Vec3;

/** Feeder point of the support standing on the girder. */
public class TileEntityCatenaryTopArm extends TileEntityLepPylon implements ICatenary {
    public static final double TIP_X = -0.75D;
    public static final double FEEDER_Y = 1.45D;

    @Override
    protected double[][] getLocalMounts() {
        return new double[][] { { TIP_X, FEEDER_Y, 0.0D } };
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
