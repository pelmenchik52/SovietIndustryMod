package com.sovietindustry.blocks;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import com.sovietindustry.tileentities.TileEntityLep110Angle;
import com.sovietindustry.tileentities.Lep110x2;
import com.sovietindustry.tileentities.Lep330;
import com.sovietindustry.tileentities.Lep330Tall;
import com.sovietindustry.tileentities.Lep500;
import com.sovietindustry.tileentities.Lep750;
import com.sovietindustry.tileentities.Substation330;
import com.sovietindustry.tileentities.Substation500;
import com.sovietindustry.tileentities.Substation750;
import com.sovietindustry.tileentities.Portal750;
import com.sovietindustry.tileentities.TileEntityLepDummy;
import com.sovietindustry.tileentities.TileEntityLepExtension;

/**
 * Розстановка, перевірка місця й знесення мультиблоків опор, плюс форма колізії dummy-блоків.
 * Координати dummy задаються зміщенням (dx, dy, dz) від майстер-блока.
 */
public final class LepMultiblock {
    /** Єдине місце налаштування кроку повороту всіх опор ЛЕП (у градусах). */
    public static final float ROTATION_STEP = 15.0F;
    public static final int TOWER_HEIGHT = 13;
    /** Кільце 3x3 навколо стовпа ставиться лише там, де опора ще ширша за 0.62 блока від осі. */
    private static final double RING_MIN_HALF = 0.62D;

    /**
     * Режим «ставити не дивлячись на блоки»: вмикається ItemBlockLep на час одного ставлення. У ньому опора не вимагає
     * твердої опори під основою й вільного місця (все, що в габариті, просто замінюється). ThreadLocal, бо
     * клієнт і інтегрований сервер працюють у різних потоках.
     */
    private static final ThreadLocal<Boolean> FORCE = new ThreadLocal<Boolean>();

    private LepMultiblock() {
    }

    public static boolean isForce() {
        return Boolean.TRUE.equals(FORCE.get());
    }

    public static void setForce(boolean on) {
        if (on) FORCE.set(Boolean.TRUE);
        else FORCE.remove();
    }

    /** Те саме, що World.doesBlockHaveSolidTopSurface, але в режимі примусового ставлення опора не потрібна. */
    private static boolean solidBelow(World w, int x, int y, int z) {
        return isForce() || World.doesBlockHaveSolidTopSurface(w, x, y, z) || extensionAt(w, x, y, z) != null;
    }

    /** Округлює кут погляду гравця до найближчого кратного ROTATION_STEP (0..360). */
    public static float snapAngle(float yaw) {
        float a = Math.round(yaw / ROTATION_STEP) * ROTATION_STEP;
        a %= 360.0F;
        if (a < 0.0F) a += 360.0F;
        return a;
    }

    /** Повертає наступний кут при кліку інструментом (+ROTATION_STEP). */
    public static float nextAngle(float currentAngle) {
        float a = (currentAngle + ROTATION_STEP) % 360.0F;
        if (a < 0.0F) a += 360.0F;
        return a;
    }

    // ------------------------------------------------------------ форма

    /** Півширина колізії анкерної опори на рівні dy (блоки від осі). */
    public static double angleHalf(int dy) {
        return TileEntityLep110Angle.legHalfWidth(dy) + 0.12D;
    }

    /** Півширина колізії проміжної опори на рівні dy (пікселі 9/8/7/6 як було). */
    public static double v1Half(int dy) {
        if (dy <= 3) return 4.5D / 16.0D;
        if (dy <= 6) return 4.0D / 16.0D;
        if (dy <= 9) return 3.5D / 16.0D;
        return 3.0D / 16.0D;
    }

    /** Півширина колізії 6-контактної проміжної опори (колона 1x1, звужується вгору). */
    public static double x2Half(int dy) {
        return Math.min(0.5D, Lep110x2.legHalf(dy, false) + 0.07D);
    }

    /** Півширина колізії 6-контактної анкерно-кутової опори на рівні dy. */
    public static double x2AngleHalf(int dy) {
        return Lep110x2.legHalf(dy, true) + 0.12D;
    }

    public static boolean x2AngleHasBlock(int dx, int dy, int dz) {
        if (dy < 0 || dy >= Lep110x2.HEIGHT) return false;
        if (dx == 0 && dz == 0) return true;
        if (Math.abs(dx) > 1 || Math.abs(dz) > 1) return false;
        return x2AngleHalf(dy) >= RING_MIN_HALF;
    }

    public static boolean angleHasBlock(int dx, int dy, int dz) {
        if (dy < 0 || dy >= TOWER_HEIGHT) return false;
        if (dx == 0 && dz == 0) return true;
        if (Math.abs(dx) > 1 || Math.abs(dz) > 1) return false;
        return angleHalf(dy) >= RING_MIN_HALF;
    }

    private static double[] axisRange(int d, double h) {
        if (d == 0) {
            double e = Math.min(h, 0.5D);
            return new double[] { 0.5D - e, 0.5D + e };
        }
        double e = Math.min(h, 1.5D);
        if (d > 0) return new double[] { 0.0D, e - 0.5D };
        return new double[] { 1.5D - e, 1.0D };
    }

    /** Бокс {minX,minY,minZ,maxX,maxY,maxZ} для сегмента із зміщенням (dx,dy,dz). */
    public static float[] bounds(Block master, int dx, int dy, int dz) {
        return bounds(master, dx, dy, dz, 0.0F);
    }

