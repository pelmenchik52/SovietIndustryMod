package com.sovietindustry.blocks;

import com.sovietindustry.crane.TowerBaseGeo;
import com.sovietindustry.crane.TowerCraneGeo;
import com.sovietindustry.tileentities.TileEntityTowerBase;
import com.sovietindustry.tileentities.TileEntityTowerScaffold;

/**
 * Нижня частина баштового крана (опорна стійка): мультиблок 5x5 у плані, шахта 3x3 (2,4 м) і 3 блоки заввишки.
 * Вхід у шахту з одного боку (дивиться на гравця), три стінки решітчасті. Масивні стопки плит з боків і ззаду.
 * Драбина на правій стінці від входу. Уся логіка (розміщення, колізія, видалення) успадкована від скафолда,
 * змінена лише геометрія. Скафолд ставиться зверху центральної колонки.
 */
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

    /** Область 5x5 на двох нижніх рівнях і лише центральна колонка вище. */
    @Override
    protected boolean inPlacementArea(int dx, int dy, int dz) {
        return dy < 2 || (dx == 0 && dz == 0);
    }

    /** Драбина лише всередині шахти 3x3, а не на всій платформі. */
    @Override
    protected boolean ladderAt(TileEntityTowerScaffold te) {
        return Math.abs(te.dx) <= TowerBaseGeo.SCAF_RADIUS && Math.abs(te.dz) <= TowerBaseGeo.SCAF_RADIUS;
    }
}
