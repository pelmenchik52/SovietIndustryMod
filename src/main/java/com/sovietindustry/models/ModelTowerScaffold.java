package com.sovietindustry.models;

import static com.sovietindustry.crane.TowerCraneGeo.*;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.crane.TowerBaseGeo;
import com.sovietindustry.render.LepGeo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/**
 * Скафолд під баштовим краном: чотири кутові стійки, пояси на межах блоків, розкоси «<» по всіх гранях, нагорі настил-платформа з люком над драбиною,
 * усередині драбина на правій стінці (по напрямку, успадкованому від нижньої частини). Колір передається параметром. Початок координат: центр основи, висота SCAF_BLOCKS.
 */
@SideOnly(Side.CLIENT)
public class ModelTowerScaffold {

    private static final ResourceLocation TEX_PAINT =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation TEX_DARK =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");

    private int lists = -1;

    public void render(int color) {
        Minecraft mc = Minecraft.getMinecraft();
        if (lists < 0) build();
        mc.renderEngine.bindTexture(TEX_PAINT);
        GL11.glColor3f(((color >> 16) & 255) / 255.0F, ((color >> 8) & 255) / 255.0F, (color & 255) / 255.0F);
        GL11.glCallList(lists);
        mc.renderEngine.bindTexture(TEX_DARK);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        GL11.glCallList(lists + 1);
    }

    private void build() {
        lists = GLAllocation.generateDisplayLists(2);
        for (int i = 0; i < 2; i++) {
            GL11.glNewList(lists + i, GL11.GL_COMPILE);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            if (i == 0) frame(t); else ladder(t);
            t.draw();
            GL11.glEndList();
        }
    }

    private static void frame(Tessellator t) {
        final double h = SCAF_HW, top = SCAF_BLOCKS;
        double[] sx = { 1, 1, -1, -1 }, sz = { 1, -1, -1, 1 };
        for (int c = 0; c < 4; c++) {
            LepGeo.beam(t, sx[c] * h, 0.0D, sz[c] * h, sx[c] * h, top, sz[c] * h, 0.13D);
        }
        for (int k = 0; k <= SCAF_BLOCKS; k++) {
            double y = k == 0 ? 0.04D : (k == SCAF_BLOCKS ? top - 0.035D : k);
            for (int c = 0; c < 4; c++) {
                int d = (c + 1) & 3;
                LepGeo.beam(t, sx[c] * h, y, sz[c] * h, sx[d] * h, y, sz[d] * h, 0.07D);
            }
            if (k == SCAF_BLOCKS) break;
            double y2 = k + 1, ym = k + 0.5D;
            // одна секція на грань: рамка + два розкоси «<» від середини лівого краю до правих кутів
            // (ліво/право — якщо дивитися на грань зовні; вершина «<» на стійці c, розкоси йдуть до стійки d)
            for (int c = 0; c < 4; c++) {
                int d = (c + 1) & 3;
                LepGeo.beam(t, sx[c] * h, ym, sz[c] * h, sx[d] * h, y,  sz[d] * h, 0.06D);
                LepGeo.beam(t, sx[c] * h, ym, sz[c] * h, sx[d] * h, y2, sz[d] * h, 0.06D);
            }
        }
        deck(t);
    }

    /** Настил нагорі: ті самі тіла, що й у колізії (TowerBaseGeo.deckBoxes), з люком над драбиною. */
    private static void deck(Tessellator t) {
        for (double[] b : TowerBaseGeo.deckBoxes(SCAF_BLOCKS)) {
            LepGeo.box(t, (b[0] + b[3]) * 0.5D, (b[1] + b[4]) * 0.5D, (b[2] + b[5]) * 0.5D,
                    (b[3] - b[0]) * 0.5D, (b[4] - b[1]) * 0.5D, (b[5] - b[2]) * 0.5D);
        }
    }

    /**
     * Драбина всередині на правій стінці (+X у локальних координатах, як у нижньої частини): дві стійки, щаблі
     * вздовж Z і кронштейни до стінки. Рендерер повертає модель за напрямком, успадкованим від нижньої частини.
     */
    private static void ladder(Tessellator t) {
        final double xl = SCAF_HW - SCAF_WALL - 0.06D, hw = 0.17D, top = SCAF_BLOCKS;
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.beam(t, xl, 0.0D, sg * hw, xl, top, sg * hw, 0.05D);
        }
        for (double y = 0.20D; y < top; y += 0.34D) {
            LepGeo.beam(t, xl, y, -hw, xl, y, hw, 0.035D);
        }
        for (int k = 0; k < SCAF_BLOCKS; k++) {
            double y = k + 0.5D;
            for (int sg = -1; sg <= 1; sg += 2) {
                LepGeo.beam(t, xl, y, sg * hw, SCAF_HW, y, sg * hw, 0.035D);
            }
        }
    }
}