    /** Те саме, але з кутом повороту майстра. */
    public static float[] bounds(Block master, int dx, int dy, int dz, float rot) {
        if (master instanceof BlockLepExtension) {
            double he = BlockLepExtension.half(((BlockLepExtension) master).type, dy + 0.5D);
            double[] ex = axisRangeN(dx, he);
            double[] ez = axisRangeN(dz, he);
            return new float[] { (float) ex[0], 0.0F, (float) ez[0], (float) ex[1], 1.0F, (float) ez[1] };
        }
        if (master == ModBlocks.substation110kV) {
            return substationBounds(dx, dy, dz);
        }
        if (master == ModBlocks.substation750kV) {
            return Substation750.worldBounds(dx, dy, dz, rot);
        }
        if (master == ModBlocks.portal750) {
            return Portal750.worldBounds(dx, dy, dz, rot);
        }
        if (master == ModBlocks.substation500kV) {
            return Substation500.worldBounds(dx, dy, dz, rot);
        }
        if (master == ModBlocks.substation330kV) {
            return Substation330.worldBounds(dx, dy, dz, rot);
        }
        if (master == ModBlocks.lep500) {
            if (dx == 0 && dz == 0) return new float[] { 0.2F, 0.0F, 0.2F, 0.8F, 0.15F, 0.8F };
            double r = p500Reach(dy, rot);
            for (int side = -1; side <= 1; side += 2) {
                double[] c = p500LegCentre(rot, side, dy);
                double x0 = Math.max(0.0D, c[0] - r - (dx - 0.5D)), x1 = Math.min(1.0D, c[0] + r - (dx - 0.5D));
                double z0 = Math.max(0.0D, c[1] - r - (dz - 0.5D)), z1 = Math.min(1.0D, c[1] + r - (dz - 0.5D));
                if (x1 - x0 > 0.02D && z1 - z0 > 0.02D) {
                    return new float[] { (float) x0, 0.0F, (float) z0, (float) x1, 1.0F, (float) z1 };
                }
            }
            return new float[] { 0.49F, 0.0F, 0.49F, 0.51F, 1.0F, 0.51F };
        }
        if (master == ModBlocks.lep750) {
            if (dx == 0 && dz == 0) return new float[] { 0.2F, 0.0F, 0.2F, 0.8F, 0.15F, 0.8F };
            double r = p750Reach(dy, rot);
            for (int side = -1; side <= 1; side += 2) {
                double[] c = p750LegCentre(rot, side, dy);
                double x0 = Math.max(0.0D, c[0] - r - (dx - 0.5D)), x1 = Math.min(1.0D, c[0] + r - (dx - 0.5D));
                double z0 = Math.max(0.0D, c[1] - r - (dz - 0.5D)), z1 = Math.min(1.0D, c[1] + r - (dz - 0.5D));
                if (x1 - x0 > 0.02D && z1 - z0 > 0.02D) {
                    return new float[] { (float) x0, 0.0F, (float) z0, (float) x1, 1.0F, (float) z1 };
                }
            }
            return new float[] { 0.49F, 0.0F, 0.49F, 0.51F, 1.0F, 0.51F };
        }
        if (master instanceof BlockLep500Single) {
            double r = a500Reach(dy, rot);
            double x0 = Math.max(0.0D, -r - (dx - 0.5D)), x1 = Math.min(1.0D, r - (dx - 0.5D));
            double z0 = Math.max(0.0D, -r - (dz - 0.5D)), z1 = Math.min(1.0D, r - (dz - 0.5D));
            if (x1 - x0 > 0.02D && z1 - z0 > 0.02D) {
                return new float[] { (float) x0, 0.0F, (float) z0, (float) x1, 1.0F, (float) z1 };
            }
            return new float[] { 0.49F, 0.0F, 0.49F, 0.51F, 1.0F, 0.51F };
        }
        if (master instanceof BlockLep750Single) {
            double r = a750Reach(dy, rot);
            double x0 = Math.max(0.0D, -r - (dx - 0.5D)), x1 = Math.min(1.0D, r - (dx - 0.5D));
            double z0 = Math.max(0.0D, -r - (dz - 0.5D)), z1 = Math.min(1.0D, r - (dz - 0.5D));
            if (x1 - x0 > 0.02D && z1 - z0 > 0.02D) {
                return new float[] { (float) x0, 0.0F, (float) z0, (float) x1, 1.0F, (float) z1 };
            }
            return new float[] { 0.49F, 0.0F, 0.49F, 0.51F, 1.0F, 0.51F };
        }
        if (master == ModBlocks.lep500Angle) {
            double r = a500Reach(dy, rot);
            for (int idx = -1; idx <= 1; idx++) {
                double[] c = a500TowerCentre(rot, idx);
                double x0 = Math.max(0.0D, c[0] - r - (dx - 0.5D)), x1 = Math.min(1.0D, c[0] + r - (dx - 0.5D));
                double z0 = Math.max(0.0D, c[1] - r - (dz - 0.5D)), z1 = Math.min(1.0D, c[1] + r - (dz - 0.5D));
                if (x1 - x0 > 0.02D && z1 - z0 > 0.02D) {
                    return new float[] { (float) x0, 0.0F, (float) z0, (float) x1, 1.0F, (float) z1 };
                }
            }
            return new float[] { 0.49F, 0.0F, 0.49F, 0.51F, 1.0F, 0.51F };
        }
        if (master == ModBlocks.lep750Angle) {
            double r = a750Reach(dy, rot);
            for (int idx = -1; idx <= 1; idx++) {
                double[] c = a750TowerCentre(rot, idx);
                double x0 = Math.max(0.0D, c[0] - r - (dx - 0.5D)), x1 = Math.min(1.0D, c[0] + r - (dx - 0.5D));
                double z0 = Math.max(0.0D, c[1] - r - (dz - 0.5D)), z1 = Math.min(1.0D, c[1] + r - (dz - 0.5D));
                if (x1 - x0 > 0.02D && z1 - z0 > 0.02D) {
                    return new float[] { (float) x0, 0.0F, (float) z0, (float) x1, 1.0F, (float) z1 };
                }
            }
            return new float[] { 0.49F, 0.0F, 0.49F, 0.51F, 1.0F, 0.51F };
        }
        if (master == ModBlocks.lep330) {
            if (dx == 0 && dz == 0) return new float[] { 0.2F, 0.0F, 0.2F, 0.8F, 0.15F, 0.8F };
            double r = p330Reach(dy, rot);
            for (int side = -1; side <= 1; side += 2) {
                double[] c = p330LegCentre(rot, side);
                double x0 = Math.max(0.0D, c[0] - r - (dx - 0.5D)), x1 = Math.min(1.0D, c[0] + r - (dx - 0.5D));
                double z0 = Math.max(0.0D, c[1] - r - (dz - 0.5D)), z1 = Math.min(1.0D, c[1] + r - (dz - 0.5D));
                if (x1 - x0 > 0.02D && z1 - z0 > 0.02D) {
                    return new float[] { (float) x0, 0.0F, (float) z0, (float) x1, 1.0F, (float) z1 };
                }
            }
            return new float[] { 0.49F, 0.0F, 0.49F, 0.51F, 1.0F, 0.51F };
        }
        if (master == ModBlocks.lep330Tall) {
            double ht = t330Half(dy);
            double[] btx = axisRangeN(dx, ht);
            double[] btz = axisRangeN(dz, ht);
            return new float[] { (float) btx[0], 0.0F, (float) btz[0], (float) btx[1], 1.0F, (float) btz[1] };
        }
        if (master == ModBlocks.lep330Angle) {
            double h3 = a330Half(dy);
            double[] bx = axisRangeN(dx, h3);
            double[] bz = axisRangeN(dz, h3);
            return new float[] { (float) bx[0], 0.0F, (float) bz[0], (float) bx[1], 1.0F, (float) bz[1] };
        }
        if (master == ModBlocks.lep110x2) {
            double[] a = axisRange(0, x2Half(dy));
            return new float[] { (float) a[0], 0.0F, (float) a[0], (float) a[1], 1.0F, (float) a[1] };
        }
        if (master == ModBlocks.lep110x2Angle) {
            double h2 = x2AngleHalf(dy);
            double[] ax2 = axisRange(dx, h2);
            double[] az2 = axisRange(dz, h2);
            return new float[] { (float) ax2[0], 0.0F, (float) az2[0], (float) ax2[1], 1.0F, (float) az2[1] };
        }
        boolean angle = master == ModBlocks.lep110Angle;
        double h = angle ? angleHalf(dy) : v1Half(dy);
        double[] ax = angle ? axisRange(dx, h) : axisRange(0, h);
        double[] az = angle ? axisRange(dz, h) : axisRange(0, h);
        return new float[] { (float) ax[0], 0.0F, (float) az[0], (float) ax[1], 1.0F, (float) az[1] };
    }

