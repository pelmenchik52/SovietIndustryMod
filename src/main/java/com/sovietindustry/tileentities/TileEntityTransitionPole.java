package com.sovietindustry.tileentities;

import java.util.ArrayList;
import java.util.List;

import api.hbm.energymk2.Nodespace;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Vec3;

/**
 * Contact mast with a sectional disconnector. The mast carries the contact network,
 * the top crossarm carries the feeder; the disconnector joins the two.
 */
public class TileEntityTransitionPole extends TileEntityContactMast {
    /** How many blocks above the mast height the feeder crossarm block stands. */
    public static final int TOP_ABOVE = 4;

    private boolean closed = true;
    private int timer = 0;

    public boolean isClosed() {
        return closed;
    }

    public void toggle() {
        closed = !closed;
        markDirty();
        applySwitch();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    public TileEntityTransitionTop getTop() {
        if (worldObj == null) return null;
        TileEntity te = worldObj.getTileEntity(xCoord, yCoord + mastHeight + TOP_ABOVE, zCoord);
        return te instanceof TileEntityTransitionTop ? (TileEntityTransitionTop) te : null;
    }

    /** No side feeder arm: the feeder is on the top crossarm. */
    @Override
    public Vec3 getFeederPos() {
        return null;
    }

    @Override
    public List<int[]> getLinks() {
        List<int[]> out = new ArrayList<int[]>();
        for (Object o : connected) {
            int[] p = (int[]) o;
            if (p[0] == xCoord && p[1] == yCoord + mastHeight + TOP_ABOVE && p[2] == zCoord) continue;
            out.add(p);
        }
        return out;
    }

    /** Keeps the internal link in step with the switch, also after "cut all wires". */
    @Override
    public void updateEntity() {
        super.updateEntity();
        if (worldObj == null || worldObj.isRemote || ++timer < 20) return;
        timer = 0;
        applySwitch();
    }

    private void applySwitch() {
        TileEntityTransitionTop top = getTop();
        if (top == null) return;
        boolean changed = top.setSwitched(closed);
        int ty = top.yCoord;
        if (isLinkedTo(xCoord, ty, zCoord) != closed) {
            if (closed) {
                connected.add(new int[] { xCoord, ty, zCoord });
            } else {
                for (int i = connected.size() - 1; i >= 0; i--) {
                    int[] p = (int[]) connected.get(i);
                    if (p[0] == xCoord && p[1] == ty && p[2] == zCoord) connected.remove(i);
                }
            }
            changed = true;
        }
        if (!changed) return;
        for (TileEntity te : new TileEntity[] { this, top }) {
            te.markDirty();
            worldObj.markBlockForUpdate(te.xCoord, te.yCoord, te.zCoord);
            Nodespace.destroyNode(worldObj, te.xCoord, te.yCoord, te.zCoord);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setBoolean("closed", closed);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        closed = !nbt.hasKey("closed") || nbt.getBoolean("closed");
    }
}
