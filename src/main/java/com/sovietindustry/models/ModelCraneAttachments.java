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
 * Моделі змінних насадок портового крана з кастомною металевою текстурою та плавною анімацією.
 */
@SideOnly(Side.CLIENT)
public class ModelCraneAttachments {

    private static final int CLAW_PETALS = 6;

    private static ResourceLocation metalTexture;
    private float bucketOpenAmt = 1.0F; // 1.0 = відкритий, 0.0 = закритий
    private float clawOpenAmt = 1.0F;   // 1.0 = розкрита, 0.0 = зімкнута
    private long lastUpdateMs = 0L;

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

    private void ensureMetalTexture() {
        if (metalTexture != null) return;
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                // Псевдошум + легка патина/потертості по краях та заклепки на сітці 8x8
                int hash = ((x * 374761393 + y * 668265263) ^ (x * y * 13));
                hash = (hash ^ (hash >> 13)) * 1274126177;
                int n = (hash >>> 24) & 0xFF;

                int shade = 225 + ((n & 31) - 15);
                if (x == 0 || y == 0 || x == 31 || y == 31) {
                    shade -= 24;
                }
                if ((x % 8 == 1 || x % 8 == 6) && (y % 8 == 1 || y % 8 == 6)) {
                    shade += 18;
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

    public void renderBucket(boolean closed, float partialTicks) {
        float dt = deltaSeconds();
        float targetOpen = closed ? 0.0F : 1.0F;
        bucketOpenAmt = stepSmooth(bucketOpenAmt, targetOpen, dt);

        // Плавна крива (ease-in-out)
        float t = bucketOpenAmt * bucketOpenAmt * (3.0F - 2.0F * bucketOpenAmt);
        float jawAngle = 8.0F + t * 28.0F;
        float linkAngle = -10.0F + t * 22.0F;

        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_CULL_FACE);
        bindMetal();

        // Верхній підвіс і траверса
        drawBox(-0.07D, 0.38D, -0.07D, 0.07D, 0.52D, 0.07D, 0.22F, 0.23F, 0.26F);
        drawBox(-0.22D, 0.22D, -0.18D, 0.22D, 0.38D, 0.18D, 0.28F, 0.30F, 0.34F);
        drawBox(-0.14D, 0.12D, -0.14D, 0.14D, 0.22D, 0.14D, 0.24F, 0.25F, 0.28F);

        for (int side = -1; side <= 1; side += 2) {
            float fs = (float) side;
            double ds = side;

            // Тяга від верхньої траверси до щелепи
            for (int zSide = -1; zSide <= 1; zSide += 2) {
                GL11.glPushMatrix();
                GL11.glTranslated(ds * 0.16D, 0.28D, zSide * 0.24D);
                GL11.glRotatef(fs * linkAngle, 0.0F, 0.0F, 1.0F);
                drawBox(-0.035D, -0.30D, -0.035D, 0.035D, 0.02D, 0.035D, 0.22F, 0.24F, 0.27F);
                GL11.glPopMatrix();
            }

            // Щелепа ковша
            GL11.glPushMatrix();
            GL11.glTranslated(ds * 0.14D, 0.14D, 0.0D);
            GL11.glRotatef(fs * jawAngle, 0.0F, 0.0F, 1.0F);

            // Спинка щелепи
            drawBox(-0.045D, -0.42D, -0.46D, 0.045D, 0.0D, 0.46D, 0.92F, 0.60F, 0.10F);
            // Нижній згин щелепи
            drawBox(ds > 0 ? -0.42D : -0.045D, -0.72D, -0.46D,
                ds > 0 ? 0.045D : 0.42D, -0.40D, 0.46D, 0.84F, 0.52F, 0.08F);

            // Бокові щоки
            for (int zSide = -1; zSide <= 1; zSide += 2) {
                double z0 = zSide > 0 ? 0.41D : -0.46D;
                double z1 = zSide > 0 ? 0.46D : -0.41D;
                drawBox(ds > 0 ? -0.38D : -0.04D, -0.68D, z0,
                    ds > 0 ? 0.04D : 0.38D, -0.04D, z1, 0.76F, 0.46F, 0.07F);
            }

            // Ребро жорсткості по центру спинки
            drawBox(ds > 0 ? 0.035D : -0.085D, -0.52D, -0.04D,
                ds > 0 ? 0.085D : -0.035D, -0.05D, 0.04D, 0.98F, 0.70F, 0.14F);

            // Різальна кромка та зубці
            double lipX = ds > 0 ? -0.42D : 0.42D;
            drawBox(lipX - 0.05D, -0.78D, -0.47D, lipX + 0.05D, -0.70D, 0.47D, 0.22F, 0.23F, 0.26F);
            for (int tooth = -2; tooth <= 2; tooth++) {
                double tz = tooth * 0.19D;
                GL11.glPushMatrix();
                GL11.glTranslated(lipX + ds * -0.03D, -0.77D, tz);
                GL11.glRotatef(fs * 26.0F, 0.0F, 0.0F, 1.0F);
                drawBox(-0.035D, -0.13D, -0.035D, 0.035D, 0.01D, 0.035D, 0.17F, 0.18F, 0.21F);
                GL11.glPopMatrix();
            }

            GL11.glPopMatrix();
        }

        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }

    public void renderClaw(boolean closed, float partialTicks) {
        float dt = deltaSeconds();
        float targetOpen = closed ? 0.0F : 1.0F;
        clawOpenAmt = stepSmooth(clawOpenAmt, targetOpen, dt);

        float t = clawOpenAmt * clawOpenAmt * (3.0F - 2.0F * clawOpenAmt);
        float spread = 12.0F + t * 28.0F;     // кут розкриття пелюсток
        float midBend = -24.0F + t * 12.0F;   // плавний вигин середини
        float tipBend = -32.0F + t * 16.0F;   // підгин кінчика всередину

        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_CULL_FACE);
        bindMetal();

        // Верхня провушина та компактний корпус
        drawBox(-0.06D, 0.42D, -0.06D, 0.06D, 0.56D, 0.06D, 0.20F, 0.21F, 0.24F);
        drawBox(-0.22D, 0.26D, -0.22D, 0.22D, 0.42D, 0.22D, 0.90F, 0.34F, 0.09F);
        drawBox(-0.17D, 0.02D, -0.17D, 0.17D, 0.26D, 0.17D, 0.80F, 0.28F, 0.07F);
        drawBox(-0.21D, -0.08D, -0.21D, 0.21D, 0.02D, 0.21D, 0.24F, 0.25F, 0.28F);

        // 6 довгих вигнутих пелюсток без розкиданих циліндрів
        for (int i = 0; i < CLAW_PETALS; i++) {
            float yaw = i * (360.0F / CLAW_PETALS);

            GL11.glPushMatrix();
            GL11.glRotatef(yaw, 0.0F, 1.0F, 0.0F);
            GL11.glTranslated(0.18D, -0.02D, 0.0D);
            GL11.glRotatef(-spread, 0.0F, 0.0F, 1.0F);

            // Сегмент 1: верхня частина лапи
            drawBox(-0.05D, -0.34D, -0.10D, 0.05D, 0.0D, 0.10D, 0.92F, 0.36F, 0.09F);

            // Сегмент 2: середня вигнута частина лапи
            GL11.glTranslated(0.0D, -0.34D, 0.0D);
            GL11.glRotatef(midBend, 0.0F, 0.0F, 1.0F);
            drawBox(-0.042D, -0.32D, -0.075D, 0.042D, 0.0D, 0.075D, 0.84F, 0.31F, 0.08F);

            // Сегмент 3: нижній кіготь
            GL11.glTranslated(0.0D, -0.32D, 0.0D);
            GL11.glRotatef(tipBend, 0.0F, 0.0F, 1.0F);
            drawBox(-0.032D, -0.26D, -0.045D, 0.032D, 0.0D, 0.045D, 0.22F, 0.23F, 0.26F);

            GL11.glPopMatrix();
        }

        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }

