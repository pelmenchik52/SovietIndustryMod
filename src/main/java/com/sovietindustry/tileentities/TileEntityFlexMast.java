package com.sovietindustry.tileentities;

import java.util.Arrays;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.api.ICatenary;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Vec3;

/**
 * Tower of a flexible crossbeam. The player hangs the feeder insulator and the fixators on it.
 * Faces are local: 0 = +X, 1 = +Z, 2 = -X (tracks), 3 = -Z.
 */
public class TileEntityFlexMast extends TileEntityLepPylon implements ICatenary {
    public static final double FEEDER_REACH = 1.35D;

    /** Fixed when the tower is placed, so a config change never breaks old towers. */
    public int mastHeight = CatenaryConfig.flexMastHeight;
    /** Height of the feeder wire above the base; negative if there is no insulator. */
    public double feederY = -1.0D;
    public int feederFace = 0;
    /** One entry per fixator: height in 1/100 of a block, times 4, plus the face. */
    public int[] fixators = new int[0];

    /** Headspan cables to the opposite tower; both towers keep the other one's position and height. */
    public boolean hasSpan = false;
    public int spanX, spanY, spanZ, spanMastHeight;
    /** World height of the lower fixing cable. */
    public double spanHeight;

    public void setSpan(TileEntityFlexMast other, double height) {
        hasSpan = true;
        spanX = other.xCoord;
        spanY = other.yCoord;
        spanZ = other.zCoord;
        spanMastHeight = other.mastHeight;
        spanHeight = height;
        sync();
    }

    /** Takes the cables down from both towers. */
    public void removeSpan() {
        if (!hasSpan) return;
        hasSpan = false;
        sync();
        TileEntity other = worldObj.getTileEntity(spanX, spanY, spanZ);
        if (other instanceof TileEntityFlexMast) {
            TileEntityFlexMast o = (TileEntityFlexMast) other;
            if (o.hasSpan && o.spanX == xCoord && o.spanY == yCoord && o.spanZ == zCoord) {
                o.hasSpan = false;
                o.sync();
            }
        }
    }

    public boolean hasFeeder() {
        return feederY >= 0.0D;
    }

    /** Point in local coordinates: r goes out of the face, s sideways. */
    public static double[] onFace(int face, double r, double s) {
        switch (face) {
            case 1: return new double[] { -s, r };
            case 2: return new double[] { -r, -s };
            case 3: return new double[] { s, -r };
            default: return new double[] { r, s };
        }
    }

    public boolean addFeeder(double y, int face) {
        if (hasFeeder()) return false;
        feederY = Math.max(1.0D, Math.min(mastHeight - 0.75D, y));
        feederFace = face;
        sync();
        return true;
    }

    public boolean addFixator(double y, int face) {
        double h = Math.max(1.0D, Math.min(mastHeight - 0.15D, y));
        int code = (int) Math.round(h * 100.0D) * 4 + face;
        for (int f : fixators) {
            if (f % 4 == face && Math.abs(f / 4 - code / 4) < 20) return false;
        }
        fixators = Arrays.copyOf(fixators, fixators.length + 1);
        fixators[fixators.length - 1] = code;
        sync();
        return true;
    }

    /** Removes the part nearest to the height: 1 insulator, 2 fixator, 0 nothing within reach. */
    public int removeNear(double y, int face) {
        int best = -1;
        double bestScore = 1.0D;
        for (int i = 0; i < fixators.length; i++) {
            double score = Math.abs(fixators[i] / 4 / 100.0D - y) + (fixators[i] % 4 == face ? 0.0D : 0.3D);
            if (score < bestScore) {
                best = i;
                bestScore = score;
            }
        }
        // the insulator string occupies the space from the wire up to its arm
        if (hasFeeder()) {
            double dist = Math.max(0.0D, Math.max(feederY - y, y - (feederY + 0.75D)));
            double score = dist + (feederFace == face ? 0.0D : 0.3D);
            if (score < bestScore) {
                disconnectAndSync();
                feederY = -1.0D;
                sync();
                return 1;
            }
        }
        if (best < 0) return 0;
        int[] left = new int[fixators.length - 1];
        for (int i = 0, j = 0; i < fixators.length; i++) {
            if (i != best) left[j++] = fixators[i];
        }
        fixators = left;
        sync();
        return 2;
    }

    private void sync() {
        markDirty();
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    /** One mount always exists for the base class; without an insulator nothing can be connected to it. */
    @Override
    protected double[][] getLocalMounts() {
        if (!hasFeeder()) return new double[][] { { 0.0D, mastHeight, 0.0D } };
        double[] p = onFace(feederFace, FEEDER_REACH, 0.0D);
        return new double[][] { { p[0], feederY, p[1] } };
    }

    @Override
    public Vec3 getMessengerPos() {
        return null;
    }

    @Override
    public Vec3 getFeederPos() {
        return hasFeeder() ? getMountPos()[0] : null;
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
        nbt.setInteger("flexH", mastHeight);
        nbt.setDouble("feedY", feederY);
        nbt.setInteger("feedFace", feederFace);
        nbt.setIntArray("fix", fixators);
        if (hasSpan) {
            nbt.setIntArray("span", new int[] { spanX, spanY, spanZ, spanMastHeight });
            nbt.setDouble("spanH", spanHeight);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        int[] span = nbt.getIntArray("span");
        hasSpan = span.length == 4;
        if (hasSpan) {
            spanX = span[0];
            spanY = span[1];
            spanZ = span[2];
            spanMastHeight = span[3];
            spanHeight = nbt.getDouble("spanH");
        }
        if (nbt.hasKey("flexH")) {
            mastHeight = nbt.getInteger("flexH");
            feederY = nbt.getDouble("feedY");
            feederFace = nbt.getInteger("feedFace");
            fixators = nbt.getIntArray("fix");
        } else {
            // towers placed before: 10 blocks with everything built in
            mastHeight = 10;
            feederY = 9.05D;
            feederFace = 0;
            fixators = new int[] { 985 * 4 + 2, 835 * 4 + 2, 690 * 4 + 2 };
        }
    }
}
