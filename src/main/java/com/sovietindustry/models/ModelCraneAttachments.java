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

    private static final int CLAW_PETALS = 6;
    private static final int PETAL_SEGS = 8;
    private static final int SHELL_SEGS = 10;
    private static final int SHELL_STRIPS = 12;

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

    // ------------------------------------------------------------------ ГРЕЙФЕРНИЙ КІВШ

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
        float ang = 1.0F + t * 42.0F; // кут повороту стулки навколо верхнього шарніра

        final double R = 0.60D;  // радіус стулки (висота ковша = 2R)
        final double W = 1.50D;  // ширина ковша по Z

        begin();

        // Траверса (голова) з провушиною
        drawBox(-0.14D, 0.06D, -0.42D, 0.14D, 0.34D, 0.42D, 0.26F, 0.27F, 0.30F);
        drawBox(-0.10D, 0.34D, -0.12D, 0.10D, 0.48D, 0.12D, 0.30F, 0.31F, 0.35F);
        drawBox(-0.045D, 0.48D, -0.045D, 0.045D, 0.62D, 0.045D, 0.20F, 0.21F, 0.24F);
        // Вісь шарніра стулок
        drawBox(-0.07D, -0.07D, -W / 2 - 0.04D, 0.07D, 0.07D, W / 2 + 0.04D, 0.20F, 0.21F, 0.24F);

        for (int side = -1; side <= 1; side += 2) {
            drawShell(side, R, W, ang);

            // Телескопічні тяги від траверси до стулки
            double th = Math.toRadians(side * ang);
            double rp = R + 0.05D;
            double a = Math.toRadians(50.0D);
            double lx = side * rp * Math.sin(a);
            double ly = -R + rp * Math.cos(a);
            double px = lx * Math.cos(th) - ly * Math.sin(th);
            double py = lx * Math.sin(th) + ly * Math.cos(th);
            for (int zs = -1; zs <= 1; zs += 2) {
                drawLink(side * 0.14D, 0.22D, px, py, zs * 0.30D, 0.05D, 0.03D);
            }
        }

        end();
    }

    private void drawShell(int s, double R, double W, float ang) {
        GL11.glPushMatrix();
        GL11.glRotatef(s * ang, 0.0F, 0.0F, 1.0F);

        // Корпус стулки (дуга 180° від верхнього шарніра до нижньої кромки)
        drawArc(s, R, R, 0.05D, 0.0D, W, 0.95F, 0.68F, 0.10F);

        // Ребра жорсткості зовні
        for (int k = -1; k <= 1; k++) {
            drawArc(s, R, R + 0.045D, 0.04D, k * 0.50D, 0.08D, 0.22F, 0.23F, 0.26F);
        }

        // Торцеві щоки (півдиски, набрані смугами)
        double h = (2.0D * R) / SHELL_STRIPS;
        for (int k = 0; k < SHELL_STRIPS; k++) {
            double yc = -(k + 0.5D) * h;
            double q = yc + R;
            double xe = Math.sqrt(Math.max(0.0D, R * R - q * q)) + 0.02D;
            double x1 = s > 0 ? 0.0D : -xe;
            double x2 = s > 0 ? xe : 0.0D;
            drawBox(x1, yc - h * 0.5D, W / 2 - 0.05D, x2, yc + h * 0.5D, W / 2, 0.82F, 0.57F, 0.08F);
            drawBox(x1, yc - h * 0.5D, -W / 2, x2, yc + h * 0.5D, -W / 2 + 0.05D, 0.82F, 0.57F, 0.08F);
        }

        // Ріжуча кромка та зубці
        double yb = -2.0D * R;
        drawBox(-0.06D, yb - 0.04D, -W / 2 - 0.02D, 0.06D, yb + 0.06D, W / 2 + 0.02D, 0.20F, 0.21F, 0.24F);
        if (s > 0) {
            for (int k = -3; k <= 2; k++) {
                double tz = (k + 0.5D) * 0.25D;
                drawBox(-0.03D, yb - 0.17D, tz - 0.045D, 0.03D, yb - 0.03D, tz + 0.045D, 0.15F, 0.16F, 0.19F);
            }
        } else {
            for (int k = -2; k <= 2; k++) {
                double tz = k * 0.25D;
                drawBox(-0.03D, yb - 0.17D, tz - 0.045D, 0.03D, yb - 0.03D, tz + 0.045D, 0.15F, 0.16F, 0.19F);
            }
        }

        GL11.glPopMatrix();
    }

    /** Дуга-півколо: центр кола (0,-R0), радіус rad, від верху (0,0) до низу (0,-2*R0). */
    private static void drawArc(int s, double R0, double rad, double th, double zc, double width,
                                float r, float g, float b) {
        double da = Math.PI / SHELL_SEGS;
        double len = 2.0D * rad * Math.sin(da * 0.5D) * 1.10D + 0.01D;
        for (int i = 0; i < SHELL_SEGS; i++) {
            double a = (i + 0.5D) * da;
            double px = s * rad * Math.sin(a);
            double py = -R0 + rad * Math.cos(a);
            float deg = (float) Math.toDegrees(Math.atan2(s * Math.cos(a), Math.sin(a)));
            GL11.glPushMatrix();
            GL11.glTranslated(px, py, zc);
            GL11.glRotatef(deg, 0.0F, 0.0F, 1.0F);
            drawBox(-th / 2, -len / 2, -width / 2, th / 2, len / 2, width / 2, r, g, b);
            GL11.glPopMatrix();
        }
    }

    // ------------------------------------------------------------------ КЛЕШНЯ (orange peel)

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

        final double rh = 0.30D;   // радіус шарнірів
        final double yh = -0.05D;  // висота шарнірів
        final double Rc = 1.30D;   // радіус вигину пелюстки
        final double betaMax = Math.toRadians(40.0D);
        final double dBeta = betaMax / PETAL_SEGS;
        double thr = Math.toRadians(theta);

        begin();

        // Вертлюг і провушина
        drawBox(-0.05D, 0.42D, -0.05D, 0.05D, 0.62D, 0.05D, 0.20F, 0.21F, 0.24F);
        drawBox(-0.14D, 0.30D, -0.14D, 0.14D, 0.42D, 0.14D, 0.28F, 0.30F, 0.34F);
        // Корпус (шестигранник) та нижнє кільце шарнірів
        drawPrism(6, 0.30D, 0.0D, 0.30D, 0.92F, 0.42F, 0.08F);
        drawPrism(6, 0.34D, -0.12D, 0.0D, 0.22F, 0.23F, 0.26F);

        for (int i = 0; i < CLAW_PETALS; i++) {
            float yaw = i * (360.0F / CLAW_PETALS);

            GL11.glPushMatrix();
            GL11.glRotatef(yaw, 0.0F, 1.0F, 0.0F);

            // Вушко шарніра
            drawBox(rh - 0.06D, yh - 0.07D, -0.13D, rh + 0.06D, yh + 0.07D, 0.13D, 0.18F, 0.19F, 0.22F);

            // Гідроциліндр: від корпусу до зовнішньої сторони пелюстки
            double px = rh + 0.06D * Math.cos(thr) + 0.30D * Math.sin(thr);
            double py = yh + 0.06D * Math.sin(thr) - 0.30D * Math.cos(thr);
            drawLink(0.27D, 0.20D, px, py, 0.0D, 0.045D, 0.028D);

            // Пелюстка
            GL11.glTranslated(rh, yh, 0.0D);
            GL11.glRotatef(theta, 0.0F, 0.0F, 1.0F);

            for (int j = 0; j < PETAL_SEGS; j++) {
                double beta = (j + 0.5D) * dBeta;
                double cx = -Rc + Rc * Math.cos(beta);
                double cy = -Rc * Math.sin(beta);
                double len = Rc * dBeta * 1.12D;
                double frac = (j + 0.5D) / PETAL_SEGS;
                double w = 0.34D * (1.0D - 0.85D * frac);
                boolean tip = j >= PETAL_SEGS - 2;

                GL11.glPushMatrix();
                GL11.glTranslated(cx, cy, 0.0D);
                GL11.glRotatef((float) -Math.toDegrees(beta), 0.0F, 0.0F, 1.0F);
                if (tip) {
                    drawBox(-0.026D, -len / 2, -w / 2, 0.026D, len / 2, w / 2, 0.20F, 0.21F, 0.24F);
                } else {
                    drawBox(-0.025D, -len / 2, -w / 2, 0.025D, len / 2, w / 2, 0.94F, 0.44F, 0.08F);
                    // центральне ребро на зовнішній стороні
                    drawBox(0.025D, -len / 2, -0.03D, 0.07D, len / 2, 0.03D, 0.30F, 0.31F, 0.35F);
                }
                GL11.glPopMatrix();
            }

            GL11.glPopMatrix();
        }

        end();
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
