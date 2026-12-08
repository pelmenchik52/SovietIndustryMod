package com.sovietindustry.models;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 3D модель одноланцюгової проміжної залізобетонної опори ЛЕП 110 кВ (ПБ110-1 / СК-22) за кресленням.
 * Висота: 16 блоків (256 пікселів), 1 блок = 16 px.
 */
@SideOnly(Side.CLIENT)
public class ModelLep110v1 extends ModelBase {

    private static final int STEEL_U = 64;
    private static final int STEEL_V = 4;

    public ModelRenderer foundationBase;
    public ModelRenderer foundationFlange;
    public ModelRenderer poleSection1;
    public ModelRenderer poleSection2;
    public ModelRenderer poleSection3;
    public ModelRenderer poleSection4;
    public ModelRenderer poleSection5;
    public ModelRenderer groundSpire;
    public ModelRenderer groundHook;

    private final List<ModelRenderer> steel = new ArrayList<ModelRenderer>();

    public static final double HEIGHT_BLOCKS = 16.0D;
    private static final float LOW_Y = -170.0F;
    private static final float UP_Y = -214.0F;
    private static final float LEFT_X = -44.0F;
    private static final float RIGHT_X = 74.0F;
    private static final float UP_TIP_X = 44.0F;
    /** Довга гірлянда на 8 скляних тарілок (17 px). */
    private static final int INS_LEN = 17;

    public static double lowLeftX() { return LEFT_X / 16.0D; }
    public static double lowRightX() { return RIGHT_X / 16.0D; }
    public static double upRightX() { return UP_TIP_X / 16.0D; }
    public static double lowAttachY() { return (-LOW_Y - 1.5D - INS_LEN + 0.5D) / 16.0D; }
    public static double upAttachY() { return (-UP_Y - 1.5D - INS_LEN + 0.5D) / 16.0D; }

    public ModelLep110v1() {
        textureWidth = 128;
        textureHeight = 128;

        // 1. Невеликий комірець біля землі (0.5 м за кресленням)
        foundationBase = new ModelRenderer(this, 0, 48);
        foundationBase.addBox(-5.5F, -5.0F, -5.5F, 11, 5, 11);
        foundationBase.setRotationPoint(0.0F, 0.0F, 0.0F);

        foundationFlange = new ModelRenderer(this, 0, 64);
        foundationFlange.addBox(-5.0F, -7.0F, -5.0F, 10, 2, 10);
        foundationFlange.setRotationPoint(0.0F, 0.0F, 0.0F);

        // 2. Струнка конічна стійка СК-22 (до -244 px)
        poleSection1 = new ModelRenderer(this, 0, 0);
        poleSection1.addBox(-4.5F, -62.0F, -4.5F, 9, 55, 9);
        poleSection1.setRotationPoint(0.0F, 0.0F, 0.0F);

        poleSection2 = new ModelRenderer(this, 20, 0);
        poleSection2.addBox(-4.0F, -120.0F, -4.0F, 8, 58, 8);
        poleSection2.setRotationPoint(0.0F, 0.0F, 0.0F);

        poleSection3 = new ModelRenderer(this, 0, 0);
        poleSection3.addBox(-3.5F, -176.0F, -3.5F, 7, 56, 7);
        poleSection3.setRotationPoint(0.0F, 0.0F, 0.0F);

        poleSection4 = new ModelRenderer(this, 20, 0);
        poleSection4.addBox(-3.0F, -222.0F, -3.0F, 6, 46, 6);
        poleSection4.setRotationPoint(0.0F, 0.0F, 0.0F);

        poleSection5 = new ModelRenderer(this, 0, 0);
        poleSection5.addBox(-2.5F, -244.0F, -2.5F, 5, 22, 5);
        poleSection5.setRotationPoint(0.0F, 0.0F, 0.0F);

        // Грозозахисний шпиль і тримач троса на верхівці (y: -244..-256)
        groundSpire = new ModelRenderer(this, 96, 48);
        groundSpire.addBox(-1.5F, -256.0F, -1.5F, 3, 12, 3);
        groundSpire.setRotationPoint(0.0F, 0.0F, 0.0F);

        groundHook = new ModelRenderer(this, 96, 48);
        groundHook.addBox(-1.0F, -256.0F, -1.0F, 5, 2, 2);
        groundHook.setRotationPoint(0.0F, 0.0F, 0.0F);

        // 3. Нижня траверса як на кресленні:
        //    - горизонтальний брус від LEFT_X до RIGHT_X
        //    - "дашок" від кінців до вершини на стійці (LOW_Y - 14)
        //    - на лівому короткому плечі порожній трикутник без решітки
        //    - на правому довгому плечі одна вертикальна стійка і один розкіс до стійки
        steel.add(strut(LEFT_X, LOW_Y, RIGHT_X, LOW_Y, 3));
        float lowApexY = LOW_Y - 14.0F;
        steel.add(strut(LEFT_X, LOW_Y - 1.0F, 0.0F, lowApexY, 2));
        steel.add(strut(RIGHT_X, LOW_Y - 1.0F, 0.0F, lowApexY, 2));
        // одна стійка + діагональ на довгому правому плечі
        float midX = 32.0F;
        float midTopY = lowApexY + ((LOW_Y - 1.0F) - lowApexY) * (midX / RIGHT_X);
        steel.add(strut(midX, LOW_Y, midX, midTopY, 2));
        steel.add(strut(3.5F, LOW_Y, midX, midTopY, 2));

        // 4. Верхня одностороння траверса: починається строго від правої грані стійки (+2.5 px),
        //    без виступу зліва і без внутрішньої решітки (простий трикутник як на кресленні)
        float upApexY = UP_Y - 13.0F;
        steel.add(strut(2.5F, UP_Y, UP_TIP_X, UP_Y, 3));
        steel.add(strut(UP_TIP_X, UP_Y - 1.0F, 2.5F, upApexY, 2));

        // 5. Гірлянди ізоляторів на 8 дисків
        steel.add(buildInsulatorString(LEFT_X, LOW_Y + 1.0F, 0.0F));
        steel.add(buildInsulatorString(RIGHT_X, LOW_Y + 1.0F, 0.0F));
        steel.add(buildInsulatorString(UP_TIP_X, UP_Y + 1.0F, 0.0F));
    }

