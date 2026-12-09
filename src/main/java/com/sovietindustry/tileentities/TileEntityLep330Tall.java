package com.sovietindustry.tileentities;

/**
 * Висока перехідна опора 330 кВ. Гірлянди запечені в моделі (11 тарілок, як у проміжної 330 кВ), на кінці кожної
 * вилка під пару проводів; дроти чіпляються до центру вилки й розходяться вздовж осі траверси на WIRE_SPACING.
 * Два грозозахисні троси йдуть від кінців верхньої перекладини. Для NTM це звичайний вузол TRIPLE, тому
 * з'єднується котушкою так само, як решта опор 330 кВ.
 */
public class TileEntityLep330Tall extends TileEntityLep330Base {

    public TileEntityLep330Tall() {
    }

    @Override
    protected double[][] getLocalMounts() {
        return Lep330Tall.mounts();
    }

    @Override
    protected double[][] getLocalGround() {
        return Lep330Tall.ground();
    }

    /** Пара проводів на фазі розведена ширше, ніж у проміжної опори, щоб вилка читалась. */
    @Override
    public double getWireSpacing() {
        return Lep330Tall.WIRE_SPACING;
    }

    @Override
    public int getWiresPerString() {
        return Lep330Tall.WIRES_PER_STRING;
    }

    @Override
    protected double renderHeight() {
        return Lep330Tall.TOP + 2.0D;
    }
}