    private static void drawBox(double x1, double y1, double z1, double x2, double y2, double z2,
                                float r, float g, float b) {
        Tessellator t = Tessellator.instance;
        GL11.glColor4f(r, g, b, 1.0F);
        t.startDrawingQuads();

        // Bottom & Top
        t.addVertexWithUV(x1, y1, z1, 0.0D, 0.0D);
        t.addVertexWithUV(x2, y1, z1, 1.0D, 0.0D);
        t.addVertexWithUV(x2, y1, z2, 1.0D, 1.0D);
        t.addVertexWithUV(x1, y1, z2, 0.0D, 1.0D);

        t.addVertexWithUV(x1, y2, z2, 0.0D, 0.0D);
        t.addVertexWithUV(x2, y2, z2, 1.0D, 0.0D);
        t.addVertexWithUV(x2, y2, z1, 1.0D, 1.0D);
        t.addVertexWithUV(x1, y2, z1, 0.0D, 1.0D);

        // Front & Back
        t.addVertexWithUV(x1, y1, z1, 0.0D, 0.0D);
        t.addVertexWithUV(x1, y2, z1, 0.0D, 1.0D);
        t.addVertexWithUV(x2, y2, z1, 1.0D, 1.0D);
        t.addVertexWithUV(x2, y1, z1, 1.0D, 0.0D);

        t.addVertexWithUV(x2, y1, z2, 0.0D, 0.0D);
        t.addVertexWithUV(x2, y2, z2, 0.0D, 1.0D);
        t.addVertexWithUV(x1, y2, z2, 1.0D, 1.0D);
        t.addVertexWithUV(x1, y1, z2, 1.0D, 0.0D);

        // Left & Right
        t.addVertexWithUV(x1, y1, z2, 0.0D, 0.0D);
        t.addVertexWithUV(x1, y2, z2, 0.0D, 1.0D);
        t.addVertexWithUV(x1, y2, z1, 1.0D, 1.0D);
        t.addVertexWithUV(x1, y1, z1, 1.0D, 0.0D);

        t.addVertexWithUV(x2, y1, z1, 0.0D, 0.0D);
        t.addVertexWithUV(x2, y2, z1, 0.0D, 1.0D);
        t.addVertexWithUV(x2, y2, z2, 1.0D, 1.0D);
        t.addVertexWithUV(x2, y1, z2, 1.0D, 0.0D);

        t.draw();
    }
}