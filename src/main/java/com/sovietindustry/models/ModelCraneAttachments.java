package com.sovietindustry.models;

import java.awt.image.BufferedImage;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;

/**
 * Насадки портового крана:
 *  - двостулковий грейфер (clamshell grab bucket): дві напівциліндричні стулки на шарнірі під траверсою;
 *  - багатопелюсткова клешня (orange peel grapple): 6 вигнутих пелюсток на шарнірах корпусу з гідроциліндрами.
 * Анімація (плавне відкриття/закриття) збережена.
 */
@SideOnly(Side.CLIENT)
public class ModelCraneAttachments {

    private static final int CLAW_PETALS = 5;
    private static final int PETAL_SEGS = 10;
    private static final int SHELL_SEGS = 10;
    private static final int SHELL_STRIPS = 12;

    /** Розміри ковша (збільшені). Висота ковша = 2 * BUCKET_R. */
    public static final double BUCKET_RX = 1.35D;  // півширина стулки
    public static final double BUCKET_RY = 0.75D;  // півглибина стулки (висота ковша = 2*RY)
    public static final double BUCKET_R = BUCKET_RY;
    public static final double BUCKET_W = 2.50D;
    public static final double BUCKET_FRAME_H = 1.90D; // висота А-рами над шарніром
    /** Поворот ковша навколо вертикалі: 90 = довга сторона вздовж стріли крана, 0 = впоперек. */
    public static final float BUCKET_YAW = 90.0F;
    /** Поворот клешні навколо вертикалі відносно вантажу, градуси. Змініть на 0/45/90, якщо треба інакше. */
    public static final float CLAW_YAW = 90.0F;

    private static ResourceLocation metalTexture;
    private float bucketOpenAmt = 1.0F; // 1.0 = відкритий, 0.0 = закритий
    private float clawOpenAmt = 1.0F;   // 1.0 = розкрита, 0.0 = зімкнута
    private long lastUpdateMs = 0L;
    private boolean lightingWas;

    // ------------------------------------------------------------------ анімація

    private float stepSmooth(float current, float target, float dtSec) {
        float speed = 5.5F;
        float diff = target - current;
        float maxStep = speed * dtSec;
        if (Math.abs(diff) <= maxStep) return target;
        return current + Math.signum(diff) * maxStep;
    }

    private float deltaSeconds() {
        long now = System.nanoTime() / 1000000L;
        if (lastUpdateMs == 0L) lastUpdateMs = now;
        float dt = (now - lastUpdateMs) / 1000.0F;
        lastUpdateMs = now;
        if (dt < 0.001F) dt = 0.001F;
        if (dt > 0.1F) dt = 0.1F;
        return dt;
    }

    private static float smooth(float x) {
        return x * x * (3.0F - 2.0F * x);
    }

    // ------------------------------------------------------------------ текстура

