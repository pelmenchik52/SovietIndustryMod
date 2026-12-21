package com.sovietindustry.entity;

import com.sovietindustry.tileentities.TileEntityCraneKKS10;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Rideable operator seat of the KKS-10 cab. It follows the crane along the track. */
public class EntityGantryCabSeat extends Entity {
    public static final double RIDE_OFFSET = 0.5D;

    private Entity lastRider;
    private boolean yawInit = false;

    public EntityGantryCabSeat(World world) {
        super(world);
        setSize(0.5F, 0.5F);
        noClip = true;
        ignoreFrustumCheck = true;
    }

    public EntityGantryCabSeat(World world, int cx, int cy, int cz) {
        this(world);
        dataWatcher.updateObject(20, Integer.valueOf(cx));
        dataWatcher.updateObject(21, Integer.valueOf(cy));
        dataWatcher.updateObject(22, Integer.valueOf(cz));
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, Integer.valueOf(0));
        dataWatcher.addObject(21, Integer.valueOf(0));
        dataWatcher.addObject(22, Integer.valueOf(0));
    }

    public int cx() {
        return dataWatcher.getWatchableObjectInt(20);
    }

    public int cy() {
        return dataWatcher.getWatchableObjectInt(21);
    }

    public int cz() {
        return dataWatcher.getWatchableObjectInt(22);
    }

    @Override
    public double getMountedYOffset() {
        return 0.0D;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    @Override
    public void moveEntity(double dx, double dy, double dz) {
    }

    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int inc) {
    }

    public void setVelocity(double x, double y, double z) {
    }

    private TileEntityCraneKKS10 findCrane() {
        int x = cx(), y = cy(), z = cz();
        if (!worldObj.blockExists(x, y, z)) return null;
        TileEntity te = worldObj.getTileEntity(x, y, z);
        if (te instanceof TileEntityCraneKKS10 && ((TileEntityCraneKKS10) te).assembled) return (TileEntityCraneKKS10) te;
        return null;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        TileEntityCraneKKS10 crane = findCrane();

        if (!worldObj.isRemote) {
            if (riddenByEntity != null) lastRider = riddenByEntity;
            if (crane == null || riddenByEntity == null) {
                eject(crane);
                return;
            }
        }
        if (crane == null) return;

        double[] p = crane.seatFloorPos();
        setPosition(p[0], p[1] + RIDE_OFFSET, p[2]);
        rotationYaw = crane.seatYaw();

        if (worldObj.isRemote && !yawInit && riddenByEntity != null) {
            riddenByEntity.rotationYaw = rotationYaw;
            riddenByEntity.prevRotationYaw = rotationYaw;
            riddenByEntity.rotationPitch = 25.0F;
            riddenByEntity.prevRotationPitch = 25.0F;
            yawInit = true;
        }
    }

    private void eject(TileEntityCraneKKS10 crane) {
        Entity r = riddenByEntity != null ? riddenByEntity : lastRider;
        if (riddenByEntity != null) riddenByEntity.mountEntity(null);
        if (crane != null) crane.stopCab();
        if (r instanceof EntityPlayerMP && !r.isDead) {
            EntityPlayerMP pl = (EntityPlayerMP) r;
            double[] pos = crane != null ? crane.exitPos() : new double[] { cx() + 0.5D, cy() + 1.05D, cz() + 0.5D };
            pl.fallDistance = 0.0F;
            pl.playerNetServerHandler.setPlayerLocation(pos[0], pos[1], pos[2], pl.rotationYaw, pl.rotationPitch);
        }
        setDead();
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        dataWatcher.updateObject(20, Integer.valueOf(tag.getInteger("cx")));
        dataWatcher.updateObject(21, Integer.valueOf(tag.getInteger("cy")));
        dataWatcher.updateObject(22, Integer.valueOf(tag.getInteger("cz")));
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setInteger("cx", cx());
        tag.setInteger("cy", cy());
        tag.setInteger("cz", cz());
    }
}
