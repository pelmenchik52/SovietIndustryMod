package com.sovietindustry.tileentities;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.api.ICatenary;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

/** Railway contact mast. Mount 0 is the contact wire, mount 1 the feeder. */
public class TileEntityContactMast extends TileEntityLepPylon implements ICatenary {
    public static final double FEEDER_X = 1.35D;

    // Sizes are fixed when the mast is placed, so a config change never breaks old masts.
    public int mastHeight = CatenaryConfig.mastHeight;
    public double wireHeight = CatenaryConfig.wireHeight;
    public double wireOffset = CatenaryConfig.wireOffset();

    /** Local coordinates: the cantilever points to -X. */
    @Override
    protected double[][] getLocalMounts() {
        return new double[][] {
            { -wireOffset, wireHeight, 0.0D },
            { FEEDER_X, mastHeight - 0.95D, 0.0D }
        };
    }

    public static double messengerHeight(double mastHeight, double wireHeight) {
        return Math.min(wireHeight + 1.85D, mastHeight - 0.4D);
    }

    /** Where the messenger cable hangs, relative to the block corner. */
    public Vec3 getMessengerPos() {
        double[] w = toWorldOffset(-wireOffset, messengerHeight(mastHeight, wireHeight), 0.0D);
        return Vec3.createVectorHelper(0.5D + w[0], w[1], 0.5D + w[2]);
    }

    @Override
    public Vec3 getFeederPos() {
        return getMountPos()[1];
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
        nbt.setInteger("mastH", mastHeight);
        nbt.setDouble("wireH", wireHeight);
        nbt.setDouble("wireOff", wireOffset);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        if (nbt.hasKey("mastH")) {
            mastHeight = nbt.getInteger("mastH");
            wireHeight = nbt.getDouble("wireH");
            wireOffset = nbt.getDouble("wireOff");
        }
    }
}
