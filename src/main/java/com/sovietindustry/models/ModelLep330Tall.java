package com.sovietindustry.models;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.render.LepGeo;
import com.sovietindustry.tileentities.Lep330Tall;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/**
 * Висока перехідна опора 330 кВ. Два списки відображення:
 *  - каркас (текстура lep_steel): чотири ноги, що звужуються, пояси й повна Х-розкіска на кожній грані
 *    (зигзаг), дві траверси й верхня перекладина у вигляді ферм Уоррена;
 *  - арматура (атлас lep110_single): гірлянди з 11 тарілок, вилка під пару проводів, підвіски грозотросів.
 * Дроти малює LepWireRenderer (від центру вилки пара проводів розходиться вздовж осі траверси).
 */
@SideOnly(Side.CLIENT)
public class ModelLep330Tall {

    private static final ResourceLocation ATLAS =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/lep110_single.png");
    private static final ResourceLocation LATTICE_STEEL =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/lep_steel.png");
    private static final double TEX = 128.0D;

    private static final double[] STEEL = { 64.0D, 4.0D, 80.0D, 12.0D };
    private static final double[] STEEL_DARK = { 0.0D, 84.0D, 16.0D, 92.0D };
    private static final double[] GLASS = { 64.0D, 50.0D, 80.0D, 54.0D };
    private static final double[] CAP = { 96.0D, 48.0D, 112.0D, 56.0D };

