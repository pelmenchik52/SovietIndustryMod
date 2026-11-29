package com.sovietindustry.tileentities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.hbm.blocks.BlockDummyable;
import com.sovietindustry.blocks.BlockCraneController;
import com.sovietindustry.blocks.BlockCraneRail;
import com.sovietindustry.blocks.BlockLepDummy;
import com.sovietindustry.cargo.BlockPackerRegistry;
import com.sovietindustry.cargo.CargoRegistry;
import com.sovietindustry.crane.PortCraneKin;
import com.sovietindustry.entity.EntityPortCraneSeat;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

/**
 * Контролер портового (портального стрілового) крана.
 *
 * Колія та сканування такі самі, як у козлового крана: контролер ставиться десь між двома лініями рейок
 * Crane Rail на рівні рейок, а кран сам стає по центру між ними й їздить уздовж колії. Портал стоїть на
 * чотирьох ногах (по дві на кожній рейці), вагони проходять під ним. Над порталом на підшипнику крутиться
 * поворотна частина: колона з кабіною, машинне відділення, стріла з хоботом, оттяжка й противага.
 *
 * Координати стану:
 *   s     положення осі крана вздовж колії в клітинках від контролера (як у козлового крана);
 *   phi   кут повороту надбудови в градусах: 0 = стріла вздовж +колії, 90 = стріла впоперек у бік railPlus;
 *         зростання кута це поворот за годинниковою стрілкою, якщо дивитись зверху;
 *   theta кут стріли до горизонталі (див. PortCraneKin), чим більший, тим менший виліт;
 *   hy    висота нижньої точки гака над низом рейкового блока (може бути й від'ємною: вантаж унизу, під причалом).
 *
 * Керування швидкісне: гравець у кабіні тримає клавіші, пульт (клієнт) шле напрями по осях, а сервер і клієнт
 * однаково інтегрують рух. Сервер перевіряє зіткнення гака (або вантажу на ньому) з блоками й сам зупиняє вісь.
 */
public class TileEntityPortCrane extends TileEntity {

    public static final int MIN_SPAN = 8;
    public static final int MAX_SPAN = 40;
    public static final int MIN_LEN = 13;
    public static final int MAX_LEN = 64;

    /** Ноги портала: центр ноги біля коліс і біля платформи (вздовж колії), півсторони перерізу внизу. */
    public static final double FOOT_X = 4.3D;
    public static final double TOP_X = 3.3D;
    public static final double LEG_HALF_X = 0.95D;
    public static final double LEG_HALF_Z = 0.7D;
    /** Низ ноги над рейковим блоком, висота коліна (центр нижнього ригеля воріт) і верх ноги під платформою. */
    public static final double LEG_BASE_Y = 0.8D;
    public static final double KNEE_Y = 6.8D;
    public static final double LEG_TOP_Y = PortCraneKin.PLAT - 1.2D;
    /** Наскільки коліно ноги виходить убік за вісь рейки. */
    public static final double KNEE_OUT = 0.6D;
    private static final double FOOT_MARGIN = 0.4D;

    /** Скільки кроків без команд від кабіни, після яких кран сам зупиняється (команди йдуть кожні 10 тактів). */
    private static final int REMOTE_TIMEOUT = 30;
    private static final double EPS = 0.001D;
    private static final double CARGO_REACH = 3.0D;

    public static final double SPEED_S = 0.10D;
    public static final double SPEED_PHI = 0.60D;
    public static final double SPEED_THETA = 0.25D;
    public static final double SPEED_H = 0.15D;

    /** Від верху гака (низ троса) до його нижньої точки. */
    public static final double HOOK_TIP_DROP = 1.05D;
    /** Мінімальна довжина троса від кінця хобота до верху гака. */
    public static final double ROPE_MIN = 1.5D;
    /** Найнижча точка гака над рейкою (під причал можна опустити на 15 блоків). */
    public static final double HOOK_Y_MIN = -15.0D;

    /** Місце оператора в обертовій системі: відстань уперед від осі й висота підлоги кабіни над платформою. */
    public static final double SEAT_U = 2.6D;
    public static final double CAB_FLOOR_V = 0.45D;

    public static final int DEFAULT_COLOR = 0xFAC814;

    private static final int[] DYE_COLORS = {
        0x2B2B2B, 0xB3312C, 0x3B7A1A, 0x6B4226, 0x2C3FB5, 0x7B2FBE, 0x2E8FA8, 0xABABAB,
        0x5A5A5A, 0xD88198, 0x41CD34, DEFAULT_COLOR, 0x6689D3, 0xC354CD, 0xEB8844, 0xF0F0F0 };

    private static final int[] DX = { 1, 0, -1, 0 };
    private static final int[] DZ = { 0, 1, 0, -1 };

    // ------------------------------------------------------------ стан (зберігається й синхронізується)

    public boolean assembled = false;
    /** 0 = +X, 1 = +Z, 2 = -X, 3 = -Z. */
    public int dir = 0;
    public int length = 0;
    public int trackStart = 0;
    public int railPlus = MIN_SPAN / 2;
    public int railMinus = MIN_SPAN / 2;

    /** Колір кабіни, машинного відділення й противаги. Ноги, портал і стріла завжди сірі. */
    public int color = DEFAULT_COLOR;

    public double s = 6.0D;
    public double phi = 90.0D;
    public double theta = PortCraneKin.THETA_DEFAULT;
    public double hy = 2.0D;

    /** Напрями руху по осях: -1, 0, +1. Синхронізуються, клієнт повторює той самий рух. */
    public int vTravel = 0, vSlew = 0, vLuff = 0, vHoist = 0;

    /** Значення на попередньому такті для плавного рендера (лише клієнт). */
    public double prevS = 6.0D, prevPhi = 90.0D, prevTheta = PortCraneKin.THETA_DEFAULT, prevHy = 2.0D;

    public boolean carrying = false;
    public String carryName = "";
    public int carryMeta = 0;
    private NBTTagCompound carryTag = null;
    public boolean cargoOver = false;
    private final List<ItemStack> carryDrops = new ArrayList<ItemStack>();

