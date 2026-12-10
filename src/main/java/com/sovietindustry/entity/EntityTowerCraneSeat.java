package com.sovietindustry.entity;

import com.sovietindustry.crane.TowerCraneSetup;
import com.sovietindustry.tileentities.TileEntityTowerCrane;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** Rideable seat of the tower crane cab. */
public class EntityTowerCraneSeat extends Entity implements IEntityAdditionalSpawnData {
    public static final double RIDE_OFFSET = 0.20D;

    private int tx, ty, tz;
    private int pendingRiderId = -1;
    private int riderId = -1;
    private boolean hadRider = false;
    private boolean hasEntry = false;
    private double entryX, entryY, entryZ;
    private float entryYaw, entryPitch;
    private int life = 0;
    private boolean released = false;

    public EntityTowerCraneSeat(World w) {
        super(w);
        setSize(0.2F, 0.2F);
        noClip = true;
        ignoreFrustumCheck = true;
    }

    public EntityTowerCraneSeat(World w, int x, int y, int z) {
        this(w);
        tx = x;
        ty = y;
        tz = z;
    }

    public void setEntry(double x, double y, double z) {
        setEntry(x, y, z, 0.0F, 0.0F);
    }

    public void setEntry(double x, double y, double z, float yaw, float pitch) {
        hasEntry = true;
        entryX = x;
        entryY = y;
        entryZ = z;
        entryYaw = yaw;
        entryPitch = pitch;
    }

    public void setPendingRider(int id) {
        pendingRiderId = id;
    }

    public boolean hasRiderOrPending() {
        return riddenByEntity != null || pendingRiderId >= 0;
    }

    public TileEntityTowerCrane getCrane() {
        if (!worldObj.blockExists(tx, ty, tz)) return null;
        TileEntity te = worldObj.getTileEntity(tx, ty, tz);
        return te instanceof TileEntityTowerCrane ? (TileEntityTowerCrane) te : null;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        life++;

        TileEntityTowerCrane c = getCrane();
        if (c == null) {
            if (!worldObj.isRemote && worldObj.blockExists(tx, ty, tz)) release();
            return;
        }
        double[] p = c.seatPos(c.phi);
        setPosition(p[0], p[1], p[2]);
        rotationYaw = c.seatYaw();

        if (worldObj.isRemote) return;

        if (pendingRiderId >= 0 && life >= 3) {
            Entity e = worldObj.getEntityByID(pendingRiderId);
            pendingRiderId = -1;
            if (e instanceof EntityPlayer && !e.isDead && e.ridingEntity == null) {
                e.mountEntity(this);
            }
        }

        if (riddenByEntity != null) {
            hadRider = true;
            riderId = riddenByEntity.getEntityId();
        } else if (hadRider) {
            c.stopAll();
            release();
        } else if (pendingRiderId < 0 && life > 10) {
            setDead();
        }
    }

    public void release() {
        if (worldObj.isRemote || released) return;
        released = true;
        Entity e = riddenByEntity != null ? riddenByEntity
            : (riderId >= 0 ? worldObj.getEntityByID(riderId) : null);
        if (e != null && !e.isDead) {
            if (e.ridingEntity == this) e.mountEntity(null);
            double[] under = findUnderCranePos();
            if (under != null) {
                if (e instanceof EntityLivingBase) {
                    ((EntityLivingBase) e).setPositionAndUpdate(under[0], under[1], under[2]);
                } else {
                    e.setLocationAndAngles(under[0], under[1], under[2], e.rotationYaw, e.rotationPitch);
                }
                e.fallDistance = 0.0F;
            } else {
                double ex = hasEntry ? entryX : tx + 0.5D;
                double ey = hasEntry ? entryY : ty - 1.0D;
                double ez = hasEntry ? entryZ : tz + 0.5D;
                if (e instanceof EntityLivingBase) {
                    ((EntityLivingBase) e).setPositionAndUpdate(ex, ey, ez);
                    if (hasEntry) {
                        e.rotationYaw = entryYaw;
                        e.rotationPitch = entryPitch;
                    }
                } else {
                    if (hasEntry) {
                        e.setLocationAndAngles(ex, ey, ez, entryYaw, entryPitch);
                    } else {
                        e.setLocationAndAngles(ex, ey, ez, e.rotationYaw, e.rotationPitch);
                    }
                }
            }
        }
        setDead();
    }

    private boolean scaffoldAt(int x, int y, int z) {
        if (!worldObj.blockExists(x, y, z)) return false;
        net.minecraft.block.Block b = worldObj.getBlock(x, y, z);
        return b == TowerCraneSetup.towerScaffold || b == TowerCraneSetup.towerBase;
    }

    private boolean solidAt(int x, int y, int z) {
        if (y < 0) return true;
        if (!worldObj.blockExists(x, y, z)) return true;
        if (scaffoldAt(x, y, z)) return false;
        return worldObj.getBlock(x, y, z).getMaterial().blocksMovement();
    }

    private double[] findUnderCranePos() {
        int lowest = Math.max(1, ty - 8);
        for (int y = ty - 2; y >= lowest; y--) {
            boolean support = solidAt(tx, y - 1, tz) || scaffoldAt(tx, y, tz) || scaffoldAt(tx, y - 1, tz);
            if (!solidAt(tx, y, tz) && !solidAt(tx, y + 1, tz) && support) {
                return new double[] { tx + 0.5D, y, tz + 0.5D };
            }
        }
        return null;
    }

    @Override public double getMountedYOffset() { return RIDE_OFFSET; }
    @Override public boolean shouldRiderSit() { return true; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean canBePushed() { return false; }
    @Override public boolean attackEntityFrom(DamageSource src, float amount) { return false; }
    @Override public boolean interactFirst(EntityPlayer player) { return false; }

    @Override protected void entityInit() {}
    @Override protected void readEntityFromNBT(NBTTagCompound tag) {}
    @Override protected void writeEntityToNBT(NBTTagCompound tag) {}
    @Override public boolean writeToNBTOptional(NBTTagCompound tag) { return false; }

    @Override
    public void writeSpawnData(ByteBuf buf) {
        buf.writeInt(tx);
        buf.writeInt(ty);
        buf.writeInt(tz);
    }

    @Override
    public void readSpawnData(ByteBuf buf) {
        tx = buf.readInt();
        ty = buf.readInt();
        tz = buf.readInt();
    }
}
