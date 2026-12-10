package com.sovietindustry.blocks;

import com.sovietindustry.crane.TowerBaseGeo;
import com.sovietindustry.crane.TowerCraneGeo;
import com.sovietindustry.tileentities.TileEntityTowerBase;
import com.sovietindustry.tileentities.TileEntityTowerScaffold;

/** Base of the tower crane. */
public class BlockTowerBase extends BlockTowerScaffold {
    public BlockTowerBase() {
        super();
        setBlockName("sovietTowerBase");
        setHardness(5.0F);
        setResistance(40.0F);
    }

    @Override protected int radius() { return TowerBaseGeo.RADIUS; }
    @Override protected int height() { return TowerCraneGeo.BASE_BLOCKS; }
    @Override protected double[][] boxes(int facing) { return TowerBaseGeo.boxes(facing); }
    @Override protected TileEntityTowerScaffold newTile() { return new TileEntityTowerBase(); }

    @Override
    protected boolean inPlacementArea(int dx, int dy, int dz) {
        return dy < 2 || (dx == 0 && dz == 0);
    }

    @Override
    protected boolean ladderAt(TileEntityTowerScaffold te) {
        return Math.abs(te.dx) <= TowerBaseGeo.SCAF_RADIUS && Math.abs(te.dz) <= TowerBaseGeo.SCAF_RADIUS;
    }
}