    private int tickCounter = 0;
    private int syncCounter = 0;

    private boolean remoteActive = false;
    private int lastSlew = 0, lastLuff = 0, lastTravel = 0, lastHoist = 0;
    private long lastCmdTick = 0L;

    /** Сутність-сидіння оператора (лише сервер, не зберігається). */
    private int seatEntityId = -1;

    // ------------------------------------------------------------ розміри (спільні з моделлю)

    public int span() {
        return railPlus + railMinus;
    }

    public double centerOffset() {
        return (railPlus - railMinus) * 0.5D;
    }

    /** Скільки кран займає вздовж колії від своєї осі в один бік. */
    public static double halfFoot() {
        return FOOT_X + LEG_HALF_X + FOOT_MARGIN;
    }

    /** Півширина верху портала (платформи) впоперек колії: ноги знизу розходяться до коліна, а вгору сходяться. */
    public static double topZ(double gauge) {
        return Math.max(2.4D, gauge * 0.62D + 0.4D);
    }

    /** Центр ноги вздовж колії на висоті y (нога трохи нахилена до центру вгору). */
    public static double legX(double y) {
        double f = (y - LEG_BASE_Y) / (LEG_TOP_Y - LEG_BASE_Y);
        return FOOT_X + (TOP_X - FOOT_X) * Math.max(0.0D, Math.min(1.0D, f));
    }

    /**
     * Центр ноги впоперек колії (додатній бік) на висоті y: біля коліс на осі рейки, до коліна виходить убік,
     * далі до платформи сходиться (як на кресленні крана «Кондор»).
     */
    public static double legZ(double y, double gauge) {
        double kz = gauge + KNEE_OUT;
        if (y <= KNEE_Y) {
            double f = Math.max(0.0D, (y - LEG_BASE_Y) / (KNEE_Y - LEG_BASE_Y));
            return gauge + (kz - gauge) * f;
        }
        double f = Math.min(1.0D, (y - KNEE_Y) / (LEG_TOP_Y - KNEE_Y));
        return kz + (topZ(gauge) - kz) * f;
    }

    public int legReach() {
        return (int) Math.ceil(LEG_HALF_Z + KNEE_OUT - 0.2D);
    }

    public double minS() {
        return trackStart + Math.ceil(halfFoot() - 0.5D);
    }

    public double maxS() {
        return Math.max(minS(), trackStart + Math.floor(length - 0.5D - halfFoot()));
    }

    /** Найвища точка гака для заданого кута стріли: трос не коротший за мінімум. */
    public static double hyMax(double th) {
        return PortCraneKin.tipHeight(th) - HOOK_TIP_DROP - ROPE_MIN;
    }

