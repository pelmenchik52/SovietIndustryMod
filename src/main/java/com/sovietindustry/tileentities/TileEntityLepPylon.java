package com.sovietindustry.tileentities;

import java.util.ArrayList;
import java.util.List;
import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.network.PacketRequestPylonSync;

import com.hbm.tileentity.network.TileEntityPylonBase;
import com.sovietindustry.api.IWiredPylon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.util.ForgeDirection;

/** Base tile entity of pylons: wire connections and client sync. */
public abstract class TileEntityLepPylon extends TileEntityPylonBase implements IWiredPylon {
    public static final double MAX_SPAN = 75.0D;
    public static final int MAX_LINE_CONNECTIONS = 2;

    public float angle = 0.0F;

    private boolean clientSynced = false;

    private int syncRequestCooldown = 0;

    public boolean isSynced() {
        return worldObj == null || !worldObj.isRemote || clientSynced;
    }

    protected abstract double[][] getLocalMounts();

    @Override
    public boolean hasAnchorStrings() {
        return false;
    }

    @Override
    public double getStringLength() {
        return 1.2D;
    }

    public void setAngle(float angle) {
        this.angle = angle;
        markDirty();
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    public double[] toWorldOffset(double lx, double ly, double lz) {
        double th = Math.toRadians(-angle);
        double c = Math.cos(th);
        double s = Math.sin(th);
        return new double[] { lx * c + lz * s, ly, -lx * s + lz * c };
    }

    @Override
    public Vec3[] getMountPos() {
        double[][] m = getLocalMounts();
        Vec3[] r = new Vec3[m.length];
        for (int i = 0; i < m.length; i++) {
            double[] w = toWorldOffset(m[i][0], m[i][1], m[i][2]);
            r[i] = Vec3.createVectorHelper(0.5D + w[0], w[1], 0.5D + w[2]);
        }
        return r;
    }

    @Override
    public ConnectionType getConnectionType() {
        return ConnectionType.TRIPLE;
    }

    @Override
    public double getMaxWireLength() {
        return MAX_SPAN;
    }

    @Override
    public boolean canConnect(ForgeDirection dir) {
        return false;
    }

    @Override
    public List<int[]> getLinks() {
        List<int[]> out = new ArrayList<int[]>();
        for (Object o : connected) {
            out.add((int[]) o);
        }
        return out;
    }

    @Override
    public int[] getLinkMounts(int x, int y, int z) {
        return null;
    }

    protected double renderHeight() {
        return 15.0D;
    }

    public boolean hasNode() {
        return node != null && !node.expired;
    }

    public boolean isLinkedTo(int x, int y, int z) {
        for (Object o : connected) {
            int[] p = (int[]) o;
            if (p[0] == x && p[1] == y && p[2] == z) return true;
        }
        return false;
    }

    public void disconnectAndSync() {
        List<int[]> links = new ArrayList<int[]>();
        for (Object o : connected) {
            links.add((int[]) o);
        }
        disconnectAll();
        connected.clear();
        markDirty();
        if (worldObj != null) {
            for (int[] p : links) {
                worldObj.markBlockForUpdate(p[0], p[1], p[2]);
            }
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setFloat("angle", angle);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        angle = nbt.getFloat("angle");
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound nbt = new NBTTagCompound();
        writeToNBT(nbt);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, nbt);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        connected.clear();
        readFromNBT(pkt.func_148857_g());
        clientSynced = true;
        if (worldObj != null) {
            worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
        }
    }

    @Override
    public void validate() {
        super.validate();
        if (worldObj != null && worldObj.isRemote && (angle != 0.0F || !connected.isEmpty())) {
            clientSynced = true;
        }
    }
    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 65536.0D;
    }

    @Override
    public void updateEntity() {
        super.updateEntity();
        if (worldObj != null && worldObj.isRemote && !clientSynced) {
            if (syncRequestCooldown <= 0) {
                SovietIndustryMod.network.sendToServer(new PacketRequestPylonSync(xCoord, yCoord, zCoord));
                syncRequestCooldown = 20;
            } else {
                syncRequestCooldown--;
            }
        }
    }
}