    private static final int[][] SIGN = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };

    /** Висота панелі розкіски відносно ширини грані (на фото це плоска щільна решітка). */
    private static final double PANEL_RATIO = 0.38D;
    private static final double PANEL_MIN = 0.75D;
    private static final double PANEL_MAX = 1.7D;
    /** Крок стійок ферми траверси. */
    private static final double ARM_PANEL = 0.65D;

    private int listSteel = -1;
    private int listAtlas = -1;

    public void renderAll() {
        if (listSteel < 0) {
            listSteel = compile(true);
            listAtlas = compile(false);
        }
        Minecraft mc = Minecraft.getMinecraft();
        mc.renderEngine.bindTexture(LATTICE_STEEL);
        GL11.glCallList(listSteel);
        mc.renderEngine.bindTexture(ATLAS);
        GL11.glCallList(listAtlas);
    }

    private int compile(boolean steel) {
        int list = GLAllocation.generateDisplayLists(1);
        GL11.glNewList(list, GL11.GL_COMPILE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        if (steel) buildLattice(t);
        else buildFittings(t);
        t.draw();
        GL11.glEndList();
        return list;
    }

    // ------------------------------------------------------------ допоміжні

    private static void lb(Tessellator t, double x1, double y1, double z1, double x2, double y2, double z2, double th) {
        LepGeo.beam(t, x1, y1, z1, x2, y2, z2, th);
    }

    private static void sb(Tessellator t, double x1, double y1, double z1, double x2, double y2, double z2, double th) {
        LepGeo.beamUV(t, x1, y1, z1, x2, y2, z2, th, STEEL, TEX);
    }

    private static void sd(Tessellator t, double x1, double y1, double z1, double x2, double y2, double z2, double th) {
        LepGeo.beamUV(t, x1, y1, z1, x2, y2, z2, th, STEEL_DARK, TEX);
    }

    private static double[] corner(int k, double y) {
        double hw = Lep330Tall.legHalf(y);
        return new double[] { SIGN[k & 3][0] * hw, y, SIGN[k & 3][1] * hw };
    }

    private static double legThickness(double y) {
        double f = Math.max(0.0D, Math.min(1.0D, y / Lep330Tall.TOP));
        return 0.17D - 0.07D * f;
    }

    /**
     * Рівні поясів стовбура. Між ключовими висотами (низ, нижня траверса, верхня траверса, перекладина, верхівка)
     * панелі рівні, а їх кількість береться з ширини грані, тому вгорі, де вежа вужча, решітка дрібніша.
     */
    static double[] panelLevels() {
        double[] keys = { 0.0D, Lep330Tall.LOWER_Y, Lep330Tall.UPPER_Y, Lep330Tall.BAR_Y, Lep330Tall.TOP };
        List<Double> out = new ArrayList<Double>();
        out.add(0.0D);
        for (int s = 0; s < keys.length - 1; s++) {
            double a = keys[s], b = keys[s + 1];
            double width = 2.0D * Lep330Tall.legHalf((a + b) * 0.5D);
            double step = Math.max(PANEL_MIN, Math.min(PANEL_MAX, PANEL_RATIO * width));
            int n = Math.max(1, (int) Math.round((b - a) / step));
            for (int j = 1; j <= n; j++) {
                out.add(a + (b - a) * j / n);
            }
        }
        double[] r = new double[out.size()];
        for (int i = 0; i < r.length; i++) r[i] = out.get(i);
        return r;
    }

    // ------------------------------------------------------------ каркас

    private void buildLattice(Tessellator t) {
        double[] ys = panelLevels();
        double beamT = 0.055D;
        double diagT = 0.045D;

        // ноги, на кожній панелі свій переріз
        for (int k = 0; k < 4; k++) {
            for (int i = 0; i < ys.length - 1; i++) {
                double[] a = corner(k, ys[i]);
                double[] b = corner(k, ys[i + 1]);
                lb(t, a[0], a[1], a[2], b[0], b[1], b[2], legThickness(ys[i]));
            }
            // фундамент: стійка під землю й бетонна тумба, щоб на схилі опора не висіла
            double[] c0 = corner(k, 0.0D);
            lb(t, c0[0], -Lep330Tall.FOOT_DEPTH, c0[2], c0[0], 0.0D, c0[2], legThickness(0.0D));
            double fh = (Lep330Tall.FOOT_DEPTH + 0.35D) * 0.5D;
            LepGeo.box(t, c0[0], -Lep330Tall.FOOT_DEPTH + fh, c0[2], 0.26D, fh, 0.26D);
        }

        // пояси на кожному рівні
        for (int i = 0; i < ys.length; i++) {
            for (int k = 0; k < 4; k++) {
                double[] a = corner(k, ys[i]);
                double[] b = corner(k + 1, ys[i]);
                lb(t, a[0], a[1], a[2], b[0], b[1], b[2], beamT);
            }
        }

        // повна Х-розкіска кожної панелі кожної грані: діагоналі йдуть туди-сюди зигзагом по всій висоті
        for (int i = 0; i < ys.length - 1; i++) {
            for (int k = 0; k < 4; k++) {
                double[] a0 = corner(k, ys[i]);
                double[] b0 = corner(k + 1, ys[i]);
                double[] a1 = corner(k, ys[i + 1]);
                double[] b1 = corner(k + 1, ys[i + 1]);
                lb(t, a0[0], a0[1], a0[2], b1[0], b1[1], b1[2], diagT);
                lb(t, b0[0], b0[1], b0[2], a1[0], a1[1], a1[2], diagT);
            }
        }

        // горизонтальні діафрагми на рівнях траверс, перекладини, верхівки й основи
        double[] diaphragms = { 0.0D, Lep330Tall.LOWER_Y, Lep330Tall.UPPER_Y, Lep330Tall.BAR_Y, Lep330Tall.TOP };
        for (double y : diaphragms) {
            double[] c0 = corner(0, y), c1 = corner(1, y), c2 = corner(2, y), c3 = corner(3, y);
            lb(t, c0[0], y, c0[2], c2[0], y, c2[2], beamT);
            lb(t, c1[0], y, c1[2], c3[0], y, c3[2], beamT);
        }

        // нижня траверса, верхня траверса й перекладина під грозотроси
        crossArm(t, Lep330Tall.LOWER_Y, Lep330Tall.LOWER_HALF, Lep330Tall.LOWER_HALF, Lep330Tall.LOWER_ROOT_DEPTH,
            Lep330Tall.LOWER_TIP_DEPTH, Lep330Tall.LOWER_ROOT_Z, Lep330Tall.LOWER_TIP_Z, 0.06D, true, true, false);
        crossArm(t, Lep330Tall.UPPER_Y, Lep330Tall.UPPER_HALF, Lep330Tall.UPPER_HALF, Lep330Tall.UPPER_ROOT_DEPTH,
            Lep330Tall.UPPER_TIP_DEPTH, Lep330Tall.UPPER_ROOT_Z, Lep330Tall.UPPER_TIP_Z, 0.05D, true, false, true);
        crossArm(t, Lep330Tall.BAR_Y, Lep330Tall.BAR_HALF, Lep330Tall.BAR_HALF, Lep330Tall.BAR_ROOT_DEPTH,
            Lep330Tall.BAR_TIP_DEPTH, Lep330Tall.BAR_ROOT_Z, Lep330Tall.BAR_TIP_Z, 0.04D, false, false, true);
    }

    /**
     * Дві консолі траверси, продовжені наскрізь через стовбур поясами. leftEye/rightEye: чи є під кінцем вушко
     * під гірлянду (на верхній траверсі гірлянда лише на лівому кінці, праворуч її нема, як на фото).
     * flip: верхній пояс плоский, а похилий (гіпотенуза) дивиться вниз, до землі. baseY тоді це низ ферми НА КІНЦІ,
     * тобто точка підвіски гірлянди/троса лишається там само, де її задає Lep330Tall.
     */
    private void crossArm(Tessellator t, double baseY, double leftLen, double rightLen, double rootDepth, double tipDepth,
                          double rootZ, double tipZ, double bt, boolean leftEye, boolean rightEye, boolean flip) {
        arm(t, -1, baseY, leftLen, rootDepth, tipDepth, rootZ, tipZ, bt, leftEye, flip);
        arm(t, 1, baseY, rightLen, rootDepth, tipDepth, rootZ, tipZ, bt, rightEye, flip);

        // нижній і верхній пояси проходять наскрізь крізь вежу
        double rx = Lep330Tall.legHalf(baseY);
        double rootBot = flip ? baseY - (rootDepth - tipDepth) : baseY;
        double rootTop = flip ? baseY + tipDepth : baseY + rootDepth;
        for (int s = -1; s <= 1; s += 2) {
            lb(t, -rx, rootBot, s * rootZ, rx, rootBot, s * rootZ, bt * 1.25D);
            lb(t, -rx, rootTop, s * rootZ, rx, rootTop, s * rootZ, bt * 1.1D);
        }
        lb(t, -rx, rootTop, -rootZ, rx, rootTop, rootZ, bt * 0.8D);
        lb(t, -rx, rootTop, rootZ, rx, rootTop, -rootZ, bt * 0.8D);
    }

    /**
     * Консоль-ферма: нижній пояс горизонтальний, верхній спускається до кінця (як на фото), між ними стійки й
     * зигзаг розкосів Уоррена на обох бічних площинах, у площині зверху й знизу поперечки з розкосом.
     * flip = true дзеркалить ферму по вертикалі: верхній пояс горизонтальний, нижній піднімається до кінця.
     */
    private void arm(Tessellator t, int sgn, double baseY, double halfLen, double rootDepth, double tipDepth,
                     double rootZ, double tipZ, double bt, boolean eye, boolean flip) {
        double rootX = sgn * Lep330Tall.legHalf(baseY);
        double tipX = sgn * halfLen;
        int n = Math.max(3, (int) Math.round(Math.abs(tipX - rootX) / ARM_PANEL));
        double[] x = new double[n + 1], top = new double[n + 1], bot = new double[n + 1], z = new double[n + 1];
        for (int j = 0; j <= n; j++) {
            double f = (double) j / n;
            x[j] = rootX + (tipX - rootX) * f;
            if (flip) {
                top[j] = baseY + tipDepth;
                bot[j] = baseY - (rootDepth - tipDepth) * (1.0D - f);
            } else {
                top[j] = baseY + rootDepth + (tipDepth - rootDepth) * f;
                bot[j] = baseY;
            }
            z[j] = rootZ + (tipZ - rootZ) * f;
        }

        for (int s = -1; s <= 1; s += 2) {
            for (int j = 0; j <= n; j++) {
                lb(t, x[j], bot[j], s * z[j], x[j], top[j], s * z[j], bt * 0.9D);
                if (j == n) continue;
                lb(t, x[j], bot[j], s * z[j], x[j + 1], bot[j + 1], s * z[j + 1], bt * 1.25D);
                lb(t, x[j], top[j], s * z[j], x[j + 1], top[j + 1], s * z[j + 1], bt * 1.1D);
                if ((j & 1) == 0) {
                    lb(t, x[j], bot[j], s * z[j], x[j + 1], top[j + 1], s * z[j + 1], bt * 0.9D);
                } else {
                    lb(t, x[j], top[j], s * z[j], x[j + 1], bot[j + 1], s * z[j + 1], bt * 0.9D);
                }
            }
        }

        for (int j = 0; j <= n; j++) {
            lb(t, x[j], bot[j], -z[j], x[j], bot[j], z[j], bt);
            lb(t, x[j], top[j], -z[j], x[j], top[j], z[j], bt * 0.9D);
            if (j == n) continue;
            double sg = (j & 1) == 0 ? 1.0D : -1.0D;
            lb(t, x[j], bot[j], -sg * z[j], x[j + 1], bot[j + 1], sg * z[j + 1], bt * 0.8D);
            lb(t, x[j], top[j], -sg * z[j], x[j + 1], top[j + 1], sg * z[j + 1], bt * 0.7D);
        }

        if (eye) {
            lb(t, tipX, bot[n], 0.0D, tipX, bot[n] - Lep330Tall.EYE_DROP, 0.0D, 0.09D);
        }
    }

    // ------------------------------------------------------------ арматура: гірлянди, вилки, підвіски тросів

    private void buildFittings(Tessellator t) {
        stringWithFork(t, -Lep330Tall.LOWER_HALF, Lep330Tall.LOWER_Y);
        stringWithFork(t, Lep330Tall.LOWER_HALF, Lep330Tall.LOWER_Y);
        stringWithFork(t, -Lep330Tall.UPPER_HALF, Lep330Tall.UPPER_Y);

        double[][] g = Lep330Tall.ground();
        for (double[] p : g) {
            groundPendant(t, p[0], Lep330Tall.BAR_Y, p[1]);
        }
    }

    /**
     * Підвісна гірлянда з 11 тарілок (як у проміжної опори 330 кВ) і вилка під пару проводів: коромисло з двома
     * вертикальними лапами, на кінцях яких затискачі. Центр між затискачами дорівнює точці кріплення проводів.
     */
    private void stringWithFork(Tessellator t, double px, double armY) {
        double top = armY - Lep330Tall.EYE_DROP;
        double bottom = top - Lep330Tall.STRING_DROP;

        LepGeo.boxUV(t, px, top - 0.04D, 0.0D, 0.08D, 0.04D, 0.08D, STEEL, TEX);

        double sTop = top - 0.08D;
        double len = sTop - bottom;
        LepGeo.beamUV(t, px, sTop, 0.0D, px, bottom, 0.0D, 0.065D, CAP, TEX);
        int n = Lep330Tall.DISCS;
        for (int k = 0; k < n; k++) {
            double c = 0.14D + k * ((len - 0.28D) / (n - 1));
            LepGeo.boxUV(t, px, sTop - c, 0.0D, 0.15D, 0.03D, 0.15D, GLASS, TEX);
        }
        LepGeo.beamUV(t, px, sTop, 0.0D, px, sTop - 0.11D, 0.0D, 0.13D, CAP, TEX);
        LepGeo.beamUV(t, px, bottom + 0.10D, 0.0D, px, bottom, 0.0D, 0.13D, CAP, TEX);

        // вилка: стебло, коромисло, дві лапи з затискачами
        double wh = Lep330Tall.WIRE_SPACING * 0.5D;
        double mountY = armY - Lep330Tall.MOUNT_DROP;
        double yokeY = bottom - 0.14D;
        sb(t, px, bottom, 0.0D, px, yokeY, 0.0D, 0.07D);
        sb(t, px - wh - 0.05D, yokeY, 0.0D, px + wh + 0.05D, yokeY, 0.0D, 0.075D);
        for (int w = -1; w <= 1; w += 2) {
            double lx = px + w * wh;
            sb(t, lx, yokeY, 0.0D, lx, mountY + 0.07D, 0.0D, 0.06D);
            // косинка між стеблом і лапою, щоб вилка читалась як роздвоєння
            sd(t, px, bottom - 0.03D, 0.0D, lx, yokeY - 0.26D, 0.0D, 0.035D);
            LepGeo.boxUV(t, lx, mountY + 0.04D, 0.0D, 0.05D, 0.06D, 0.06D, CAP, TEX);
        }
    }

    /** Підвіска грозотроса під кінцем перекладини (як гачок із ковпаком на проміжній 330 кВ). */
    private void groundPendant(Tessellator t, double px, double barY, double gY) {
        sb(t, px, barY, 0.0D, px, gY + 0.16D, 0.0D, 0.045D);
        LepGeo.boxUV(t, px, gY + 0.13D, 0.0D, 0.07D, 0.03D, 0.07D, CAP, TEX);
        LepGeo.boxUV(t, px, gY + 0.07D, 0.0D, 0.16D, 0.035D, 0.16D, GLASS, TEX);
        LepGeo.boxUV(t, px, gY + 0.02D, 0.0D, 0.045D, 0.03D, 0.045D, CAP, TEX);
    }
}
