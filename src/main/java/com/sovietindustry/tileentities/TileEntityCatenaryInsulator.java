package com.sovietindustry.tileentities;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.api.ICatenary;

import net.minecraft.util.Vec3;

/** Wire point of the crossbeam. The contact wire runs one block below this block. */
public class TileEntityCatenaryInsulator extends TileEntityLepPylon implements ICatenary {
    /** Under a truss on a 9 block pole this is 7 blocks above the ground. */
    public static final double CONTACT_Y = -1.0D;
    public static final double MESSENGER_Y = 0.12D;

    @Override
    protected double[][] getLocalMounts() {
        return new double[][] { { 0.0D, CONTACT_Y, 0.0D } };
    }

    @Override
    public Vec3 getMessengerPos() {
        return Vec3.createVectorHelper(0.5D, MESSENGER_Y, 0.5D);
    }

    @Override
    public Vec3 getFeederPos() {
        return null;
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