    /**
     * Колізія сегментів підстанції (симетрична, тому не залежить від повороту):
     * плита 4 пікселі заввишки, трансформатор по центру, тонкі стійки порталів по кутах.
     */
    private static float[] substationBounds(int dx, int dy, int dz) {
        boolean centre = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
        boolean pillar = Math.abs(dx) == 2 && Math.abs(dz) == 2;
        if (dy == 0 && !centre && !pillar) {
            return new float[] { 0.0F, 0.0F, 0.0F, 1.0F, 0.25F, 1.0F };
        }
        if (pillar) {
            return new float[] { 0.30F, 0.0F, 0.30F, 0.70F, 1.0F, 0.70F };
        }
        // центр: габарит бака 2.1 x 1.56 блока, вище 2.5 блока лише вводи
        double hx = dy >= 3 ? 0.80D : 1.05D;
        double hz = dy >= 3 ? 0.60D : 1.00D;
        double[] ax = axisRange(dx, hx);
        double[] az = axisRange(dz, hz);
        return new float[] { (float) ax[0], 0.0F, (float) az[0], (float) ax[1], dy >= 3 ? 0.9F : 1.0F, (float) az[1] };
    }

    // ------------------------------------------------------------ продовження анкерно-кутових опор

    /** TileEntity майстра продовження, якщо клітинка належить йому (майстер або dummy), інакше null. */
    private static TileEntityLepExtension extensionAt(World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileEntityLepDummy) {
            TileEntityLepDummy d = (TileEntityLepDummy) te;
            if (!d.valid) return null;
            te = w.getTileEntity(d.mx, d.my, d.mz);
        }
        return te instanceof TileEntityLepExtension ? (TileEntityLepExtension) te : null;
    }

    /** Опора, поставлена на продовження, повертається так само, як воно; інакше лишається кут за гравцем. */
    public static float angleOnExtension(World w, int x, int y, int z, float fallback) {
        TileEntityLepExtension e = extensionAt(w, x, y - 1, z);
        return e != null ? e.angle : fallback;
    }

    private static boolean extensionHasBlock(World w, int x, int y, int z, int dx, int dy, int dz) {
        Block master = w.getBlock(x, y, z);
        if (!(master instanceof BlockLepExtension)) return false;
        return extensionHasBlock(((BlockLepExtension) master).type, dx, dy, dz);
    }

    private static boolean extensionHasBlock(int type, int dx, int dy, int dz) {
        if (dx == 0 && dy == 0 && dz == 0) return false; // майстер
        return BlockLepExtension.half(type, dy + 0.5D) > Math.max(Math.abs(dx), Math.abs(dz)) - 0.5D + 0.1D;
    }

    public static boolean canPlaceExtension(World w, int x, int y, int z, int type) {
        // секції одна на одну не ставляться: ширина не зійшлася б
        if (!isForce() && extensionAt(w, x, y - 1, z) != null) return false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!solidBelow(w, x + dx, y - 1, z + dz)) return false;
            }
        }
        for (int dy = 0; dy < BlockLepExtension.HEIGHT; dy++) {
            if (y + dy >= 256) return false;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (extensionHasBlock(type, dx, dy, dz) && !freeCell(w, x + dx, y + dy, z + dz)) return false;
                }
            }
        }
        return true;
    }

    public static void buildExtension(World w, int x, int y, int z) {
        for (int dy = 0; dy < BlockLepExtension.HEIGHT; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (extensionHasBlock(w, x, y, z, dx, dy, dz)) setDummy(w, x + dx, y + dy, z + dz, x, y, z);
                }
            }
        }
        ejectEntities(w, x, y, z);
    }

    /** Викликається з breakBlock, коли майстра вже може не бути у світі, тому чистимо весь габарит. */
    public static void removeExtension(World w, int x, int y, int z) {
        for (int dy = 0; dy < BlockLepExtension.HEIGHT; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    removeOwnDummy(w, x + dx, y + dy, z + dz, x, y, z);
                }
            }
        }
    }

    // ------------------------------------------------------------ перевірка місця

    public static boolean canPlaceAngle(World w, int x, int y, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!solidBelow(w, x + dx, y - 1, z + dz)) return false;
            }
        }
        for (int dy = 0; dy < TOWER_HEIGHT; dy++) {
            if (y + dy >= 256) return false;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    if (!angleHasBlock(dx, dy, dz)) continue;
                    if (!freeCell(w, x + dx, y + dy, z + dz)) return false;
                }
            }
        }
        return true;
    }

    // ------------------------------------------------------------ побудова / знесення

    private static void setDummy(World w, int x, int y, int z, int mx, int my, int mz) {
        // Раніше клітинка з гравцем пропускалась, і в каркасі лишалась дірка, з якої не можна вийти.
        // Тепер dummy ставиться завжди, а ті, хто опинився в габариті, виштовхуються після побудови (ejectEntities).
        w.setBlock(x, y, z, ModBlocks.lep110Dummy, 0, 2);
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileEntityLepDummy) {
            ((TileEntityLepDummy) te).setMaster(mx, my, mz);
        }
    }

    /**
     * Після побудови опори виштовхує гравців і мобів, які опинились усередині колізії (стоять поруч із майстром
     * при ставленні, особливо біля широкої анкерно-кутової опори). Шукаємо найближче вільне місце кільцями навколо.
     */
    public static void ejectEntities(World w, int cx, int cy, int cz) {
        if (w.isRemote) return;
        AxisAlignedBB zone = AxisAlignedBB.getBoundingBox(cx - 26.0D, cy - 2.0D, cz - 26.0D, cx + 27.0D, cy + 34.0D, cz + 27.0D);
        List<?> found = w.getEntitiesWithinAABB(EntityLivingBase.class, zone);
        for (Object o : found) {
            EntityLivingBase e = (EntityLivingBase) o;
            if (w.getCollidingBoundingBoxes(e, e.boundingBox).isEmpty()) continue;
            boolean moved = false;
            for (double r = 0.5D; r <= 32.0D && !moved; r += 0.5D) {
                for (int k = 0; k < 16 && !moved; k++) {
                    double ang = k * (Math.PI / 8.0D);
                    double ox = Math.cos(ang) * r, oz = Math.sin(ang) * r;
                    AxisAlignedBB bb = e.boundingBox.getOffsetBoundingBox(ox, 0.0D, oz);
                    if (w.getCollidingBoundingBoxes(e, bb).isEmpty()) {
                        e.setPositionAndUpdate(e.posX + ox, e.posY, e.posZ + oz);
                        moved = true;
                    }
                }
            }
        }
    }

    public static void buildAngle(World w, int x, int y, int z) {
        for (int dy = 0; dy < TOWER_HEIGHT; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    if (angleHasBlock(dx, dy, dz)) setDummy(w, x + dx, y + dy, z + dz, x, y, z);
                }
            }
        }
        ejectEntities(w, x, y, z);
    }

    public static void removeAngle(World w, int x, int y, int z) {
        for (int dy = 0; dy < TOWER_HEIGHT; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    if (angleHasBlock(dx, dy, dz) && w.getBlock(x + dx, y + dy, z + dz) == ModBlocks.lep110Dummy) {
                        w.setBlockToAir(x + dx, y + dy, z + dz);
                    }
                }
            }
        }
    }

    public static void buildV1(World w, int x, int y, int z) {
        for (int dy = 1; dy < TOWER_HEIGHT; dy++) {
            setDummy(w, x, y + dy, z, x, y, z);
        }
        ejectEntities(w, x, y, z);
    }

    public static void removeV1(World w, int x, int y, int z) {
        for (int dy = 1; dy < TOWER_HEIGHT; dy++) {
            if (w.getBlock(x, y + dy, z) == ModBlocks.lep110Dummy) {
                w.setBlockToAir(x, y + dy, z);
            }
        }
    }

    // ------------------------------------------------------------ 6-контактні опори (висота 16)

    private static boolean freeCell(World w, int x, int y, int z) {
        if (isForce()) return true;
        Block b = w.getBlock(x, y, z);
        return w.isAirBlock(x, y, z) || b.isReplaceable(w, x, y, z);
    }

    public static boolean canPlaceX2(World w, int x, int y, int z) {
        if (!solidBelow(w, x, y - 1, z)) return false;
        for (int dy = 1; dy < Lep110x2.HEIGHT; dy++) {
            if (y + dy >= 256 || !freeCell(w, x, y + dy, z)) return false;
        }
        return true;
    }

    public static void buildX2(World w, int x, int y, int z) {
        for (int dy = 1; dy < Lep110x2.HEIGHT; dy++) {
            setDummy(w, x, y + dy, z, x, y, z);
        }
        ejectEntities(w, x, y, z);
    }

    public static void removeX2(World w, int x, int y, int z) {
        for (int dy = 1; dy < Lep110x2.HEIGHT; dy++) {
            if (w.getBlock(x, y + dy, z) == ModBlocks.lep110Dummy) w.setBlockToAir(x, y + dy, z);
        }
    }

    public static boolean canPlaceX2Angle(World w, int x, int y, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!solidBelow(w, x + dx, y - 1, z + dz)) return false;
            }
        }
        for (int dy = 0; dy < Lep110x2.HEIGHT; dy++) {
            if (y + dy >= 256) return false;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    if (x2AngleHasBlock(dx, dy, dz) && !freeCell(w, x + dx, y + dy, z + dz)) return false;
                }
            }
        }
        return true;
    }

    public static void buildX2Angle(World w, int x, int y, int z) {
        for (int dy = 0; dy < Lep110x2.HEIGHT; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    if (x2AngleHasBlock(dx, dy, dz)) setDummy(w, x + dx, y + dy, z + dz, x, y, z);
                }
            }
        }
        ejectEntities(w, x, y, z);
    }

    public static void removeX2Angle(World w, int x, int y, int z) {
        for (int dy = 0; dy < Lep110x2.HEIGHT; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    if (x2AngleHasBlock(dx, dy, dz) && w.getBlock(x + dx, y + dy, z + dz) == ModBlocks.lep110Dummy) {
                        w.setBlockToAir(x + dx, y + dy, z + dz);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------ опори 330 кВ

    /** Півширина колізії стійки П-опори. */
    public static double p330Half(int dy) {
        return Math.min(0.5D, Lep330.pLegHalf(dy) + 0.07D);
    }

    /** Півширина колізії анкерно-кутової 330 кВ на рівні dy (береться низ блока, де опора найширша). */
    public static double a330Half(int dy) {
        return Lep330.angleLegHalf(dy) + 0.12D;
    }

    public static boolean a330HasBlock(int dx, int dy, int dz) {
        if (dy < 0 || dy >= Lep330.HEIGHT) return false;
        if (dx == 0 && dz == 0) return true;
        if (Math.abs(dx) > 2 || Math.abs(dz) > 2) return false;
        return a330Half(dy) > Math.max(Math.abs(dx), Math.abs(dz)) - 0.5D + 0.1D;
    }

    /** Діапазон коробки в клітинці зі зміщенням d для симетричної фігури півширини h (будь-яке |d|). */
    private static double[] axisRangeN(int d, double h) {
        if (d == 0) {
            double e = Math.min(h, 0.5D);
            return new double[] { 0.5D - e, 0.5D + e };
        }
        if (d > 0) {
            double hi = Math.min(1.0D, h - d + 0.5D);
            return new double[] { 0.0D, Math.max(0.05D, hi) };
        }
        double lo = Math.max(0.0D, 0.5D - h - d);
        return new double[] { Math.min(0.95D, lo), 1.0D };
    }

    /** Центр стійки П-опори відносно центру майстра (x, z), поворот той самий, що й у TileEntityLepPylon. */
    public static double[] p330LegCentre(float angle, int side) {
        double th = Math.toRadians(-angle);
        double lx = side * Lep330.LEG_X;
        return new double[] { lx * Math.cos(th), -lx * Math.sin(th) };
    }

    /** Півширина охоплюючого квадрата стійки, повернутої на angle (квадрат із півсторони p330Half). */
    public static double p330Reach(int dy, float angle) {
        double th = Math.toRadians(angle);
        return p330Half(dy) * (Math.abs(Math.cos(th)) + Math.abs(Math.sin(th)));
    }

    /** Клітинки, яких торкається стійка на рівні dy: {dx, dz}. При 0/90/180/270 градусах це одна клітинка. */
    private static List<int[]> p330Cells(float angle, int side, int dy) {
        double[] c = p330LegCentre(angle, side);
        double r = p330Reach(dy, angle);
        int x0 = (int) Math.floor(c[0] - r + 0.5D), x1 = (int) Math.floor(c[0] + r - 1.0E-6D + 0.5D);
        int z0 = (int) Math.floor(c[1] - r + 0.5D), z1 = (int) Math.floor(c[1] + r - 1.0E-6D + 0.5D);
        List<int[]> out = new ArrayList<int[]>();
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                out.add(new int[] { cx, cz });
            }
        }
        return out;
    }

    /** Усі повороти з кроком ROTATION_STEP. */
    public static boolean canPlaceP330Any(World w, int x, int y, int z) {
        return pickP330Angle(w, x, y, z, 0.0F) >= 0.0F;
    }

    /** Найближчий до preferred кут із кроком ROTATION_STEP, де опора вміщається; -1, якщо ніде. */
    public static float pickP330Angle(World w, int x, int y, int z, float preferred) {
        int halfSteps = Math.max(1, Math.round(180.0F / ROTATION_STEP));
        for (int k = 0; k <= halfSteps; k++) {
            for (int sg = -1; sg <= 1; sg += 2) {
                float a = preferred + sg * ROTATION_STEP * k;
                while (a < 0.0F) a += 360.0F;
                while (a >= 360.0F) a -= 360.0F;
                if (canPlaceP330(w, x, y, z, a)) return a;
                if (k == 0) break;
            }
        }
        return -1.0F;
    }

    /** Центр і обидві стійки стоять на твердому, колони стійок вільні (центральна клітинка належить майстру). */
    public static boolean canPlaceP330(World w, int x, int y, int z, float angle) {
        if (!solidBelow(w, x, y - 1, z)) return false;
        for (int side = -1; side <= 1; side += 2) {
            double[] c = p330LegCentre(angle, side);
            int gx = (int) Math.round(c[0]);
            int gz = (int) Math.round(c[1]);
            if (!solidBelow(w, x + gx, y - 1, z + gz)) return false;
            for (int dy = 0; dy < Lep330.HEIGHT; dy++) {
                if (y + dy >= 256) return false;
                for (int[] cell : p330Cells(angle, side, dy)) {
                    if (!freeCell(w, x + cell[0], y + dy, z + cell[1])) return false;
                }
            }
        }
        return true;
    }

    public static void buildP330(World w, int x, int y, int z, float angle) {
        for (int side = -1; side <= 1; side += 2) {
            for (int dy = 0; dy < Lep330.HEIGHT; dy++) {
                for (int[] cell : p330Cells(angle, side, dy)) {
                    setDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
                }
            }
        }
        ejectEntities(w, x, y, z);
    }

    public static void removeP330(World w, int x, int y, int z, float angle) {
        for (int side = -1; side <= 1; side += 2) {
            for (int dy = 0; dy < Lep330.HEIGHT; dy++) {
                for (int[] cell : p330Cells(angle, side, dy)) {
                    removeOwnDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
                }
            }
        }
    }

    /** Знімає dummy лише якщо він належить саме цьому майстру (не чіпає чужі опори). */
    private static void removeOwnDummy(World w, int x, int y, int z, int mx, int my, int mz) {
        if (w.getBlock(x, y, z) != ModBlocks.lep110Dummy) return;
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileEntityLepDummy) {
            TileEntityLepDummy d = (TileEntityLepDummy) te;
            if (d.valid && d.mx == mx && d.my == my && d.mz == mz) w.setBlockToAir(x, y, z);
        }
    }

    public static boolean canPlaceA330(World w, int x, int y, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!solidBelow(w, x + dx, y - 1, z + dz)) return false;
            }
        }
        for (int dy = 0; dy < Lep330.HEIGHT; dy++) {
            if (y + dy >= 256) return false;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    if (a330HasBlock(dx, dy, dz) && !freeCell(w, x + dx, y + dy, z + dz)) return false;
                }
            }
        }
        return true;
    }

    public static void buildA330(World w, int x, int y, int z) {
        for (int dy = 0; dy < Lep330.HEIGHT; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    if (a330HasBlock(dx, dy, dz)) setDummy(w, x + dx, y + dy, z + dz, x, y, z);
                }
            }
        }
        ejectEntities(w, x, y, z);
    }

    public static void removeA330(World w, int x, int y, int z) {
        for (int dy = 0; dy < Lep330.HEIGHT; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    if (a330HasBlock(dx, dy, dz)) removeOwnDummy(w, x + dx, y + dy, z + dz, x, y, z);
                }
            }
        }
    }

    // ------------------------------------------------------------ висока перехідна опора 330 кВ (одностовпна)

    /** Півширина колізії високої перехідної 330 кВ на рівні dy (береться низ блока, де вежа найширша). */
    public static double t330Half(int dy) {
        return Lep330Tall.legHalf(dy) + 0.12D;
    }

    public static boolean t330HasBlock(int dx, int dy, int dz) {
        if (dy < 0 || dy >= Lep330Tall.HEIGHT) return false;
        if (dx == 0 && dz == 0) return true;
        if (Math.abs(dx) > 2 || Math.abs(dz) > 2) return false;
        return t330Half(dy) > Math.max(Math.abs(dx), Math.abs(dz)) - 0.5D + 0.1D;
    }

    /** Основа тримається на центрі й чотирьох кутових ногах (+-2, +-2). */
    public static boolean canPlaceT330(World w, int x, int y, int z) {
        if (!solidBelow(w, x, y - 1, z)) return false;
        for (int sx = -2; sx <= 2; sx += 4) {
            for (int sz = -2; sz <= 2; sz += 4) {
                if (!solidBelow(w, x + sx, y - 1, z + sz)) return false;
            }
        }
        for (int dy = 0; dy < Lep330Tall.HEIGHT; dy++) {
            if (y + dy >= 256) return false;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    if (t330HasBlock(dx, dy, dz) && !freeCell(w, x + dx, y + dy, z + dz)) return false;
                }
            }
        }
        return true;
    }

    public static void buildT330(World w, int x, int y, int z) {
        for (int dy = 0; dy < Lep330Tall.HEIGHT; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    if (t330HasBlock(dx, dy, dz)) setDummy(w, x + dx, y + dy, z + dz, x, y, z);
                }
            }
        }
        ejectEntities(w, x, y, z);
    }

    public static void removeT330(World w, int x, int y, int z) {
        for (int dy = 0; dy < Lep330Tall.HEIGHT; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    if (t330HasBlock(dx, dy, dz)) removeOwnDummy(w, x + dx, y + dy, z + dz, x, y, z);
                }
            }
        }
    }

    // ------------------------------------------------------------ опора 500 кВ (власна геометрія за кресленням)

    public static double p500Half(int dy) {
        return Math.min(0.5D, Lep500.legHalf(dy) + 0.08D);
    }

    public static double[] p500LegCentre(float angle, int side, int dy) {
        double th = Math.toRadians(-angle);
        double lx = side * Lep500.legCentreX(dy);
        return new double[] { lx * Math.cos(th), -lx * Math.sin(th) };
    }

    public static double p500Reach(int dy, float angle) {
        double th = Math.toRadians(angle);
        return p500Half(dy) * (Math.abs(Math.cos(th)) + Math.abs(Math.sin(th)));
    }

    private static List<int[]> p500Cells(float angle, int side, int dy) {
        double[] c = p500LegCentre(angle, side, dy);
        double r = p500Reach(dy, angle);
        int x0 = (int) Math.floor(c[0] - r + 0.5D), x1 = (int) Math.floor(c[0] + r - 1.0E-6D + 0.5D);
        int z0 = (int) Math.floor(c[1] - r + 0.5D), z1 = (int) Math.floor(c[1] + r - 1.0E-6D + 0.5D);
        List<int[]> out = new ArrayList<int[]>();
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                out.add(new int[] { cx, cz });
            }
        }
        return out;
    }

    public static boolean canPlaceP500Any(World w, int x, int y, int z) {
        return pickP500Angle(w, x, y, z, 0.0F) >= 0.0F;
    }

    public static float pickP500Angle(World w, int x, int y, int z, float preferred) {
        int halfSteps = Math.max(1, Math.round(180.0F / ROTATION_STEP));
        for (int k = 0; k <= halfSteps; k++) {
            for (int sg = -1; sg <= 1; sg += 2) {
                float a = preferred + sg * ROTATION_STEP * k;
                while (a < 0.0F) a += 360.0F;
                while (a >= 360.0F) a -= 360.0F;
                if (canPlaceP500(w, x, y, z, a)) return a;
                if (k == 0) break;
            }
        }
        return -1.0F;
    }

    public static boolean canPlaceP500(World w, int x, int y, int z, float angle) {
        if (!solidBelow(w, x, y - 1, z)) return false;
        for (int side = -1; side <= 1; side += 2) {
            double[] c = p500LegCentre(angle, side, 0);
            int gx = (int) Math.round(c[0]);
            int gz = (int) Math.round(c[1]);
            if (!solidBelow(w, x + gx, y - 1, z + gz)) return false;
            for (int dy = 0; dy < Lep500.HEIGHT; dy++) {
                if (y + dy >= 256) return false;
                for (int[] cell : p500Cells(angle, side, dy)) {
                    if (!freeCell(w, x + cell[0], y + dy, z + cell[1])) return false;
                }
            }
        }
        return true;
    }

    public static void buildP500(World w, int x, int y, int z, float angle) {
        for (int side = -1; side <= 1; side += 2) {
            for (int dy = 0; dy < Lep500.HEIGHT; dy++) {
                for (int[] cell : p500Cells(angle, side, dy)) {
                    setDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
                }
            }
        }
        ejectEntities(w, x, y, z);
    }

    public static void removeP500(World w, int x, int y, int z, float angle) {
        for (int side = -1; side <= 1; side += 2) {
            for (int dy = 0; dy < Lep500.HEIGHT; dy++) {
                for (int[] cell : p500Cells(angle, side, dy)) {
                    removeOwnDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
                }
            }
        }
    }

    // ------------------------------------------------------------ опори 750 кВ

    /** Півширина колізії стійки проміжної опори 750 кВ. */
    public static double p750Half(int dy) {
        return Math.min(0.5D, Lep750.legHalf(dy) + 0.08D);
    }

    /** Центр стійки на рівні dy відносно центру майстра (x, z) з урахуванням нахилу й повороту. */
    public static double[] p750LegCentre(float angle, int side, int dy) {
        double th = Math.toRadians(-angle);
        double lx = side * Lep750.legCentreX(dy);
        return new double[] { lx * Math.cos(th), -lx * Math.sin(th) };
    }

    public static double p750Reach(int dy, float angle) {
        double th = Math.toRadians(angle);
        return p750Half(dy) * (Math.abs(Math.cos(th)) + Math.abs(Math.sin(th)));
    }

    private static List<int[]> p750Cells(float angle, int side, int dy) {
        double[] c = p750LegCentre(angle, side, dy);
        double r = p750Reach(dy, angle);
        int x0 = (int) Math.floor(c[0] - r + 0.5D), x1 = (int) Math.floor(c[0] + r - 1.0E-6D + 0.5D);
        int z0 = (int) Math.floor(c[1] - r + 0.5D), z1 = (int) Math.floor(c[1] + r - 1.0E-6D + 0.5D);
        List<int[]> out = new ArrayList<int[]>();
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                out.add(new int[] { cx, cz });
            }
        }
        return out;
    }

    public static boolean canPlaceP750Any(World w, int x, int y, int z) {
        return pickP750Angle(w, x, y, z, 0.0F) >= 0.0F;
    }

    public static float pickP750Angle(World w, int x, int y, int z, float preferred) {
        int halfSteps = Math.max(1, Math.round(180.0F / ROTATION_STEP));
        for (int k = 0; k <= halfSteps; k++) {
            for (int sg = -1; sg <= 1; sg += 2) {
                float a = preferred + sg * ROTATION_STEP * k;
                while (a < 0.0F) a += 360.0F;
                while (a >= 360.0F) a -= 360.0F;
                if (canPlaceP750(w, x, y, z, a)) return a;
                if (k == 0) break;
            }
        }
        return -1.0F;
    }

    public static boolean canPlaceP750(World w, int x, int y, int z, float angle) {
        if (!solidBelow(w, x, y - 1, z)) return false;
        for (int side = -1; side <= 1; side += 2) {
            double[] c = p750LegCentre(angle, side, 0);
            int gx = (int) Math.round(c[0]);
            int gz = (int) Math.round(c[1]);
            if (!solidBelow(w, x + gx, y - 1, z + gz)) return false;
            for (int dy = 0; dy < Lep750.HEIGHT; dy++) {
                if (y + dy >= 256) return false;
                for (int[] cell : p750Cells(angle, side, dy)) {
                    if (!freeCell(w, x + cell[0], y + dy, z + cell[1])) return false;
                }
            }
        }
        return true;
    }

    public static void buildP750(World w, int x, int y, int z, float angle) {
        for (int side = -1; side <= 1; side += 2) {
            for (int dy = 0; dy < Lep750.HEIGHT; dy++) {
                for (int[] cell : p750Cells(angle, side, dy)) {
                    setDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
                }
            }
        }
        ejectEntities(w, x, y, z);
    }

    public static void removeP750(World w, int x, int y, int z, float angle) {
        for (int side = -1; side <= 1; side += 2) {
            for (int dy = 0; dy < Lep750.HEIGHT; dy++) {
                for (int[] cell : p750Cells(angle, side, dy)) {
                    removeOwnDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
                }
            }
        }
    }

    // --- Анкерно-кутова 500 кВ (3 однакові вежі як одна структура)

    public static double a500Half(int dy) {
        return Lep500.angleHalf(dy);
    }

    public static double[] a500TowerCentre(float angle, int towerIdx) {
        double th = Math.toRadians(-angle);
        double tx = towerIdx * Lep500.A_TOWER_X;
        return new double[] { tx * Math.cos(th), -tx * Math.sin(th) };
    }

    public static double a500Reach(int dy, float angle) {
        double th = Math.toRadians(angle);
        return a500Half(dy) * (Math.abs(Math.cos(th)) + Math.abs(Math.sin(th)));
    }

    private static int a500TowerHeight(int idx) {
        // середня вежа без антенки, бічні з антенкою
        return (idx == 0) ? (int) Math.ceil(Lep500.A_MID_TOP) : Lep500.A_HEIGHT;
    }

    private static List<int[]> a500Cells(float angle, int towerIdx, int dy) {
        double[] c = a500TowerCentre(angle, towerIdx);
        double r = a500Reach(dy, angle);
        int x0 = (int) Math.floor(c[0] - r + 0.5D), x1 = (int) Math.floor(c[0] + r - 1.0E-6D + 0.5D);
        int z0 = (int) Math.floor(c[1] - r + 0.5D), z1 = (int) Math.floor(c[1] + r - 1.0E-6D + 0.5D);
        List<int[]> out = new ArrayList<int[]>();
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                out.add(new int[] { cx, cz });
            }
        }
        return out;
    }

    public static boolean canPlaceA500Any(World w, int x, int y, int z) {
        return pickA500Angle(w, x, y, z, 0.0F) >= 0.0F;
    }

    public static float pickA500Angle(World w, int x, int y, int z, float preferred) {
        int halfSteps = Math.max(1, Math.round(180.0F / ROTATION_STEP));
        for (int k = 0; k <= halfSteps; k++) {
            for (int sg = -1; sg <= 1; sg += 2) {
                float a = preferred + sg * ROTATION_STEP * k;
                while (a < 0.0F) a += 360.0F;
                while (a >= 360.0F) a -= 360.0F;
                if (canPlaceA500(w, x, y, z, a)) return a;
                if (k == 0) break;
            }
        }
        return -1.0F;
    }

    public static boolean canPlaceA500(World w, int x, int y, int z, float angle) {
        if (!solidBelow(w, x, y - 1, z)) return false;
        for (int idx = -1; idx <= 1; idx++) {
            double[] c = a500TowerCentre(angle, idx);
            int gx = (int) Math.round(c[0]);
            int gz = (int) Math.round(c[1]);
            if (!solidBelow(w, x + gx, y - 1, z + gz)) return false;
            int maxH = a500TowerHeight(idx);
            for (int dy = 0; dy < maxH; dy++) {
                if (y + dy >= 256) return false;
                for (int[] cell : a500Cells(angle, idx, dy)) {
                    if (idx == 0 && dy == 0 && cell[0] == 0 && cell[1] == 0) continue;
                    if (!freeCell(w, x + cell[0], y + dy, z + cell[1])) return false;
                }
            }
        }
        return true;
    }

    public static void buildA500(World w, int x, int y, int z, float angle) {
        for (int idx = -1; idx <= 1; idx++) {
            int maxH = a500TowerHeight(idx);
            for (int dy = 0; dy < maxH; dy++) {
                for (int[] cell : a500Cells(angle, idx, dy)) {
                    if (idx == 0 && dy == 0 && cell[0] == 0 && cell[1] == 0) continue;
                    setDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
                }
            }
        }
        ejectEntities(w, x, y, z);
    }

    public static void removeA500(World w, int x, int y, int z, float angle) {
        for (int idx = -1; idx <= 1; idx++) {
            int maxH = a500TowerHeight(idx);
            for (int dy = 0; dy < maxH; dy++) {
                for (int[] cell : a500Cells(angle, idx, dy)) {
                    if (idx == 0 && dy == 0 && cell[0] == 0 && cell[1] == 0) continue;
                    removeOwnDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
                }
            }
        }
    }

    // --- Окрема щогла 500 кВ (одна фаза): середня (towerIdx 0) або бічна з антенкою (1), без вимоги рівного майданчика

    public static boolean canPlaceS500(World w, int x, int y, int z, int towerIdx) {
        if (!solidBelow(w, x, y - 1, z)) return false;
        int maxH = a500TowerHeight(towerIdx);
        if (y + maxH >= 256) return false;
        for (int dy = 1; dy < maxH; dy++) {
            if (!freeCell(w, x, y + dy, z)) return false;
        }
        return true;
    }

    public static void buildS500(World w, int x, int y, int z, float angle, int towerIdx) {
        int maxH = a500TowerHeight(towerIdx);
        for (int dy = 0; dy < maxH; dy++) {
            for (int[] cell : a500Cells(angle, 0, dy)) {
                if (dy == 0 && cell[0] == 0 && cell[1] == 0) continue;
                if (!freeCell(w, x + cell[0], y + dy, z + cell[1])) continue;
                setDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
            }
        }
        ejectEntities(w, x, y, z);
    }

    public static void removeS500(World w, int x, int y, int z, float angle, int towerIdx) {
        int maxH = a500TowerHeight(towerIdx);
        for (int dy = 0; dy < maxH; dy++) {
            for (int[] cell : a500Cells(angle, 0, dy)) {
                if (dy == 0 && cell[0] == 0 && cell[1] == 0) continue;
                removeOwnDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
            }
        }
    }

    // --- Анкерно-кутова 750 кВ (3 вежі як одна структура)

    public static double a750Half(int dy) {
        return Lep750.angleHalf(dy);
    }

    public static double[] a750TowerCentre(float angle, int towerIdx) {
        double th = Math.toRadians(-angle);
        double tx = towerIdx * Lep750.A_TOWER_X;
        return new double[] { tx * Math.cos(th), -tx * Math.sin(th) };
    }

    public static double a750Reach(int dy, float angle) {
        double th = Math.toRadians(angle);
        return a750Half(dy) * (Math.abs(Math.cos(th)) + Math.abs(Math.sin(th)));
    }

    private static int a750TowerHeight(int idx) {
        // Середня вежа на кресленні УС750-1 нижча за бічні (без верхньої тросостійки)
        return (idx == 0) ? (int) Math.ceil(Lep750.A_MID_TOP) : Lep750.A_HEIGHT;
    }

    private static List<int[]> a750Cells(float angle, int towerIdx, int dy) {
        double[] c = a750TowerCentre(angle, towerIdx);
        double r = a750Reach(dy, angle);
        int x0 = (int) Math.floor(c[0] - r + 0.5D), x1 = (int) Math.floor(c[0] + r - 1.0E-6D + 0.5D);
        int z0 = (int) Math.floor(c[1] - r + 0.5D), z1 = (int) Math.floor(c[1] + r - 1.0E-6D + 0.5D);
        List<int[]> out = new ArrayList<int[]>();
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                out.add(new int[] { cx, cz });
            }
        }
        return out;
    }

    public static boolean canPlaceA750Any(World w, int x, int y, int z) {
        return pickA750Angle(w, x, y, z, 0.0F) >= 0.0F;
    }

    public static float pickA750Angle(World w, int x, int y, int z, float preferred) {
        int halfSteps = Math.max(1, Math.round(180.0F / ROTATION_STEP));
        for (int k = 0; k <= halfSteps; k++) {
            for (int sg = -1; sg <= 1; sg += 2) {
                float a = preferred + sg * ROTATION_STEP * k;
                while (a < 0.0F) a += 360.0F;
                while (a >= 360.0F) a -= 360.0F;
                if (canPlaceA750(w, x, y, z, a)) return a;
                if (k == 0) break;
            }
        }
        return -1.0F;
    }

    public static boolean canPlaceA750(World w, int x, int y, int z, float angle) {
        if (!solidBelow(w, x, y - 1, z)) return false;
        for (int idx = -1; idx <= 1; idx++) {
            double[] c = a750TowerCentre(angle, idx);
            int gx = (int) Math.round(c[0]);
            int gz = (int) Math.round(c[1]);
            if (!solidBelow(w, x + gx, y - 1, z + gz)) return false;
            int maxH = a750TowerHeight(idx);
            for (int dy = 0; dy < maxH; dy++) {
                if (y + dy >= 256) return false;
                for (int[] cell : a750Cells(angle, idx, dy)) {
                    if (idx == 0 && dy == 0 && cell[0] == 0 && cell[1] == 0) continue;
                    if (!freeCell(w, x + cell[0], y + dy, z + cell[1])) return false;
                }
            }
        }
        return true;
    }

    public static void buildA750(World w, int x, int y, int z, float angle) {
        for (int idx = -1; idx <= 1; idx++) {
            int maxH = a750TowerHeight(idx);
            for (int dy = 0; dy < maxH; dy++) {
                for (int[] cell : a750Cells(angle, idx, dy)) {
                    if (idx == 0 && dy == 0 && cell[0] == 0 && cell[1] == 0) continue;
                    setDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
                }
            }
        }
        ejectEntities(w, x, y, z);
    }

    public static void removeA750(World w, int x, int y, int z, float angle) {
        for (int idx = -1; idx <= 1; idx++) {
            int maxH = a750TowerHeight(idx);
            for (int dy = 0; dy < maxH; dy++) {
                for (int[] cell : a750Cells(angle, idx, dy)) {
                    if (idx == 0 && dy == 0 && cell[0] == 0 && cell[1] == 0) continue;
                    removeOwnDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
                }
            }
        }
    }

    // --- Окрема щогла 750 кВ (одна фаза): та сама вежа, що середня в анкерно-кутовій, але без вимоги рівного майданчика

    /** Місце вільне, якщо під майстром є опора й вільна шахта над ним; решта клітинок біля основи може бути в рельєфі. */
    public static boolean canPlaceS750(World w, int x, int y, int z, int towerIdx) {
        if (!solidBelow(w, x, y - 1, z)) return false;
        int maxH = a750TowerHeight(towerIdx);
        if (y + maxH >= 256) return false;
        for (int dy = 1; dy < maxH; dy++) {
            if (!freeCell(w, x, y + dy, z)) return false;
        }
        return true;
    }

    /** Ставить dummy-блоки лише у вільні клітинки: те, що вже зайняте схилом, пропускається. */
    public static void buildS750(World w, int x, int y, int z, float angle, int towerIdx) {
        int maxH = a750TowerHeight(towerIdx);
        for (int dy = 0; dy < maxH; dy++) {
            for (int[] cell : a750Cells(angle, 0, dy)) {
                if (dy == 0 && cell[0] == 0 && cell[1] == 0) continue;
                if (!freeCell(w, x + cell[0], y + dy, z + cell[1])) continue;
                setDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
            }
        }
        ejectEntities(w, x, y, z);
    }

    public static void removeS750(World w, int x, int y, int z, float angle, int towerIdx) {
        int maxH = a750TowerHeight(towerIdx);
        for (int dy = 0; dy < maxH; dy++) {
            for (int[] cell : a750Cells(angle, 0, dy)) {
                if (dy == 0 && cell[0] == 0 && cell[1] == 0) continue;
                removeOwnDummy(w, x + cell[0], y + dy, z + cell[1], x, y, z);
            }
        }
    }
}