    private ModelRenderer strut(float x1, float y1, float x2, float y2, int th) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        int len = Math.max(1, Math.round((float) Math.sqrt(dx * dx + dy * dy)));
        int seg = 8 - th;
        ModelRenderer r = new ModelRenderer(this, STEEL_U, STEEL_V);
        r.setRotationPoint(x1, y1, 0.0F);
        r.rotateAngleZ = (float) Math.atan2(dy, dx);
        float o = -th / 2.0F;
        for (int p = 0; p < len; p += seg) {
            r.setTextureOffset(STEEL_U, STEEL_V);
            r.addBox((float) p, o, o, Math.min(seg, len - p), th, th);
        }
        return r;
    }

    /**
     * Гірлянда скляних ізоляторів на 8 дисків (висота 17 px).
     */
    private ModelRenderer buildInsulatorString(float x, float y, float z) {
        ModelRenderer root = new ModelRenderer(this, 96, 48);
        root.setRotationPoint(x, y, z);

        root.addBox(-1.0F, -0.5F, -1.0F, 2, 1, 2); // вушко кріплення
        root.addBox(-1.0F, 0.5F, -1.0F, 2, 15, 2); // стрижень

        for (int i = 0; i < 8; i++) {
            float dy = 1.0F + i * 1.75F;
            root.setTextureOffset(64, 48);
            root.addBox(-2.0F, dy, -2.0F, 4, 1, 4);
            root.addBox(-1.5F, dy + 0.8F, -1.5F, 3, 1, 3);
        }

        root.setTextureOffset(96, 48);
        root.addBox(-1.5F, 15.2F, -1.5F, 3, 2, 3);
        root.addBox(-2.5F, 16.0F, -0.5F, 5, 1, 1);

        return root;
    }

    public void renderAll() {
        float f5 = 0.0625F;

        foundationBase.render(f5);
        foundationFlange.render(f5);
        poleSection1.render(f5);
        poleSection2.render(f5);
        poleSection3.render(f5);
        poleSection4.render(f5);
        poleSection5.render(f5);
        groundSpire.render(f5);
        groundHook.render(f5);

        for (ModelRenderer r : steel) {
            r.render(f5);
        }
    }
}