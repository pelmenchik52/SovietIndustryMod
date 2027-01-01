package com.sovietindustry.tileentities;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.api.ICatenary;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * Insulator and fixator on the headspan cables over a track. The longitudinal contact line
 * connects here: the contact wire under the lower cable, the messenger under the upper one.
 */
public class TileEntityHeadspanHanger extends TileEntityLepPylon implements ICatenary {
    /** Offset of the point on the cables from the block centre. */
    public double offX, offZ;
    /** World heights of the two fixing cables and of the carrying cable above this point. */
    public double lower, upper, top;
    /** Direction of the cables. */
    public double dirX = 1.0D, dirZ = 0.0D;
    private int mastX, mastY, mastZ;
    public boolean noDrop = false;
    private int checkTimer = 0;

    /** The hanger in the column above a clicked block, or null. */
    public static TileEntityHeadspanHanger above(World world, int x, int y, int z) {
        for (int dy = 0; dy <= 32 && y + dy < 256; dy++) {
            TileEntity te = world.getTileEntity(x, y + dy, z);
            if (te instanceof TileEntityHeadspanHanger) return (TileEntityHeadspanHanger) te;
        }
        return null;
    }

    /** The hanger the player looks at, any of its parts, or null. */
    public static TileEntityHeadspanHanger aimed(World world, EntityPlayer player) {
        for (Vec3 p : TileEntityFlexMast.sight(world, player)) {
            for (Object o : world.loadedTileEntityList) {
                if (!(o instanceof TileEntityHeadspanHanger)) continue;
                TileEntityHeadspanHanger h = (TileEntityHeadspanHanger) o;
                if (h.isHit(p)) return h;
            }
        }
        return null;
    }

    public boolean isHit(Vec3 p) {
        double dx = p.xCoord - (xCoord + 0.5D + offX), dz = p.zCoord - (zCoord + 0.5D + offZ);
        double along = dx * dirX + dz * dirZ, off = dx * dirZ - dz * dirX;
        return Math.abs(off) < 0.35D && along > -0.35D && along < 1.4D
            && p.yCoord > lower - 0.65D && p.yCoord < upper + 0.2D;
    }

    public void attach(TileEntityFlexMast mast, double ox, double oz) {
        mastX = mast.xCoord;
        mastY = mast.yCoord;
        mastZ = mast.zCoord;
        offX = ox;
        offZ = oz;
        follow(mast);
        sync();
    }

    private boolean follow(TileEntityFlexMast mast) {
        double dx = mast.spanX - mast.xCoord, dz = mast.spanZ - mast.zCoord;
        double len = Math.max(1.0D, Math.sqrt(dx * dx + dz * dz));
        double along = ((xCoord + 0.5D + offX - mast.xCoord - 0.5D) * dx
            + (zCoord + 0.5D + offZ - mast.zCoord - 0.5D) * dz) / len;
        double carrying = mast.carryingY((along - 0.2D) / Math.max(0.6D, len - 0.4D));
        if (lower == mast.spanHeight && upper == mast.spanUpper && top == carrying
            && dirX == dx / len && dirZ == dz / len) {
            return false;
        }
        lower = mast.spanHeight;
        upper = mast.spanUpper;
        top = carrying;
        dirX = dx / len;
        dirZ = dz / len;
        return true;
    }

    /** Falls down when its cables are taken away; moves with them when their height changes. */
    @Override
    public void updateEntity() {
        super.updateEntity();
        if (worldObj == null || worldObj.isRemote || ++checkTimer < 20) return;
        checkTimer = 0;
        if (!worldObj.blockExists(mastX, mastY, mastZ)) return;
        TileEntity te = worldObj.getTileEntity(mastX, mastY, mastZ);
        if (!(te instanceof TileEntityFlexMast) || !((TileEntityFlexMast) te).hasSpan) {
            worldObj.setBlockToAir(xCoord, yCoord, zCoord);
        } else if (follow((TileEntityFlexMast) te)) {
            sync();
        }
    }

    private void sync() {
        markDirty();
        if (worldObj != null) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    protected double[][] getLocalMounts() {
        return new double[][] { { offX, lower - TileEntityFlexMast.FIXATOR_DROP - yCoord, offZ } };
    }

    /** As high above the contact wire as on a contact mast, leaving room for the insulator. */
    public double messengerY() {
        double rise = TileEntityContactMast.messengerHeight(CatenaryConfig.mastHeight, CatenaryConfig.wireHeight)
            - CatenaryConfig.wireHeight;
        return Math.min(lower - TileEntityFlexMast.FIXATOR_DROP + rise, upper - 0.7D);
    }

    @Override
    public Vec3 getMessengerPos() {
        return Vec3.createVectorHelper(0.5D + offX, messengerY() - yCoord, 0.5D + offZ);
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

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setDouble("offX", offX);
        nbt.setDouble("offZ", offZ);
        nbt.setDouble("low", lower);
        nbt.setDouble("up", upper);
        nbt.setDouble("top", top);
        nbt.setDouble("dirX", dirX);
        nbt.setDouble("dirZ", dirZ);
        nbt.setIntArray("mast", new int[] { mastX, mastY, mastZ });
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        offX = nbt.getDouble("offX");
        offZ = nbt.getDouble("offZ");
        lower = nbt.getDouble("low");
        upper = nbt.getDouble("up");
        top = nbt.getDouble("top");
        dirX = nbt.getDouble("dirX");
        dirZ = nbt.getDouble("dirZ");
        int[] m = nbt.getIntArray("mast");
        if (m.length == 3) {
            mastX = m[0];
            mastY = m[1];
            mastZ = m[2];
        }
    }
}