    private double hyMin() {
        return Math.max(HOOK_Y_MIN, 1.0D - yCoord);
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    // ------------------------------------------------------------ перетворення координат

    /** Світова X точки (mx вздовж колії від осі крана, mz впоперек колії від осі крана) при положенні s. */
    private double worldX(double ts, double mx, double mz) {
        return xCoord + 0.5D + DX[dir] * (ts + mx) + (-DZ[dir]) * (centerOffset() + mz);
    }

    private double worldZ(double ts, double mx, double mz) {
        return zCoord + 0.5D + DZ[dir] * (ts + mx) + DX[dir] * (centerOffset() + mz);
    }

    private double hookWorldX(double ts, double tphi, double ttheta) {
        double r = PortCraneKin.reach(ttheta);
        double a = Math.toRadians(tphi);
        return worldX(ts, r * Math.cos(a), r * Math.sin(a));
    }

    private double hookWorldZ(double ts, double tphi, double ttheta) {
        double r = PortCraneKin.reach(ttheta);
        double a = Math.toRadians(tphi);
        return worldZ(ts, r * Math.cos(a), r * Math.sin(a));
    }

    /** Місце оператора у світі: {x, y (підлога кабіни), z}. */
    public double[] seatFloorPos() {
        double a = Math.toRadians(phi);
        double mx = SEAT_U * Math.cos(a);
        double mz = SEAT_U * Math.sin(a);
        return new double[] { worldX(s, mx, mz), yCoord + PortCraneKin.PLAT + CAB_FLOOR_V, worldZ(s, mx, mz) };
    }

    /** Напрям, у який дивиться кабіна, як кут yaw Minecraft (0 = +Z, 90 = -X). */
    public float seatYaw() {
        double a = Math.toRadians(phi);
        double wx = Math.cos(a) * DX[dir] + Math.sin(a) * (-DZ[dir]);
        double wz = Math.cos(a) * DZ[dir] + Math.sin(a) * DX[dir];
        return (float) Math.toDegrees(Math.atan2(-wx, wz));
    }

    // ------------------------------------------------------------ тик

    private boolean anyMotion() {
        return vTravel != 0 || vSlew != 0 || vLuff != 0 || vHoist != 0;
    }

    @Override
    public void updateEntity() {
        if (worldObj == null) return;

        if (worldObj.isRemote) {
            prevS = s;
            prevPhi = phi;
            prevTheta = theta;
            prevHy = hy;
            if (assembled && anyMotion()) clientStep();
            return;
        }
        if (!assembled) return;

        if (carrying) {
            if (worldObj.getTotalWorldTime() % 5 == 0) {
                Block cb = getCarriedBlock();
                boolean over = cb != null && !cargoLoad(cb).isEmpty() && !findCargoTargets(yCoord + hy).isEmpty();
                if (over != cargoOver) {
                    cargoOver = over;
                    sync();
                }
            }
        } else if (cargoOver) {
            cargoOver = false;
            sync();
        }

        if (remoteActive && worldObj.getTotalWorldTime() - lastCmdTick > REMOTE_TIMEOUT) {
            applyAxes(0, 0, 0, 0);
        }

        if (anyMotion() && !remoteActive) {
            // кран завантажився з рухом, але керування немає (світ перезавантажили): зупиняємо
            vTravel = vSlew = vLuff = vHoist = 0;
            sync();
        }

        if (anyMotion()) {
            int a = vTravel, b = vSlew, c = vLuff, d = vHoist;
            serverStep();
            boolean changed = a != vTravel || b != vSlew || c != vLuff || d != vHoist;
            // Якщо сервер зупинив вісь (упор у блок чи межу), клієнт має про це дізнатися, інакше він поїде далі.
            if (changed || ++syncCounter % 60 == 0) sync();
        } else if (++tickCounter % 40 == 0) {
            doScan(false);
        }
    }

    /** Один крок руху на клієнті: ті самі швидкості й межі, але без перевірки зіткнень із блоками. */
    private void clientStep() {
        if (vTravel != 0) s = clamp(s + vTravel * SPEED_S, minS(), maxS());
        if (vSlew != 0) phi += vSlew * SPEED_PHI;
        if (vLuff != 0) theta = clamp(theta + vLuff * SPEED_THETA, PortCraneKin.THETA_MIN, PortCraneKin.THETA_MAX);
        if (vHoist != 0) hy += vHoist * SPEED_H;
        hy = clamp(hy, hyMin(), hyMax(theta));
    }

    /** Крок на сервері: кожна вісь перевіряється на зіткнення; якщо впирається, вісь зупиняється. */
    private void serverStep() {
        if (vSlew != 0) {
            double n = phi + vSlew * SPEED_PHI;
            if (hookBlocked(s, n, theta, hy) && !hookBlocked(s, phi, theta, hy)) {
                vSlew = 0;
            } else {
                phi = n;
            }
        }
        if (vLuff != 0) {
            double n = clamp(theta + vLuff * SPEED_THETA, PortCraneKin.THETA_MIN, PortCraneKin.THETA_MAX);
            double nhy = Math.min(hy, hyMax(n));
            if (n == theta) {
                vLuff = 0;
            } else if (hookBlocked(s, phi, n, nhy) && !hookBlocked(s, phi, theta, hy)) {
                vLuff = 0;
            } else {
                theta = n;
                hy = nhy;
            }
        }
        if (vTravel != 0) {
            double n = s + vTravel * SPEED_S;
            if (n < minS() || n > maxS()) {
                s = clamp(s, minS(), maxS());
                vTravel = 0;
            } else {
                int cell = (int) Math.floor(n + vTravel * halfFoot() + 0.5D);
                boolean trackOk = cell >= trackStart && cell < trackStart + length && findObstacle(cell) == null;
                boolean hookBlk = hookBlocked(n, phi, theta, hy) && !hookBlocked(s, phi, theta, hy);
                if (!trackOk || hookBlk) vTravel = 0; else s = n;
            }
        }
        if (vHoist != 0) {
            double lo = hyMin();
            double hi = hyMax(theta);
            double n = clamp(hy + vHoist * SPEED_H, lo, hi);
            if (n == hy) {
                vHoist = 0;
            } else if (hookBlocked(s, phi, theta, n) && !hookBlocked(s, phi, theta, hy)) {
                vHoist = 0;
            } else {
                hy = n;
            }
        }
    }

    /**
     * Чи входить гак (або блок на ньому: куб 1x1x1 під гаком) у тверді блоки при заданому положенні.
     * Без вантажу перевіряється лише клітинка під самою точкою гака. Незавантажений чанк вважається перешкодою.
     */
    private boolean hookBlocked(double ts, double tphi, double ttheta, double thy) {
        double wx = hookWorldX(ts, tphi, ttheta);
        double wz = hookWorldZ(ts, tphi, ttheta);
        double tip = yCoord + thy;
        double half = carrying ? 0.5D : 0.1D;
        double bottom = carrying ? tip - 1.0D : tip;
        int x0 = (int) Math.floor(wx - half + EPS);
        int x1 = (int) Math.floor(wx + half - EPS);
        int z0 = (int) Math.floor(wz - half + EPS);
        int z1 = (int) Math.floor(wz + half - EPS);
        int y0 = (int) Math.floor(bottom + EPS);
        int y1 = carrying ? (int) Math.floor(bottom + 1.0D - EPS) : y0;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) {
                    if (blocksAt(x, y, z)) return true;
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------ команди з кабіни (сервер)

    /**
     * Команда з кабіни. slew: поворот (+1 за годинниковою), luff: стріла (+1 виліт більше, тобто стріла
     * опускається), travel: кран уздовж колії (+1 від контролера), hoist: гак (+1 вгору). Нуль по осі зупиняє її.
     * action 1 це захопити або відпустити вантаж.
     */
    public void cabCommand(EntityPlayer player, int slew, int luff, int travel, int hoist, int action) {
        if (worldObj == null || worldObj.isRemote || !assembled) return;
        lastCmdTick = worldObj.getTotalWorldTime();
        if (action == 1) {
            if (carrying) release(player); else grab(player);
        }
        if (slew != lastSlew || luff != lastLuff || travel != lastTravel || hoist != lastHoist || action == 1) {
            applyAxes(slew, luff, travel, hoist);
        }
    }

    /** Те саме, але зупиняє всі осі (гравець вийшов із кабіни). */
    public void stopAll() {
        if (worldObj == null || worldObj.isRemote) return;
        if (anyMotion() || remoteActive) applyAxes(0, 0, 0, 0);
    }

    private void applyAxes(int slew, int luff, int travel, int hoist) {
        remoteActive = slew != 0 || luff != 0 || travel != 0 || hoist != 0;
        lastSlew = slew;
        lastLuff = luff;
        lastTravel = travel;
        lastHoist = hoist;
        // W (luff +1) збільшує виліт: кут стріли зменшується
        vSlew = slew;
        vLuff = -luff;
        vTravel = travel;
        vHoist = hoist;
        if (!anyMotion()) phi = wrapPhi(phi);
        sync();
    }

    private static double wrapPhi(double p) {
        double r = p % 360.0D;
        if (r > 180.0D) r -= 360.0D;
        if (r <= -180.0D) r += 360.0D;
        return r;
    }

    // ------------------------------------------------------------ сидіння оператора

    private EntityPortCraneSeat currentSeat() {
        if (seatEntityId < 0 || worldObj == null) return null;
        Entity e = worldObj.getEntityByID(seatEntityId);
        if (e instanceof EntityPortCraneSeat && !e.isDead) return (EntityPortCraneSeat) e;
        seatEntityId = -1;
        return null;
    }

    /** Відстань (квадрат) від точки до найближчого з місць, у які можна клацнути ПКМ, щоб сісти в кабіну. */
    public double pickDistanceSq(double px, double py, double pz) {
        double best = Double.MAX_VALUE;
        for (AxisAlignedBB b : pickBoxes()) {
            double dx = px < b.minX ? b.minX - px : (px > b.maxX ? px - b.maxX : 0.0D);
            double dy = py < b.minY ? b.minY - py : (py > b.maxY ? py - b.maxY : 0.0D);
            double dz = pz < b.minZ ? b.minZ - pz : (pz > b.maxZ ? pz - b.maxZ : 0.0D);
            best = Math.min(best, dx * dx + dy * dy + dz * dz);
        }
        return best;
    }

    /** Гравець сідає в кабіну. Викликається на сервері. */
    public void enter(EntityPlayer player) {
        if (worldObj == null || worldObj.isRemote || player == null) return;
        if (!assembled) {
            player.addChatMessage(new ChatComponentTranslation("msg.portcrane.notAssembled"));
            return;
        }
        if (player.ridingEntity != null) return;
        EntityPortCraneSeat seat = currentSeat();
        if (seat != null && seat.riddenByEntity != null && seat.riddenByEntity != player) {
            player.addChatMessage(new ChatComponentTranslation("msg.portcrane.occupied"));
            return;
        }
        if (seat == null) {
            seat = new EntityPortCraneSeat(worldObj, xCoord, yCoord, zCoord);
            double[] p = seatFloorPos();
            seat.setPosition(p[0], p[1] + EntityPortCraneSeat.RIDE_OFFSET, p[2]);
            seat.rotationYaw = seatYaw();
            seat.prevRotationYaw = seat.rotationYaw;
            worldObj.spawnEntityInWorld(seat);
            seatEntityId = seat.getEntityId();
        }
        player.mountEntity(seat);
        player.addChatMessage(new ChatComponentTranslation("msg.portcrane.hint"));
    }

    /** Безпечне місце для гравця, який вийшов із кабіни: біля рейки на землі. {x, y, z}. */
    public double[] exitPos() {
        double gauge = span() * 0.5D;
        double[][] cand = {
            { 0.0D, gauge + 2.0D }, { 0.0D, -gauge - 2.0D }, { FOOT_X + 3.0D, gauge + 2.0D }, { 0.0D, 0.0D } };
        for (double[] c : cand) {
            double wx = worldX(s, c[0], c[1]);
            double wz = worldZ(s, c[0], c[1]);
            int bx = (int) Math.floor(wx);
            int bz = (int) Math.floor(wz);
            for (int y = yCoord + 3; y >= yCoord - 3; y--) {
                if (!worldObj.blockExists(bx, y, bz)) break;
                boolean solidBelow = worldObj.getBlock(bx, y - 1, bz).getMaterial().blocksMovement();
                if (solidBelow && !blocksAt(bx, y, bz) && !blocksAt(bx, y + 1, bz)) {
                    return new double[] { wx, y + 0.05D, wz };
                }
            }
        }
        return new double[] { xCoord + 0.5D, yCoord + 1.05D, zCoord + 0.5D };
    }

    /** Місця, у які можна клацнути ПКМ (ноги, ригелі, платформа), у світових координатах. Для піка на клієнті й перевірки на сервері. */
    public List<AxisAlignedBB> pickBoxes() {
        List<AxisAlignedBB> out = new ArrayList<AxisAlignedBB>();
        double gauge = span() * 0.5D;
        double plat = PortCraneKin.PLAT;
        int n = 6;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int k = 0; k < n; k++) {
                    double ya = LEG_BASE_Y + (LEG_TOP_Y - LEG_BASE_Y) * k / n;
                    double yb = LEG_BASE_Y + (LEG_TOP_Y - LEG_BASE_Y) * (k + 1) / n;
                    double xa = legX(ya), xb = legX(yb);
                    double za = legZ(ya, gauge), zb = legZ(yb, gauge);
                    double x0 = Math.min(xa, xb) - LEG_HALF_X - 0.25D, x1 = Math.max(xa, xb) + LEG_HALF_X + 0.25D;
                    double z0 = Math.min(za, zb) - LEG_HALF_Z - 0.25D, z1 = Math.max(za, zb) + LEG_HALF_Z + 0.25D;
                    double yy0 = k == 0 ? 0.0D : ya;
                    out.add(worldBox(sx * x0, yy0, sz * z0, sx * x1, yb, sz * z1));
                }
            }
        }
        double tz = topZ(gauge);
        out.add(worldBox(-TOP_X - 1.2D, plat - 1.8D, -tz - 1.2D, TOP_X + 1.2D, plat, tz + 1.2D));
        for (int sx = -1; sx <= 1; sx += 2) {
            double xk = legX(KNEE_Y);
            out.add(worldBox(sx * (xk - 1.1D), KNEE_Y - 0.9D, -gauge - KNEE_OUT - 0.2D, sx * (xk + 1.1D), KNEE_Y + 0.9D, gauge + KNEE_OUT + 0.2D));
        }
        return out;
    }

    private AxisAlignedBB worldBox(double mx1, double y1, double mz1, double mx2, double y2, double mz2) {
        double xa = worldX(s, mx1, mz1), za = worldZ(s, mx1, mz1);
        double xb = worldX(s, mx2, mz2), zb = worldZ(s, mx2, mz2);
        return AxisAlignedBB.getBoundingBox(Math.min(xa, xb), yCoord + y1, Math.min(za, zb),
            Math.max(xa, xb), yCoord + y2, Math.max(za, zb));
    }

    // ------------------------------------------------------------ вантаж

    public Block getCarriedBlock() {
        if (!carrying) return null;
        Block b = Block.getBlockFromName(carryName);
        return (b == null || b == Blocks.air) ? null : b;
    }

    private int[] hookCell() {
        return new int[] { (int) Math.floor(hookWorldX(s, phi, theta)), (int) Math.floor(hookWorldZ(s, phi, theta)) };
    }

    private String liftProblem(World w, EntityPlayer player, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        if (b.isAir(w, x, y, z) || b.getMaterial().isLiquid()) return "There is nothing to lift under the hook";
        if (b instanceof BlockCraneRail) return "Crane rails cannot be lifted";
        if (b.getBlockHardness(w, x, y, z) < 0.0F) return "This block is unbreakable";
        if (b instanceof BlockCraneController || b instanceof com.sovietindustry.blocks.BlockPortCraneController
            || b instanceof BlockDummyable || b instanceof BlockLepDummy
            || w.getTileEntity(x, y, z) instanceof TileEntityLepPylon) {
            return "Multiblock parts cannot be lifted (they would break the structure)";
        }
        if (Block.getIdFromBlock(b) == 0 || Block.blockRegistry.getNameForObject(b) == null) return "This block cannot be lifted";
        if (!w.canMineBlock(player, x, y, z)) return "You cannot lift blocks here (protected area)";
        return null;
    }

    /** Захоплення блока, що лежить просто під гаком. Блок знімається зі світу й чіпляється на гак. */
    private void grab(EntityPlayer player) {
        double tip = yCoord + hy;
        int[] cell = hookCell();
        int top = (int) Math.floor(tip - EPS);
        int found = Integer.MIN_VALUE;
        for (int y = top; y >= top - 1; y--) {
            Block b = worldObj.getBlock(cell[0], y, cell[1]);
            if (!b.isAir(worldObj, cell[0], y, cell[1])) {
                found = y;
                break;
            }
        }
        if (found == Integer.MIN_VALUE) {
            msg(player, EnumChatFormatting.YELLOW, "Nothing to lift: lower the hook onto a block");
            return;
        }
        if (tip - (found + 1) > 0.6D) {
            msg(player, EnumChatFormatting.YELLOW, "The hook is too high above the block: lower it until it touches the block");
            return;
        }
        String problem = liftProblem(worldObj, player, cell[0], found, cell[1]);
        if (problem != null) {
            msg(player, EnumChatFormatting.RED, problem);
            return;
        }

        // Гак стає точно над центром клітинки (інакше вантаж зачіпав би сусідні блоки): рахуємо поворот і виліт.
        double axisX = worldX(s, 0.0D, 0.0D);
        double axisZ = worldZ(s, 0.0D, 0.0D);
        double wx = cell[0] + 0.5D - axisX;
        double wz = cell[1] + 0.5D - axisZ;
        double mx = wx * DX[dir] + wz * DZ[dir];
        double mz = wx * (-DZ[dir]) + wz * DX[dir];
        double r = Math.sqrt(mx * mx + mz * mz);
        if (r < PortCraneKin.minReach() - 0.3D || r > PortCraneKin.maxReach() + 0.3D) {
            msg(player, EnumChatFormatting.RED, "The block is at the very edge of the crane's reach");
            return;
        }
        double nphi = Math.toDegrees(Math.atan2(mz, mx));
        while (nphi - phi > 180.0D) nphi -= 360.0D;
        while (nphi - phi < -180.0D) nphi += 360.0D;
        double ntheta = PortCraneKin.thetaForReach(clamp(r, PortCraneKin.minReach(), PortCraneKin.maxReach()));

        Block b = worldObj.getBlock(cell[0], found, cell[1]);
        carryMeta = worldObj.getBlockMetadata(cell[0], found, cell[1]);
        carryName = Block.blockRegistry.getNameForObject(b);
        carryTag = null;
        carryDrops.clear();
        TileEntity te = worldObj.getTileEntity(cell[0], found, cell[1]);
        if (te != null) {
            carryTag = new NBTTagCompound();
            te.writeToNBT(carryTag);
            carryDrops.addAll(BlockPackerRegistry.pack(b, carryMeta, te));
            if (worldObj.getBlock(cell[0], found, cell[1]) == b) {
                TileEntity left = worldObj.getTileEntity(cell[0], found, cell[1]);
                if (left instanceof IInventory) {
                    IInventory inv = (IInventory) left;
                    for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, null);
                }
                if (left != null) worldObj.removeTileEntity(cell[0], found, cell[1]);
            }
        }
        if (worldObj.getBlock(cell[0], found, cell[1]) == b) {
            worldObj.setBlock(cell[0], found, cell[1], Blocks.air, 0, 3);
        }
        carrying = true;
        phi = nphi;
        theta = ntheta;
        sync();
    }

    /**
     * Відпускає вантаж у клітинку, де він висить. Якщо під нею повітря, блок опускається до першої опори.
     * Якщо під вантажем вагон з інвентарем, вантаж кладеться в нього.
     */
    private void release(EntityPlayer player) {
        Block b = getCarriedBlock();
        if (b == null) {
            carrying = false;
            sync();
            return;
        }
        double tip = yCoord + hy;
        int[] cell = hookCell();
        List<Entity> targets = findCargoTargets(tip);
        if (!targets.isEmpty()) {
            List<ItemStack> load = cargoLoad(b);
            if (load.isEmpty()) {
                msg(player, EnumChatFormatting.RED, b.getLocalizedName() + " stores data and gave no items when broken (no packer for it), so it cannot be loaded into a wagon");
                return;
            }
            for (Entity e : targets) {
                if (CargoRegistry.canAccept(e, load)) {
                    for (ItemStack st : load) CargoRegistry.insert(e, st);
                    clearLoad();
                    sync();
                    return;
                }
            }
            msg(player, EnumChatFormatting.YELLOW, "The wagon is full");
            return;
        }
        if (hasCartWithoutStorage(tip)) {
            msg(player, EnumChatFormatting.RED, "This wagon has no storage (a plain minecart cannot hold items). Use a wagon with an inventory");
            return;
        }
        int y = (int) Math.round(tip - 1.0D);
        if (!isFreeForBlock(cell[0], y, cell[1])) {
            msg(player, EnumChatFormatting.YELLOW, "There is no free space to put the load here");
            return;
        }
        if (!worldObj.canMineBlock(player, cell[0], y, cell[1])) {
            msg(player, EnumChatFormatting.RED, "You cannot place blocks here (protected area)");
            return;
        }
        while (y > 0 && isFreeForBlock(cell[0], y - 1, cell[1])) y--;
        worldObj.setBlock(cell[0], y, cell[1], b, carryMeta, 3);
        if (carryTag != null) {
            TileEntity te = worldObj.getTileEntity(cell[0], y, cell[1]);
            if (te != null) {
                carryTag.setInteger("x", cell[0]);
                carryTag.setInteger("y", y);
                carryTag.setInteger("z", cell[1]);
                te.readFromNBT(carryTag);
                te.markDirty();
                worldObj.markBlockForUpdate(cell[0], y, cell[1]);
            }
        }
        clearLoad();
        sync();
    }

    private List<ItemStack> cargoLoad(Block b) {
        List<ItemStack> load = new ArrayList<ItemStack>();
        if (!carryDrops.isEmpty()) {
            for (ItemStack st : carryDrops) load.add(st.copy());
        } else if (carryTag == null) {
            Item item = Item.getItemFromBlock(b);
            if (item != null) load.add(new ItemStack(item, 1, b.damageDropped(carryMeta)));
        }
        return load;
    }

    private void clearLoad() {
        carrying = false;
        carryName = "";
        carryMeta = 0;
        carryTag = null;
        carryDrops.clear();
    }

    private AxisAlignedBB cargoZone(double tip) {
        double bottom = tip - 1.0D;
        double wx = hookWorldX(s, phi, theta);
        double wz = hookWorldZ(s, phi, theta);
        return AxisAlignedBB.getBoundingBox(wx - 0.9D, bottom - CARGO_REACH, wz - 0.9D, wx + 0.9D, bottom + 1.0D, wz + 0.9D);
    }

    @SuppressWarnings("unchecked")
    private List<Entity> entitiesInZone(double tip) {
        AxisAlignedBB zone = cargoZone(tip);
        double cx = (zone.minX + zone.maxX) * 0.5D;
        double cz = (zone.minZ + zone.maxZ) * 0.5D;
        List<Entity> result = new ArrayList<Entity>();
        for (Object o : worldObj.getEntitiesWithinAABB(Entity.class, zone.expand(3.0D, 0.0D, 3.0D))) {
            Entity e = (Entity) o;
            if (e.isDead || e instanceof EntityPortCraneSeat || e instanceof EntityPlayer) continue;
            boolean hit = e.boundingBox != null && e.boundingBox.intersectsWith(zone);
            if (!hit) {
                double dx = e.posX - cx;
                double dz = e.posZ - cz;
                hit = dx * dx + dz * dz <= 1.5D * 1.5D && e.posY >= zone.minY && e.posY <= zone.maxY;
            }
            if (hit) result.add(e);
        }
        return result;
    }

    private boolean hasCartWithoutStorage(double tip) {
        for (Entity e : entitiesInZone(tip)) {
            if (e instanceof net.minecraft.entity.item.EntityMinecart) return true;
        }
        return false;
    }

    private List<Entity> findCargoTargets(double tip) {
        List<Entity> result = new ArrayList<Entity>();
        for (Entity e : entitiesInZone(tip)) {
            if (CargoRegistry.canHandle(e)) result.add(e);
        }
        final double ref = tip - 1.0D;
        Collections.sort(result, new Comparator<Entity>() {
            @Override
            public int compare(Entity a, Entity b) {
                double ya = a.boundingBox != null ? a.boundingBox.maxY : a.posY;
                double yb = b.boundingBox != null ? b.boundingBox.maxY : b.posY;
                return Double.compare(Math.abs(ya - ref), Math.abs(yb - ref));
            }
        });
        return result;
    }

    private boolean isFreeForBlock(int x, int y, int z) {
        if (y < 0 || y >= 256 || !worldObj.blockExists(x, y, z)) return false;
        Block c = worldObj.getBlock(x, y, z);
        return c.isAir(worldObj, x, y, z) || c.getMaterial().isReplaceable();
    }

    /** Викидає вантаж предметом, коли контролер ламають. */
    public void dropCarried() {
        if (worldObj == null || worldObj.isRemote || !carrying) return;
        if (!carryDrops.isEmpty()) {
            for (ItemStack st : carryDrops) {
                worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 1.0D, zCoord + 0.5D, st.copy()));
            }
        } else {
            Block b = getCarriedBlock();
            if (b != null) b.dropBlockAsItem(worldObj, xCoord, yCoord, zCoord, carryMeta, 0);
        }
        clearLoad();
    }

    /** Перефарбовує кабіну й противагу за пошкодженням предмета-фарби (meta 0-15). */
    public void paint(int dyeDamage) {
        color = DYE_COLORS[dyeDamage & 15];
        sync();
    }

    // ------------------------------------------------------------ сканування колії

    public void rescan(EntityPlayer player) {
        String err = doScan(true);
        if (err != null) {
            msg(player, EnumChatFormatting.RED, err);
        } else {
            msg(player, EnumChatFormatting.GREEN, "Port crane track found: " + (span() - 1) + " free blocks between the rails, "
                + length + " blocks long. Right click the crane's legs with an empty hand to enter the cab, with a dye to repaint the cab");
        }
    }

    private static void msg(EntityPlayer p, EnumChatFormatting color, String text) {
        if (p != null) p.addChatMessage(new ChatComponentText(color + text));
    }

    private String doScan(boolean full) {
        int bestDir = -1;
        int bestLen = 0;
        int bestBack = 0;
        int bestPlus = 0;
        int bestMinus = 0;
        for (int d = 0; d < 4; d++) {
            int[] pm = findRails(d);
            if (pm == null) continue;
            int fwd = trackLength(d, pm[0], pm[1]);
            int back = trackBack(d, pm[0], pm[1], MAX_LEN - fwd);
            int len = fwd + back;
            if (len > bestLen) {
                bestLen = len;
                bestBack = back;
                bestDir = d;
                bestPlus = pm[0];
                bestMinus = pm[1];
            }
        }
        if (bestLen < MIN_LEN) {
            disassemble();
            return "No crane track. Put this block anywhere between two lines of crane rails (it does not have to be in the "
                + "middle), at the same level as the rails, with " + (MIN_SPAN - 1) + " to " + (MAX_SPAN - 1)
                + " free blocks between the rails (the rails themselves are not counted), at least " + MIN_LEN + " blocks long";
        }
        int need = Math.max(MIN_LEN, (int) Math.ceil(2.0D * halfFoot() + 1.0D));
        if (bestLen < need) {
            disassemble();
            return "The track is too short for the port crane: need at least " + need + " blocks of track, found " + bestLen;
        }

        int oldDir = dir;
        int oldLen = length;
        int oldStart = trackStart;
        int oldPlus = railPlus;
        int oldMinus = railMinus;
        boolean wasAssembled = assembled;
        dir = bestDir;
        length = bestLen;
        trackStart = -bestBack;
        railPlus = bestPlus;
        railMinus = bestMinus;

        if (full) {
            for (int k = trackStart; k < trackStart + length; k++) {
                int[] bad = findObstacle(k);
                if (bad != null) {
                    disassemble();
                    return "Crane is blocked at " + bad[0] + ", " + bad[1] + ", " + bad[2]
                        + ": keep the space of the legs, the gate beam and the platform (up to " + (int) PortCraneKin.PLAT + " blocks high) free";
                }
            }
            alignRails();
        }

        assembled = true;
        boolean changed = !wasAssembled || oldDir != dir || oldLen != length || oldStart != trackStart || oldPlus != railPlus || oldMinus != railMinus;
        s = clamp(s, minS(), maxS());
        hy = clamp(hy, hyMin(), hyMax(theta));
        if (changed || full) sync();
        return null;
    }

    private void disassemble() {
        if (!assembled && !anyMotion()) return;
        assembled = false;
        vTravel = vSlew = vLuff = vHoist = 0;
        sync();
    }

    private int[] findRails(int d) {
        int lx = -DZ[d];
        int lz = DX[d];
        int plus = -1;
        int minus = -1;
        for (int g = 1; g < MAX_SPAN; g++) {
            if (plus < 0 && isRail(xCoord + lx * g, yCoord, zCoord + lz * g)) plus = g;
            if (minus < 0 && isRail(xCoord - lx * g, yCoord, zCoord - lz * g)) minus = g;
            if (plus >= 0 && minus >= 0) break;
        }
        if (plus < 0 || minus < 0) return null;
        int sp = plus + minus;
        if (sp < MIN_SPAN || sp > MAX_SPAN) return null;
        return new int[] { plus, minus };
    }

    private int trackLength(int d, int plus, int minus) {
        int lx = -DZ[d];
        int lz = DX[d];
        int len = 0;
        for (int k = 0; k < MAX_LEN; k++) {
            int bx = xCoord + DX[d] * k;
            int bz = zCoord + DZ[d] * k;
            if (!isRail(bx + lx * plus, yCoord, bz + lz * plus)) break;
            if (!isRail(bx - lx * minus, yCoord, bz - lz * minus)) break;
            len++;
        }
        return len;
    }

    private int trackBack(int d, int plus, int minus, int limit) {
        int lx = -DZ[d];
        int lz = DX[d];
        int len = 0;
        for (int k = 1; k <= limit; k++) {
            int bx = xCoord - DX[d] * k;
            int bz = zCoord - DZ[d] * k;
            if (!isRail(bx + lx * plus, yCoord, bz + lz * plus)) break;
            if (!isRail(bx - lx * minus, yCoord, bz - lz * minus)) break;
            len++;
        }
        return len;
    }

    private boolean isRail(int x, int y, int z) {
        return worldObj.blockExists(x, y, z) && worldObj.getBlock(x, y, z) instanceof BlockCraneRail;
    }

    private void alignRails() {
        int axis = (dir & 1) == 0 ? 0 : 1;
        int lx = -DZ[dir];
        int lz = DX[dir];
        for (int k = trackStart; k < trackStart + length; k++) {
            int bx = xCoord + DX[dir] * k;
            int bz = zCoord + DZ[dir] * k;
            for (int side = -1; side <= 1; side += 2) {
                int lat = side > 0 ? railPlus : -railMinus;
                int rx = bx + lx * lat;
                int rz = bz + lz * lat;
                if (worldObj.getBlockMetadata(rx, yCoord, rz) != axis) {
                    worldObj.setBlockMetadataWithNotify(rx, yCoord, rz, axis, 2);
                }
            }
        }
    }

    /**
     * Перевіряє «переріз» крана в клітинці k вздовж колії: стовпи ніг біля обох рейок, верхні частини ніг, що
     * сходяться до платформи, ригель воріт на коліні й ряд платформи. Надбудова крутиться вільно: її не
     * перевіряємо, стріла проходить крізь споруди. Незавантажений чанк вважається перешкодою.
     */
    private int[] findObstacle(int k) {
        int lx = -DZ[dir];
        int lz = DX[dir];
        int bx = xCoord + DX[dir] * k;
        int bz = zCoord + DZ[dir] * k;
        int kneeCell = yCoord + (int) KNEE_Y;
        int platTop = yCoord + (int) PortCraneKin.PLAT - 1;
        double gauge = span() * 0.5D;
        int inward = (int) Math.ceil(gauge - topZ(gauge) + LEG_HALF_Z) + 1;

        for (int side = -1; side <= 1; side += 2) {
            int lat = side > 0 ? railPlus : -railMinus;
            // нижня частина ноги: біля рейки
            for (int off = -1; off <= legReach(); off++) {
                int o = side > 0 ? off : -off;
                int rx = bx + lx * (lat + o);
                int rz = bz + lz * (lat + o);
                for (int y = yCoord + 1; y < kneeCell; y++) {
                    if (blocksAt(rx, y, rz)) return new int[] { rx, y, rz };
                }
            }
            // верхня частина ноги: від коліна до платформи нога заходить усередину
            for (int off = -inward; off <= legReach(); off++) {
                int o = side > 0 ? off : -off;
                int rx = bx + lx * (lat + o);
                int rz = bz + lz * (lat + o);
                for (int y = kneeCell; y <= platTop; y++) {
                    if (blocksAt(rx, y, rz)) return new int[] { rx, y, rz };
                }
            }
        }
        // ригель воріт на коліні й платформа над усією шириною
        for (int off = -(railMinus + legReach()); off <= railPlus + legReach(); off++) {
            int rx = bx + lx * off;
            int rz = bz + lz * off;
            for (int y = kneeCell - 1; y <= kneeCell; y++) {
                if (blocksAt(rx, y, rz)) return new int[] { rx, y, rz };
            }
            if (blocksAt(rx, platTop, rz)) return new int[] { rx, platTop, rz };
        }
        return null;
    }

    private boolean blocksAt(int x, int y, int z) {
        if (!worldObj.blockExists(x, y, z)) return true;
        Block b = worldObj.getBlock(x, y, z);
        return b.getMaterial().blocksMovement();
    }

    // ------------------------------------------------------------ синхронізація

    private void sync() {
        markDirty();
        if (worldObj != null) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("assembled", assembled);
        tag.setInteger("dir", dir);
        tag.setInteger("length", length);
        tag.setInteger("trackStart", trackStart);
        tag.setInteger("railPlus", railPlus);
        tag.setInteger("railMinus", railMinus);
        tag.setInteger("color", color);
        tag.setDouble("s", s);
        tag.setDouble("phi", phi);
        tag.setDouble("theta", theta);
        tag.setDouble("hy", hy);
        tag.setInteger("vTravel", vTravel);
        tag.setInteger("vSlew", vSlew);
        tag.setInteger("vLuff", vLuff);
        tag.setInteger("vHoist", vHoist);
        tag.setBoolean("carrying", carrying);
        tag.setBoolean("cargoOver", cargoOver);
        tag.setString("carryName", carryName);
        tag.setInteger("carryMeta", carryMeta);
        if (carryTag != null) tag.setTag("carryTag", carryTag);
        if (!carryDrops.isEmpty()) {
            NBTTagList list = new NBTTagList();
            for (ItemStack st : carryDrops) {
                NBTTagCompound c = new NBTTagCompound();
                st.writeToNBT(c);
                list.appendTag(c);
            }
            tag.setTag("carryDrops", list);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        assembled = tag.getBoolean("assembled");
        dir = tag.getInteger("dir") & 3;
        length = tag.getInteger("length");
        trackStart = tag.getInteger("trackStart");
        railPlus = (int) clamp(tag.hasKey("railPlus") ? tag.getInteger("railPlus") : MIN_SPAN / 2, 1, MAX_SPAN - 1);
        railMinus = (int) clamp(tag.hasKey("railMinus") ? tag.getInteger("railMinus") : MIN_SPAN / 2, 1, MAX_SPAN - 1);
        color = tag.hasKey("color") ? tag.getInteger("color") : DEFAULT_COLOR;
        s = tag.getDouble("s");
        phi = tag.hasKey("phi") ? tag.getDouble("phi") : 90.0D;
        theta = tag.hasKey("theta") ? PortCraneKin.clampTheta(tag.getDouble("theta")) : PortCraneKin.THETA_DEFAULT;
        hy = tag.hasKey("hy") ? tag.getDouble("hy") : 2.0D;
        vTravel = (int) clamp(tag.getInteger("vTravel"), -1, 1);
        vSlew = (int) clamp(tag.getInteger("vSlew"), -1, 1);
        vLuff = (int) clamp(tag.getInteger("vLuff"), -1, 1);
        vHoist = (int) clamp(tag.getInteger("vHoist"), -1, 1);
        carrying = tag.getBoolean("carrying");
        cargoOver = tag.getBoolean("cargoOver");
        carryName = tag.getString("carryName");
        carryMeta = tag.getInteger("carryMeta");
        carryTag = tag.hasKey("carryTag") ? tag.getCompoundTag("carryTag") : null;
        carryDrops.clear();
        if (tag.hasKey("carryDrops")) {
            NBTTagList list = tag.getTagList("carryDrops", 10);
            for (int i = 0; i < list.tagCount(); i++) {
                ItemStack st = ItemStack.loadItemStackFromNBT(list.getCompoundTagAt(i));
                if (st != null) carryDrops.add(st);
            }
        }
        prevS = s;
        prevPhi = phi;
        prevTheta = theta;
        prevHy = hy;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        tag.removeTag("carryDrops");
        tag.removeTag("carryTag");
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readFromNBT(pkt.func_148857_g());
    }

    // ------------------------------------------------------------ рендер

    /** Рамка для рендера: уся колія з запасом на виліт стріли й висоту, щоб кран не зникав, коли контролер поза кадром. */
    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        if (!assembled) {
            return AxisAlignedBB.getBoundingBox(xCoord, yCoord, zCoord, xCoord + 1, yCoord + 1, zCoord + 1);
        }
        int sx = xCoord + DX[dir] * trackStart;
        int sz = zCoord + DZ[dir] * trackStart;
        int ex = xCoord + DX[dir] * (trackStart + length - 1);
        int ez = zCoord + DZ[dir] * (trackStart + length - 1);
        int pad = span() + 34;
        return AxisAlignedBB.getBoundingBox(
            Math.min(sx, ex) - pad, yCoord - 16, Math.min(sz, ez) - pad,
            Math.max(sx, ex) + pad + 1, yCoord + 42, Math.max(sz, ez) + pad + 1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 65536.0D;
    }
}
