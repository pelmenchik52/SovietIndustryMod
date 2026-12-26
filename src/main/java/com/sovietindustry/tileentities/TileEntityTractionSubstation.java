package com.sovietindustry.tileentities;

import java.util.ArrayList;
import java.util.List;

import com.hbm.tileentity.network.TileEntityPylonBase;
import com.sovietindustry.api.ITractionPort;

import api.hbm.energymk2.Nodespace;

import net.minecraft.tileentity.TileEntity;

/**
 * Master tile entity of the traction substation. Every port is linked to it,
 * so inputs and outputs form one HBM power network.
 */
public class TileEntityTractionSubstation extends TileEntityLepPylon {
    private static final double[][] NO_MOUNTS = new double[0][];

    private int linkTimer = 0;

    @Override
    protected double[][] getLocalMounts() {
        return NO_MOUNTS;
    }

    @Override
    public List<int[]> getLinks() {
        return new ArrayList<int[]>();
    }

    public int[] portPos(int i) {
        int[] o = TractionLayout.toWorld(angle, TractionLayout.PORTS[i][0], TractionLayout.PORTS[i][1]);
        return new int[] { xCoord + o[0], yCoord, zCoord + o[1] };
    }

    /** The port that a click on the given cell of the multiblock means. */
    public TileEntityPylonBase getWireTarget(int dx, int dz) {
        if (worldObj == null) return null;
        int[] local = TractionLayout.toLocal(angle, dx, dz);
        int meta = local[1] < 0 ? 0 : 1;
        int best = -1;
        for (int i = 0; i < TractionLayout.PORTS.length; i++) {
            int[] p = TractionLayout.PORTS[i];
            if (p[2] != meta) continue;
            if (best < 0 || Math.abs(p[0] - local[0]) < Math.abs(TractionLayout.PORTS[best][0] - local[0])) best = i;
        }
        int[] pos = portPos(best);
        TileEntity te = worldObj.getTileEntity(pos[0], pos[1], pos[2]);
        return te instanceof ITractionPort ? (TileEntityPylonBase) te : null;
    }

    /**
     * Also restores the internal links after "cut all wires" on a port.
     * The link lists are filled directly and the nodes are dropped only afterwards:
     * addConnection() of HBM crashes if the node of the tile entity does not exist at that moment.
     */
    @Override
    public void updateEntity() {
        super.updateEntity();
        if (worldObj == null || worldObj.isRemote || ++linkTimer < 20) return;
        linkTimer = 0;
        List<TileEntity> changed = new ArrayList<TileEntity>();
        for (int i = 0; i < TractionLayout.PORTS.length; i++) {
            int[] p = portPos(i);
            if (!worldObj.blockExists(p[0], p[1], p[2])) continue;
            TileEntity te = worldObj.getTileEntity(p[0], p[1], p[2]);
            if (!(te instanceof ITractionPort)) continue;
            boolean portChanged = ((ITractionPort) te).linkToMaster();
            if (!isLinkedTo(p[0], p[1], p[2])) {
                connected.add(new int[] { p[0], p[1], p[2] });
                portChanged = true;
            }
            if (portChanged) changed.add(te);
        }
        if (changed.isEmpty()) return;
        changed.add(this);
        for (TileEntity te : changed) {
            te.markDirty();
            worldObj.markBlockForUpdate(te.xCoord, te.yCoord, te.zCoord);
            Nodespace.destroyNode(worldObj, te.xCoord, te.yCoord, te.zCoord);
        }
    }
}
