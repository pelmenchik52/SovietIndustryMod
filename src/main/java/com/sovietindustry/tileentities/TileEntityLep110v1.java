package com.sovietindustry.tileentities;

import com.sovietindustry.models.ModelLep110v1;

/**
 * Проміжна (підвісна) опора 110 кВ. Гірлянди висять униз (вони запечені в моделі),
 * провід чіпляється до нижнього затискача кожної гірлянди (8 дисків).
 *
 * Локальні координати тут ПІСЛЯ повороту 180° навколо Z у RenderLep110v1,
 * тобто X дзеркальний до X у ModelLep110v1.
 */
public class TileEntityLep110v1 extends TileEntityLepPylon {

    private static final double[][] MOUNTS = {
        { -ModelLep110v1.lowLeftX(),  ModelLep110v1.lowAttachY(), 0.0D },   // нижня ліва коротка (модель x = -44 px -> +2.75)
        { -ModelLep110v1.lowRightX(), ModelLep110v1.lowAttachY(), 0.0D },   // нижня права довша (модель x = +60 px -> -3.75)
        { -ModelLep110v1.upRightX(),  ModelLep110v1.upAttachY(),  0.0D }    // верхня коротка     (модель x = +44 px -> -2.75)
    };

    public TileEntityLep110v1() {
    }

    @Override
    protected double[][] getLocalMounts() {
        return MOUNTS;
    }
}