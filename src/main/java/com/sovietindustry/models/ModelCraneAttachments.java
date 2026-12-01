package com.sovietindustry.models;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;

/**
 * Деталізовані 3D-моделі насадок портового крана:
 * грейферного ковша з тягами/ребрами жорсткості та 8-пелюсткової клешні з гідротягами.
 */
@SideOnly(Side.CLIENT)
public class ModelCraneAttachments {

    private static final int CLAW_PETALS = 8;

    public void renderBucket(boolean closed) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);

        float jawAngle = closed ? 10.0F : 40.0F;
        float strutAngle = closed ? -14.0F : 16.0F;

        // Верхня обойма та блок-поліспаст підвісу
        drawBox(-0.10D, 0.56D, -0.10D, 0.10D, 0.72D, 0.10D, 0.18F, 0.19F, 0.22F);
        drawBox(-0.28D, 0.36D, -0.24D, 0.28D, 0.56D, 0.24D, 0.24F, 0.26F, 0.29F);
        drawBox(-0.18D, 0.40D, -0.27D, 0.18D, 0.52D, 0.27D, 0.15F, 0.16F, 0.18F);

        // Центральний шарнірний вузол
        drawBox(-0.16D, 0.16D, -0.20D, 0.16D, 0.36D, 0.20D, 0.22F, 0.24F, 0.27F);

        // Дві щелепи з паралелограмними тягами та ребрами жорсткості
        for (int side = -1; side <= 1; side += 2) {
            double sgn = side;
            float fsgn = (float) side;

            // Похилі тяги від верхньої обойми до щелепи
            for (int zRow = -1; zRow <= 1; zRow += 2) {
                GL11.glPushMatrix();
                GL11.glTranslated(sgn * 0.22D, 0.42D, zRow * 0.34D);
                GL11.glRotatef(fsgn * strutAngle, 0.0F, 0.0F, 1.0F);
                drawBox(-0.045D, -0.44D, -0.045D, 0.045D, 0.02D, 0.045D, 0.20F, 0.21F, 0.24F);
                drawBox(-0.03D, -0.34D, -0.03D, 0.03D, -0.06D, 0.03D, 0.68F, 0.71F, 0.75F);
                GL11.glPopMatrix();
            }

            // Сама щелепа ковша
            GL11.glPushMatrix();
            GL11.glTranslated(sgn * 0.20D, 0.18D, 0.0D);
            GL11.glRotatef(fsgn * jawAngle, 0.0F, 0.0F, 1.0F);

            // Верхня та нижня частини спинки щелепи (з легким зламом профілю)
            drawBox(-0.06D, -0.52D, -0.68D, 0.06D, 0.0D, 0.68D, 0.94F, 0.62F, 0.08F);

            GL11.glPushMatrix();
            GL11.glTranslated(sgn * -0.14D, -0.52D, 0.0D);
            GL11.glRotatef(fsgn * -24.0F, 0.0F, 0.0F, 1.0F);
            drawBox(-0.06D, -0.54D, -0.68D, 0.06D, 0.02D, 0.68D, 0.86F, 0.53F, 0.06F);
            GL11.glPopMatrix();

            // Бокові щоки ковша (трапецієподібні стінки)
            for (int zSide = -1; zSide <= 1; zSide += 2) {
                double zPos = zSide * 0.68D;
                double zInner = zPos - zSide * 0.07D;
                drawBox(sgn > 0 ? -0.58D : -0.06D, -0.96D, Math.min(zPos, zInner),
                    sgn > 0 ? 0.06D : 0.58D, -0.04D, Math.max(zPos, zInner), 0.78F, 0.46F, 0.05F);
                // Бокове ребро жорсткості
                drawBox(sgn > 0 ? -0.44D : 0.12D, -0.78D, zPos - zSide * 0.03D,
                    sgn > 0 ? -0.36D : 0.44D, -0.14D, zPos + zSide * 0.05D, 0.98F, 0.68F, 0.12F);
            }

            // Поздовжні ребра жорсткості по зовнішній спинці
            for (int rib = -1; rib <= 1; rib++) {
                double rz = rib * 0.34D;
                drawBox(sgn > 0 ? 0.05D : -0.12D, -0.68D, rz - 0.045D,
                    sgn > 0 ? 0.12D : -0.05D, -0.06D, rz + 0.045D, 0.98F, 0.70F, 0.14F);
            }

            // Нижня різальна кромка та загнуті зубці
            double lipX = sgn > 0 ? -0.58D : 0.58D;
            drawBox(lipX - 0.07D, -1.04D, -0.70D, lipX + 0.07D, -0.92D, 0.70D, 0.22F, 0.23F, 0.26F);

            for (int t = -3; t <= 3; t++) {
                double tz = t * 0.20D;
                GL11.glPushMatrix();
                GL11.glTranslated(lipX + sgn * -0.04D, -1.02D, tz);
                GL11.glRotatef(fsgn * 32.0F, 0.0F, 0.0F, 1.0F);
                drawBox(-0.05D, -0.18D, -0.045D, 0.05D, 0.02D, 0.045D, 0.16F, 0.17F, 0.20F);
                GL11.glPopMatrix();
            }

            GL11.glPopMatrix();
        }

        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public void renderClaw(boolean closed) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);

        float spreadAngle = closed ? 14.0F : 44.0F;
        float midCurveAngle = closed ? -22.0F : -12.0F;
        float tipCurveAngle = closed ? -34.0F : -18.0F;
        float pistonTilt = closed ? -10.0F : 14.0F;

        // Верхня провушина та капелюшок гідроциліндра
        drawBox(-0.08D, 0.64D, -0.08D, 0.08D, 0.82D, 0.08D, 0.18F, 0.19F, 0.22F);
        drawBox(-0.34D, 0.50D, -0.34D, 0.34D, 0.64D, 0.34D, 0.96F, 0.36F, 0.08F);
        drawBox(-0.38D, 0.45D, -0.38D, 0.38D, 0.50D, 0.38D, 0.22F, 0.23F, 0.26F);

        // Центральна колона та нижній коробоподібний колектор
        drawBox(-0.22D, 0.04D, -0.22D, 0.22D, 0.45D, 0.22D, 0.84F, 0.29F, 0.06F);
        drawBox(-0.28D, -0.14D, -0.28D, 0.28D, 0.04D, 0.28D, 0.24F, 0.25F, 0.28F);

        // Радіальні пелюстки з гідроциліндрами/тягами та вигнутими лапами
        for (int i = 0; i < CLAW_PETALS; i++) {
            float yaw = i * (360.0F / CLAW_PETALS);

            GL11.glPushMatrix();
            GL11.glRotatef(yaw, 0.0F, 1.0F, 0.0F);

            // Гідроциліндр + шток, що йде від корпусу до пелюстки
            GL11.glPushMatrix();
            GL11.glTranslated(0.26D, 0.42D, 0.0D);
            GL11.glRotatef(pistonTilt, 0.0F, 0.0F, 1.0F);
            drawBox(-0.055D, -0.24D, -0.055D, 0.055D, 0.02D, 0.055D, 0.92F, 0.34F, 0.07F);
            drawBox(-0.032D, -0.44D, -0.032D, 0.032D, -0.24D, 0.032D, 0.68F, 0.71F, 0.75F);
            GL11.glPopMatrix();

            // Шарнір та сама пелюстка клешні
            GL11.glTranslated(0.25D, -0.04D, 0.0D);
            GL11.glRotatef(-spreadAngle, 0.0F, 0.0F, 1.0F);

            // Шарнірний палець
            drawBox(-0.07D, -0.06D, -0.13D, 0.07D, 0.06D, 0.13D, 0.22F, 0.23F, 0.26F);

            // Верхній сегмент пелюстки з центральним ребром жорсткості
            drawBox(-0.065D, -0.34D, -0.14D, 0.065D, 0.0D, 0.14D, 0.95F, 0.37F, 0.08F);
            drawBox(0.055D, -0.30D, -0.045D, 0.095D, -0.03D, 0.045D, 1.00F, 0.48F, 0.14F);

            // Середній вигнутий сегмент
            GL11.glTranslated(0.0D, -0.34D, 0.0D);
            GL11.glRotatef(midCurveAngle, 0.0F, 0.0F, 1.0F);
            drawBox(-0.055D, -0.32D, -0.10D, 0.055D, 0.0D, 0.10D, 0.86F, 0.30F, 0.07F);

            // Нижній підігнутий сегмент + сталевий кіготь
            GL11.glTranslated(0.0D, -0.32D, 0.0D);
            GL11.glRotatef(tipCurveAngle, 0.0F, 0.0F, 1.0F);
            drawBox(-0.045D, -0.26D, -0.065D, 0.045D, 0.0D, 0.065D, 0.76F, 0.25F, 0.06F);
            drawBox(-0.04D, -0.40D, -0.04D, 0.04D, -0.26D, 0.04D, 0.19F, 0.20F, 0.23F);

            GL11.glPopMatrix();
        }

        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawBox(double x1, double y1, double z1, double x2, double y2, double z2,
                                float r, float g, float b) {
        Tessellator t = Tessellator.instance;
        GL11.glColor4f(r, g, b, 1.0F);
        t.startDrawingQuads();

        // Bottom & Top
        t.addVertex(x1, y1, z1); t.addVertex(x2, y1, z1); t.addVertex(x2, y1, z2); t.addVertex(x1, y1, z2);
        t.addVertex(x1, y2, z2); t.addVertex(x2, y2, z2); t.addVertex(x2, y2, z1); t.addVertex(x1, y2, z1);

        // Front & Back
        t.addVertex(x1, y1, z1); t.addVertex(x1, y2, z1); t.addVertex(x2, y2, z1); t.addVertex(x2, y1, z1);
        t.addVertex(x2, y1, z2); t.addVertex(x2, y2, z2); t.addVertex(x1, y2, z2); t.addVertex(x1, y1, z2);

        // Left & Right
        t.addVertex(x1, y1, z2); t.addVertex(x1, y2, z2); t.addVertex(x1, y2, z1); t.addVertex(x1, y1, z1);
        t.addVertex(x2, y1, z1); t.addVertex(x2, y2, z1); t.addVertex(x2, y2, z2); t.addVertex(x2, y1, z2);

        t.draw();
    }
}