    private void ensureMetalTexture() {
        if (metalTexture != null) return;
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int hash = ((x * 374761393 + y * 668265263) ^ (x * y * 13));
                hash = (hash ^ (hash >> 13)) * 1274126177;
                int n = (hash >>> 24) & 0xFF;

                int shade = 238 + ((n & 31) - 15);
                if (x == 0 || y == 0 || x == 31 || y == 31) {
                    shade -= 24;
                }
                if ((x % 8 == 1 || x % 8 == 6) && (y % 8 == 1 || y % 8 == 6)) {
                    shade += 14;
                }
                if (n > 246) {
                    shade -= 35;
                }
                shade = Math.max(150, Math.min(255, shade));
                int argb = (0xFF << 24) | (shade << 16) | (shade << 8) | shade;
                img.setRGB(x, y, argb);
            }
        }
        DynamicTexture dyn = new DynamicTexture(img);
        metalTexture = Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("sovietindustry_crane_metal", dyn);
    }

    private void bindMetal() {
        ensureMetalTexture();
        Minecraft.getMinecraft().getTextureManager().bindTexture(metalTexture);
    }

    private void begin() {
        GL11.glPushMatrix();
        lightingWas = GL11.glIsEnabled(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_LIGHTING); // яскравість граней задаємо самі (у drawBox/drawPrism)
        GL11.glDisable(GL11.GL_CULL_FACE);
        bindMetal();
    }

    private void end() {
        GL11.glEnable(GL11.GL_CULL_FACE);
        if (lightingWas) GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }

    // ------------------------------------------------------------------ ГРЕЙФЕРНИЙ КІВШ (жовтий, широкі неглибокі стулки + висока А-рама)

    public void renderBucket(boolean closed, float partialTicks) {
        renderBucket(closed, closed, partialTicks);
    }

    /**
     * @param closed стулки зімкнуті
     * @param loaded у ковші є вантаж (стулки лишають невелику щілину)
     */
    public void renderBucket(boolean closed, boolean loaded, float partialTicks) {
        float dt = deltaSeconds();
        float targetOpen = !closed ? 1.0F : (loaded ? 0.20F : 0.0F);
        bucketOpenAmt = stepSmooth(bucketOpenAmt, targetOpen, dt);

        float t = smooth(bucketOpenAmt);
        float ang = 1.0F + t * 38.0F; // кут повороту стулки навколо верхнього шарніра

        final double RX = BUCKET_RX;  // півширина стулки (вздовж розкриття)
        final double RY = BUCKET_RY;  // півглибина (висота ковша = 2*RY)
        final double W = BUCKET_W;    // ширина ковша (вздовж осі шарніра)
        final double HF = BUCKET_FRAME_H; // висота рами над шарніром
        final double hz = W / 2 + 0.05D;

        begin();
        // Ківш повернутий так, що його довга сторона йде вздовж стріли крана
        GL11.glRotatef(BUCKET_YAW, 0.0F, 1.0F, 0.0F);

        final float[] HD = { 0.12F, 0.12F, 0.14F };
        // Голова: верхня жовта балка, чорний корпус блоків, провушина
        drawBox(-0.45D, HF - 0.28D, -hz - 0.06D, 0.45D, HF, hz + 0.06D, 0.95F, 0.74F, 0.05F);
        drawBox(-0.32D, HF, -0.50D, 0.32D, HF + 0.38D, 0.50D, HD[0], HD[1], HD[2]);
        drawBox(-0.18D, HF + 0.38D, -0.18D, 0.18D, HF + 0.62D, 0.18D, HD[0], HD[1], HD[2]);
        drawBox(-0.06D, HF + 0.62D, -0.06D, 0.06D, HF + 0.84D, 0.06D, 0.08F, 0.08F, 0.10F);
        // Центральна чорна стійка до осі шарніра та сама вісь
        drawBox(-0.16D, 0.0D, -0.45D, 0.16D, HF - 0.28D, 0.45D, HD[0], HD[1], HD[2]);
        drawBox(-0.11D, -0.11D, -hz, 0.11D, 0.11D, hz, 0.08F, 0.08F, 0.10F);

        for (int side = -1; side <= 1; side += 2) {
            drawShell(side, RX, RY, W, ang);

            // Точка кріплення стійки на зовнішній частині стулки
            double th = Math.toRadians(side * ang);
            double a = Math.toRadians(72.0D);
            double lx = side * (RX + 0.08D) * Math.sin(a);
            double ly = -RY + (RY + 0.08D) * Math.cos(a);
            double px = lx * Math.cos(th) - ly * Math.sin(th);
            double py = lx * Math.sin(th) + ly * Math.cos(th);
            double ax = side * 0.45D, ay = HF - 0.14D;

            // Довгі жовті стійки А-рами з поперечними щаблями
            double zz = W / 2 + 0.08D;
            for (int zs = -1; zs <= 1; zs += 2) {
                drawLinkC(ax, ay, px, py, zs * zz, 0.07D, 0.07D, 0.98F, 0.78F, 0.06F);
                drawBox(px - 0.13D, py - 0.13D, zs * zz - 0.08D, px + 0.13D, py + 0.13D, zs * zz + 0.08D, 0.12F, 0.12F, 0.14F);
            }
            for (int k = 1; k <= 3; k++) {
                double f = k * 0.25D;
                double rx = ax + (px - ax) * f, ry = ay + (py - ay) * f;
                drawBox(rx - 0.04D, ry - 0.04D, -zz, rx + 0.04D, ry + 0.04D, zz, 0.90F, 0.68F, 0.05F);
            }
        }

        end();
    }

    private void drawShell(int s, double RX, double RY, double W, float ang) {
        GL11.glPushMatrix();
        GL11.glRotatef(s * ang, 0.0F, 0.0F, 1.0F);

        // Корпус стулки — жовтий
        drawArc(s, RX, RY, 0.07D, 0.0D, W, 0.98F, 0.78F, 0.06F);

        // Ребра: центральна чорна смуга + жовті бічні
        drawArc(s, RX + 0.06D, RY + 0.06D, 0.06D, 0.0D, 0.28D, 0.10F, 0.10F, 0.12F);
        for (int k = -2; k <= 2; k += 4) {
            drawArc(s, RX + 0.05D, RY + 0.05D, 0.05D, k * 0.50D, 0.10D, 0.88F, 0.66F, 0.04F);
        }

        // Плоскі торцеві щоки (півеліпс, набраний смугами)
        double h = (2.0D * RY) / SHELL_STRIPS;
        for (int k = 0; k < SHELL_STRIPS; k++) {
            double yc = -(k + 0.5D) * h;
            double q = (yc + RY) / RY;
            double xe = RX * Math.sqrt(Math.max(0.0D, 1.0D - q * q)) + 0.02D;
            double x1 = s > 0 ? 0.0D : -xe;
            double x2 = s > 0 ? xe : 0.0D;
            drawBox(x1, yc - h * 0.5D, W / 2 - 0.07D, x2, yc + h * 0.5D, W / 2, 0.90F, 0.68F, 0.05F);
            drawBox(x1, yc - h * 0.5D, -W / 2, x2, yc + h * 0.5D, -W / 2 + 0.07D, 0.90F, 0.68F, 0.05F);
        }

        // Темна ріжуча кромка та зубці
        double yb = -2.0D * RY;
        drawBox(-0.10D, yb - 0.05D, -W / 2 - 0.03D, 0.10D, yb + 0.09D, W / 2 + 0.03D, 0.12F, 0.12F, 0.14F);
        if (s > 0) {
            for (int k = -5; k <= 4; k++) {
                double tz = (k + 0.5D) * 0.25D;
                drawBox(-0.045D, yb - 0.22D, tz - 0.055D, 0.045D, yb - 0.04D, tz + 0.055D, 0.08F, 0.08F, 0.10F);
            }
        } else {
            for (int k = -4; k <= 4; k++) {
                double tz = k * 0.25D;
                drawBox(-0.045D, yb - 0.22D, tz - 0.055D, 0.045D, yb - 0.04D, tz + 0.055D, 0.08F, 0.08F, 0.10F);
            }
        }

        GL11.glPopMatrix();
    }

    /** Півеліпс: центр (0,-ry), півосі rx/ry, від верху (0,0) до низу (0,-2*ry). */
    private static void drawArc(int s, double rx, double ry, double th, double zc, double width,
                                float r, float g, float b) {
        double da = Math.PI / SHELL_SEGS;
        for (int i = 0; i < SHELL_SEGS; i++) {
            double a = (i + 0.5D) * da;
            double px = s * rx * Math.sin(a);
            double py = -ry + ry * Math.cos(a);
            double seg = Math.sqrt(rx * rx * Math.cos(a) * Math.cos(a) + ry * ry * Math.sin(a) * Math.sin(a));
            double len = seg * da * 1.10D + 0.01D;
            float deg = (float) Math.toDegrees(Math.atan2(s * rx * Math.cos(a), ry * Math.sin(a)));
            GL11.glPushMatrix();
            GL11.glTranslated(px, py, zc);
            GL11.glRotatef(deg, 0.0F, 0.0F, 1.0F);
            drawBox(-th / 2, -len / 2, -width / 2, th / 2, len / 2, width / 2, r, g, b);
            GL11.glPopMatrix();
        }
    }

    // ------------------------------------------------------------------ КЛЕШНЯ (5 помаранчевих пелюсток)

    public void renderClaw(boolean closed, float partialTicks) {
        renderClaw(closed, closed, partialTicks);
    }

    /**
     * @param closed пелюстки зімкнуті
     * @param loaded щось затиснуто (пелюстки обхоплюють вантаж, а не змикаються повністю)
     */
    public void renderClaw(boolean closed, boolean loaded, float partialTicks) {
        float dt = deltaSeconds();
        float targetOpen = !closed ? 1.0F : (loaded ? 0.57F : 0.0F);
        clawOpenAmt = stepSmooth(clawOpenAmt, targetOpen, dt);

        float t = smooth(clawOpenAmt);
        float theta = -3.0F + t * 56.0F; // нахил пелюстки навколо шарніра (+ = назовні)

        final double rh = 0.36D;   // радіус шарнірів
        final double yh = -0.10D;  // висота шарнірів
        final double Rc = 1.65D;   // радіус вигину пелюстки
        final double betaMax = Math.toRadians(62.0D);
        final double dBeta = betaMax / PETAL_SEGS;
        double thr = Math.toRadians(theta);

        begin();
        GL11.glRotatef(CLAW_YAW, 0.0F, 1.0F, 0.0F);

        // Вертлюг, провушина і чорний корпус (п'ятигранний)
        drawBox(-0.05D, 0.58D, -0.05D, 0.05D, 0.80D, 0.05D, 0.10F, 0.10F, 0.12F);
        drawBox(-0.15D, 0.40D, -0.15D, 0.15D, 0.58D, 0.15D, 0.16F, 0.16F, 0.18F);
        drawPrism(5, 0.18D, 0.30D, 0.42D, 0.14F, 0.14F, 0.16F);
        drawPrism(5, 0.30D, 0.05D, 0.32D, 0.18F, 0.18F, 0.20F);
        drawPrism(5, 0.40D, -0.15D, 0.08D, 0.12F, 0.12F, 0.14F);

        for (int i = 0; i < CLAW_PETALS; i++) {
            float yaw = i * (360.0F / CLAW_PETALS);

            GL11.glPushMatrix();
            GL11.glRotatef(yaw, 0.0F, 1.0F, 0.0F);

            // Вушко шарніра і коротке плече вгору до корпусу
            drawBox(rh - 0.07D, yh - 0.08D, -0.14D, rh + 0.07D, yh + 0.08D, 0.14D, 0.12F, 0.12F, 0.14F);
            drawBox(rh - 0.09D, yh + 0.05D, -0.09D, rh + 0.03D, yh + 0.32D, 0.09D, 0.20F, 0.20F, 0.23F);

            // Гідроциліндр: від корпусу до зовнішньої сторони пелюстки
            double px = rh + 0.07D * Math.cos(thr) + 0.34D * Math.sin(thr);
            double py = yh + 0.07D * Math.sin(thr) - 0.34D * Math.cos(thr);
            drawLink(0.32D, 0.22D, px, py, 0.0D, 0.05D, 0.03D);

            // Пелюстка — широка вигнута лопать, що звужується до заокругленого кінця
            GL11.glTranslated(rh, yh, 0.0D);
            GL11.glRotatef(theta, 0.0F, 0.0F, 1.0F);

            for (int j = 0; j < PETAL_SEGS; j++) {
                double beta = (j + 0.5D) * dBeta;
                double cx = -Rc + Rc * Math.cos(beta);
                double cy = -Rc * Math.sin(beta);
                double len = Rc * dBeta * 1.12D;
                double frac = (j + 0.5D) / PETAL_SEGS;
                double w = 0.52D * (1.0D - 0.62D * frac);
                boolean tip = j >= PETAL_SEGS - 2;
                float shade = 1.0F - 0.12F * (float) frac;

                GL11.glPushMatrix();
                GL11.glTranslated(cx, cy, 0.0D);
                GL11.glRotatef((float) -Math.toDegrees(beta), 0.0F, 0.0F, 1.0F);
                if (tip) {
                    drawBox(-0.04D, -len / 2, -w / 2, 0.04D, len / 2, w / 2, 0.70F, 0.30F, 0.04F);
                } else {
                    drawBox(-0.04D, -len / 2, -w / 2, 0.04D, len / 2, w / 2, 1.00F * shade, 0.50F * shade, 0.05F * shade);
                    // ребро жорсткості на зовнішньому боці
                    drawBox(0.04D, -len / 2, -0.04D, 0.09D, len / 2, 0.04D, 0.72F, 0.34F, 0.05F);
                }
                GL11.glPopMatrix();
            }

            GL11.glPopMatrix();
        }

        end();
    }

    /** Тяга між двома точками в площині XY із власним кольором. */
    private static void drawLinkC(double ax, double ay, double px, double py, double z, double w1, double w2,
                                  float r, float g, float b) {
        double dx = px - ax;
        double dy = py - ay;
        double d = Math.sqrt(dx * dx + dy * dy);
        if (d < 1.0E-4D) return;
        float phi = (float) Math.toDegrees(Math.atan2(-dx, dy));
        GL11.glPushMatrix();
        GL11.glTranslated(ax, ay, z);
        GL11.glRotatef(phi, 0.0F, 0.0F, 1.0F);
        drawBox(-w1, 0.0D, -w2, w1, d, w2, r, g, b);
        GL11.glPopMatrix();
    }

    // ------------------------------------------------------------------ примітиви

    /** Тяга/гідроциліндр між двома точками в площині XY (z — зсув по глибині). */
    private static void drawLink(double ax, double ay, double px, double py, double z, double w1, double w2) {
        double dx = px - ax;
        double dy = py - ay;
        double d = Math.sqrt(dx * dx + dy * dy);
        if (d < 1.0E-4D) return;
        float phi = (float) Math.toDegrees(Math.atan2(-dx, dy));
        GL11.glPushMatrix();
        GL11.glTranslated(ax, ay, z);
        GL11.glRotatef(phi, 0.0F, 0.0F, 1.0F);
        drawBox(-w1, 0.0D, -w1, w1, d * 0.5D, w1, 0.24F, 0.25F, 0.29F);
        drawBox(-w2, d * 0.5D - 0.01D, -w2, w2, d, w2, 0.55F, 0.57F, 0.62F);
        GL11.glPopMatrix();
    }

    /** Правильна n-кутна призма навколо осі Y. */
    private static void drawPrism(int n, double radius, double y1, double y2, float r, float g, float b) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double off = Math.PI / n;
        for (int i = 0; i < n; i++) {
            double a0 = off + 2.0D * Math.PI * i / n;
            double a1 = off + 2.0D * Math.PI * (i + 1) / n;
            double x0 = Math.cos(a0) * radius, z0 = Math.sin(a0) * radius;
            double x1 = Math.cos(a1) * radius, z1 = Math.sin(a1) * radius;
            float k = 0.70F + 0.15F * (float) Math.cos((a0 + a1) * 0.5D);

            t.setColorOpaque_F(r * k, g * k, b * k);
            t.addVertexWithUV(x0, y1, z0, 0.0D, 0.0D);
            t.addVertexWithUV(x0, y2, z0, 0.0D, 1.0D);
            t.addVertexWithUV(x1, y2, z1, 1.0D, 1.0D);
            t.addVertexWithUV(x1, y1, z1, 1.0D, 0.0D);

            t.setColorOpaque_F(r, g, b);
            t.addVertexWithUV(0.0D, y2, 0.0D, 0.5D, 0.5D);
            t.addVertexWithUV(x1, y2, z1, 1.0D, 1.0D);
            t.addVertexWithUV(x0, y2, z0, 0.0D, 1.0D);
            t.addVertexWithUV(x0, y2, z0, 0.0D, 1.0D);

            t.setColorOpaque_F(r * 0.5F, g * 0.5F, b * 0.5F);
            t.addVertexWithUV(0.0D, y1, 0.0D, 0.5D, 0.5D);
            t.addVertexWithUV(x0, y1, z0, 0.0D, 1.0D);
            t.addVertexWithUV(x1, y1, z1, 1.0D, 1.0D);
            t.addVertexWithUV(x1, y1, z1, 1.0D, 1.0D);
        }
        t.draw();
    }

    /** Паралелепіпед із різною яскравістю граней (щоб форма читалась без освітлення). */
    private static void drawBox(double x1, double y1, double z1, double x2, double y2, double z2,
                                float r, float g, float b) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        // Bottom
        t.setColorOpaque_F(r * 0.50F, g * 0.50F, b * 0.50F);
        t.addVertexWithUV(x1, y1, z1, 0.0D, 0.0D);
        t.addVertexWithUV(x2, y1, z1, 1.0D, 0.0D);
        t.addVertexWithUV(x2, y1, z2, 1.0D, 1.0D);
        t.addVertexWithUV(x1, y1, z2, 0.0D, 1.0D);

        // Top
        t.setColorOpaque_F(r, g, b);
        t.addVertexWithUV(x1, y2, z2, 0.0D, 0.0D);
        t.addVertexWithUV(x2, y2, z2, 1.0D, 0.0D);
        t.addVertexWithUV(x2, y2, z1, 1.0D, 1.0D);
        t.addVertexWithUV(x1, y2, z1, 0.0D, 1.0D);

        // Front (z1)
        t.setColorOpaque_F(r * 0.80F, g * 0.80F, b * 0.80F);
        t.addVertexWithUV(x1, y1, z1, 0.0D, 0.0D);
        t.addVertexWithUV(x1, y2, z1, 0.0D, 1.0D);
        t.addVertexWithUV(x2, y2, z1, 1.0D, 1.0D);
        t.addVertexWithUV(x2, y1, z1, 1.0D, 0.0D);

        // Back (z2)
        t.setColorOpaque_F(r * 0.84F, g * 0.84F, b * 0.84F);
        t.addVertexWithUV(x2, y1, z2, 0.0D, 0.0D);
        t.addVertexWithUV(x2, y2, z2, 0.0D, 1.0D);
        t.addVertexWithUV(x1, y2, z2, 1.0D, 1.0D);
        t.addVertexWithUV(x1, y1, z2, 1.0D, 0.0D);

        // Left (x1)
        t.setColorOpaque_F(r * 0.66F, g * 0.66F, b * 0.66F);
        t.addVertexWithUV(x1, y1, z2, 0.0D, 0.0D);
        t.addVertexWithUV(x1, y2, z2, 0.0D, 1.0D);
        t.addVertexWithUV(x1, y2, z1, 1.0D, 1.0D);
        t.addVertexWithUV(x1, y1, z1, 1.0D, 0.0D);

        // Right (x2)
        t.setColorOpaque_F(r * 0.72F, g * 0.72F, b * 0.72F);
        t.addVertexWithUV(x2, y1, z1, 0.0D, 0.0D);
        t.addVertexWithUV(x2, y2, z1, 0.0D, 1.0D);
        t.addVertexWithUV(x2, y2, z2, 1.0D, 1.0D);
        t.addVertexWithUV(x2, y1, z2, 1.0D, 0.0D);

        t.draw();
    }
}
