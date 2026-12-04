package com.sovietindustry.tileentities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.hbm.blocks.BlockDummyable;
import com.hbm.lib.Library;
import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.blocks.BlockCraneController;
import com.sovietindustry.blocks.BlockCraneRail;
import com.sovietindustry.blocks.BlockLepDummy;
import com.sovietindustry.cargo.BlockPackerRegistry;
import com.sovietindustry.cargo.CargoRegistry;
import com.sovietindustry.crane.PortCraneKin;
import com.sovietindustry.entity.EntityPortCraneSeat;
import com.sovietindustry.items.ItemCraneAttachment;
import com.sovietindustry.network.PacketRequestPylonSync;

import api.hbm.energymk2.IBatteryItem;
import api.hbm.energymk2.IEnergyReceiverMK2;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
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
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Контролер портового (портального стрілового) крана «Кондор».
 */
public class TileEntityPortCrane extends TileEntity implements IEnergyReceiverMK2, IInventory {

    public static final int MIN_SPAN = 8;
    public static final int MAX_SPAN = 40;
    public static final int MIN_LEN = 13;
    public static final int MAX_LEN = 64;

    public static final double FOOT_X = 4.5D;
    public static final double TOP_X = 3.4D;
    public static final double LEG_HALF_X = 0.95D;
    public static final double LEG_HALF_Z = 0.72D;
    public static final double LEG_BASE_Y = 0.8D;
    public static final double KNEE_Y = 7.6D;
    public static final double LEG_TOP_Y = PortCraneKin.PLAT - 1.2D;
    public static final double KNEE_OUT = 0.65D;
    private static final double FOOT_MARGIN = 0.4D;

    private static final int REMOTE_TIMEOUT = 30;
    private static final double EPS = 0.001D;
    private static final double CARGO_REACH = 3.0D;

    public static final double SPEED_S = 0.10D;
    public static final double SPEED_PHI = 0.60D;
    public static final double SPEED_THETA = 0.25D;
    public static final double SPEED_H = 0.15D;

    public static final double HOOK_TIP_DROP = 1.05D;
    public static final double ROPE_MIN = 1.5D;
    public static final double HOOK_Y_MIN = -15.0D;

    public static final double SEAT_U = 2.85D;
    public static final double SEAT_W = 2.05D;
    public static final double CAB_FLOOR_V = 3.25D;

    public static final int DEFAULT_COLOR = 0xFAC814;

    /** Енергія: буфер 2.5M HE, витрата 7000 HE/с (350 HE/такт на вісь). */
    public static final long MAX_POWER = 2500000L;
    public static final long POWER_PER_AXIS_TICK = 350L;

    /** Насадки крана: 0 - лебідка, 1 - ківш (кластер 2x2x3), 2 - клешня. */
    public static final int ATT_WINCH = 0;
    public static final int ATT_BUCKET = 1;
    public static final int ATT_CLAW = 2;

    private static final int[] DYE_COLORS = {
        0x2B2B2B, 0xB3312C, 0x3B7A1A, 0x6B4226, 0x2C3FB5, 0x7B2FBE, 0x2E8FA8, 0xABABAB,
        0x5A5A5A, 0xD88198, 0x41CD34, DEFAULT_COLOR, 0x6689D3, 0xC354CD, 0xEB8844, 0xF0F0F0 };

    private static final int[] DX = { 1, 0, -1, 0 };
    private static final int[] DZ = { 0, 1, 0, -1 };

    public static class ClusterEntry {
        public final int dx, dy, dz;
        public final String blockName;
        public final int meta;

        public ClusterEntry(int dx, int dy, int dz, String blockName, int meta) {
            this.dx = dx;
            this.dy = dy;
            this.dz = dz;
            this.blockName = blockName;
            this.meta = meta;
        }

        public Block getBlock() {
            Block b = Block.getBlockFromName(blockName);
            return (b == null || b == Blocks.air) ? null : b;
        }
    }

    // ------------------------------------------------------------ стан

    public boolean assembled = false;
    public int dir = 0;
    public int length = 0;
    public int trackStart = 0;
    public int railPlus = MIN_SPAN / 2;
    public int railMinus = MIN_SPAN / 2;

    @SideOnly(Side.CLIENT)
    private int syncCooldown = 0;

    public int color = DEFAULT_COLOR;
    public int attachment = ATT_WINCH;

    public double s = 6.0D;
    public double phi = 90.0D;
    public double theta = PortCraneKin.THETA_DEFAULT;
    public double hy = 2.0D;

    public int vTravel = 0, vSlew = 0, vLuff = 0, vHoist = 0;
    public double prevS = 6.0D, prevPhi = 90.0D, prevTheta = PortCraneKin.THETA_DEFAULT, prevHy = 2.0D;

    public boolean carrying = false;
    public String carryName = "";
    public int carryMeta = 0;
    private NBTTagCompound carryTag = null;
    public boolean cargoOver = false;
    private final List<ItemStack> carryDrops = new ArrayList<ItemStack>();

    /** Кластер блоків для ковша (до 2x2x3 = 12 блоків). Синхронізується з клієнтом для рендера. */
    public final List<ClusterEntry> bucketBlocks = new ArrayList<ClusterEntry>();

    /** ID гравця, підхопленого клешнею (лише сервер). */
    private int grabbedPlayerId = -1;
    public String grabbedPlayerName = "";

    public boolean ghostValid = false;
    public int ghostX, ghostY, ghostZ;
    public String ghostWhy = "not computed yet";

    private int tickCounter = 0;
    private int syncCounter = 0;

    private boolean remoteActive = false;
    private int lastSlew = 0, lastLuff = 0, lastTravel = 0, lastHoist = 0;
    private long lastCmdTick = 0L;

    private int seatEntityId = -1;

    private long power = 0L;
    /** Слот 0: батарея; Слот 1: предмет насадки (ківш/клешня). */
    private final ItemStack[] slots = new ItemStack[2];
    private boolean loaded = true;
    private long lastNoPowerMsg = -1000L;

    // ------------------------------------------------------------ розміри

    public int span() {
        return railPlus + railMinus;
    }

    public double centerOffset() {
        return (railPlus - railMinus) * 0.5D;
    }

    public static double halfFoot() {
        return FOOT_X + LEG_HALF_X + FOOT_MARGIN;
    }

    public static double topZ(double gauge) {
        return Math.max(2.5D, gauge * 0.62D + 0.45D);
    }

    public static double legX(double y) {
        double f = (y - LEG_BASE_Y) / (LEG_TOP_Y - LEG_BASE_Y);
        return FOOT_X + (TOP_X - FOOT_X) * Math.max(0.0D, Math.min(1.0D, f));
    }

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

    public static double hyMax(double th) {
        return PortCraneKin.tipHeight(th) - HOOK_TIP_DROP - ROPE_MIN;
    }

    private double hyMin() {
        return Math.max(HOOK_Y_MIN, 1.0D - yCoord);
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    // ------------------------------------------------------------ координати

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

    public double[] seatFloorPos() {
        double a = Math.toRadians(phi);
        double mx = SEAT_U * Math.cos(a) - SEAT_W * Math.sin(a);
        double mz = SEAT_U * Math.sin(a) + SEAT_W * Math.cos(a);
        return new double[] { worldX(s, mx, mz), yCoord + PortCraneKin.PLAT + CAB_FLOOR_V, worldZ(s, mx, mz) };
    }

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
            if (!assembled) {
                if (syncCooldown <= 0) {
                    syncCooldown = 40;
                    SovietIndustryMod.network.sendToServer(new PacketRequestPylonSync(xCoord, yCoord, zCoord));
                } else {
                    syncCooldown--;
                }
            }
            prevS = s;
            prevPhi = phi;
            prevTheta = theta;
            prevHy = hy;
            if (assembled && anyMotion()) clientStep();
            updateGhost();
            return;
        }

        tickEnergy();
        updateAttachmentFromSlot();

        if (!assembled) return;

        // Утримання підхопленого гравця під клешнею
        if (grabbedPlayerId >= 0) {
            Entity e = worldObj.getEntityByID(grabbedPlayerId);
            if (e instanceof net.minecraft.entity.EntityLivingBase && !e.isDead) {
                net.minecraft.entity.EntityLivingBase gp = (net.minecraft.entity.EntityLivingBase) e;
                if (gp instanceof EntityPlayer && ((EntityPlayer) gp).isSneaking()) {
                    // Гравець може вирватися, натиснувши Shift
                    grabbedPlayerId = -1;
                    grabbedPlayerName = "";
                    clearLoad();
                    sync();
                } else {
                    double gx = hookWorldX(s, phi, theta);
                    double gz = hookWorldZ(s, phi, theta);
                    double gy = yCoord + hy - (gp instanceof EntityPlayer ? 1.9D : 0.2D + gp.height);
                    gp.setPositionAndUpdate(gx, gy, gz);
                    gp.motionX = 0.0D;
                    gp.motionY = 0.0D;
                    gp.motionZ = 0.0D;
                    gp.fallDistance = 0.0F;
                }
            } else {
                grabbedPlayerId = -1;
                grabbedPlayerName = "";
                clearLoad();
                sync();
            }
        }

        if (carrying && grabbedPlayerId < 0) {
            if (worldObj.getTotalWorldTime() % 5 == 0) {
                boolean over = !buildAllCargoDrops().isEmpty() && !findCargoTargets(yCoord + hy).isEmpty();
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
            vTravel = vSlew = vLuff = vHoist = 0;
            sync();
        }

        if (anyMotion()) {
            int a = vTravel, b = vSlew, c = vLuff, d = vHoist;
            serverStep();
            boolean changed = a != vTravel || b != vSlew || c != vLuff || d != vHoist;
            if (changed || ++syncCounter % 60 == 0) sync();
        } else if (++tickCounter % 40 == 0) {
            doScan(false);
        }
    }

    private void updateAttachmentFromSlot() {
        int next = ATT_WINCH;
        if (slots[1] != null && slots[1].getItem() instanceof ItemCraneAttachment) {
            next = ((ItemCraneAttachment) slots[1].getItem()).attachmentType;
        }
        if (next != attachment) {
            attachment = next;
            sync();
        }
    }

    private void clientStep() {
        if (vTravel != 0) s = clamp(s + vTravel * SPEED_S, minS(), maxS());
        if (vSlew != 0) phi += vSlew * SPEED_PHI;
        if (vLuff != 0) theta = clamp(theta + vLuff * SPEED_THETA, PortCraneKin.THETA_MIN, PortCraneKin.THETA_MAX);
        if (vHoist != 0) hy += vHoist * SPEED_H;
        hy = clamp(hy, hyMin(), hyMax(theta));
    }

    private void serverStep() {
        if (vSlew != 0) {
            if (power < POWER_PER_AXIS_TICK) {
                vSlew = 0;
            } else {
                double n = phi + vSlew * SPEED_PHI;
                if (hookBlocked(s, n, theta, hy) && !hookBlocked(s, phi, theta, hy)) {
                    vSlew = 0;
                } else {
                    phi = n;
                    power -= POWER_PER_AXIS_TICK;
                }
            }
        }
        if (vLuff != 0) {
            if (power < POWER_PER_AXIS_TICK) {
                vLuff = 0;
            } else {
                double n = clamp(theta + vLuff * SPEED_THETA, PortCraneKin.THETA_MIN, PortCraneKin.THETA_MAX);
                double nhy = Math.min(hy, hyMax(n));
                if (n == theta) {
                    vLuff = 0;
                } else if (hookBlocked(s, phi, n, nhy) && !hookBlocked(s, phi, theta, hy)) {
                    vLuff = 0;
                } else {
                    theta = n;
                    hy = nhy;
                    power -= POWER_PER_AXIS_TICK;
                }
            }
        }
        if (vTravel != 0) {
            if (power < POWER_PER_AXIS_TICK) {
                vTravel = 0;
            } else {
                double n = s + vTravel * SPEED_S;
                if (n < minS() || n > maxS()) {
                    s = clamp(s, minS(), maxS());
                    vTravel = 0;
                } else {
                    int cell = (int) Math.floor(n + vTravel * halfFoot() + 0.5D);
                    boolean trackOk = cell >= trackStart && cell < trackStart + length && findObstacle(cell) == null;
                    boolean hookBlk = hookBlocked(n, phi, theta, hy) && !hookBlocked(s, phi, theta, hy);
                    if (!trackOk || hookBlk) {
                        vTravel = 0;
                    } else {
                        s = n;
                        power -= POWER_PER_AXIS_TICK;
                    }
                }
            }
        }
        if (vHoist != 0) {
            if (power < POWER_PER_AXIS_TICK) {
                vHoist = 0;
            } else {
                double lo = hyMin();
                double hi = hyMax(theta);
                double n = clamp(hy + vHoist * SPEED_H, lo, hi);
                if (n == hy) {
                    vHoist = 0;
                } else if (hookBlocked(s, phi, theta, n) && !hookBlocked(s, phi, theta, hy)) {
                    vHoist = 0;
                } else {
                    hy = n;
                    power -= POWER_PER_AXIS_TICK;
                }
            }
        }
    }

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

    // ------------------------------------------------------------ команди з кабіни

    public void cabCommand(EntityPlayer player, int slew, int luff, int travel, int hoist, int action) {
        if (worldObj == null || worldObj.isRemote || !assembled) return;
        lastCmdTick = worldObj.getTotalWorldTime();
        if (action == 1) {
            if (carrying) release(player); else grab(player);
        }
        boolean wantsMove = slew != 0 || luff != 0 || travel != 0 || hoist != 0;
        if (wantsMove && power < POWER_PER_AXIS_TICK && worldObj.getTotalWorldTime() - lastNoPowerMsg > 40L) {
            lastNoPowerMsg = worldObj.getTotalWorldTime();
            msg(player, EnumChatFormatting.RED, "The crane has no power (needs 7,000 HE/s per active axis)");
        }
        if (slew != lastSlew || luff != lastLuff || travel != lastTravel || hoist != lastHoist || action == 1) {
            applyAxes(slew, luff, travel, hoist);
        }
    }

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

    // ------------------------------------------------------------ фільтр блоків для насадок

    public boolean canLiftWithAttachment(Block b, int meta) {
        if (b == null || b == Blocks.air) return false;
        if (attachment == ATT_WINCH) return true;

        String regName = Block.blockRegistry.getNameForObject(b);
        String nameLow = regName != null ? regName.toLowerCase() : "";
        String unlocLow = b.getUnlocalizedName() != null ? b.getUnlocalizedName().toLowerCase() : "";

        if (attachment == ATT_BUCKET) {
            // Пісок, червоний пісок та інші підвиди піску, земля (дерн, підзол та всі інші види), глина, гравій, кругляк, вугілля, буре вугілля NTM
            if (b == Blocks.sand || b == Blocks.gravel || b == Blocks.dirt || b == Blocks.grass
                || b == Blocks.clay || b == Blocks.cobblestone || b == Blocks.coal_block
                || b == Blocks.soul_sand || b == Blocks.mycelium || b == Blocks.farmland
                || b.getMaterial() == Material.sand || b.getMaterial() == Material.ground
                || b.getMaterial() == Material.grass || b.getMaterial() == Material.clay) {
                return true;
            }
            if (nameLow.contains("sand") || nameLow.contains("dirt") || nameLow.contains("gravel")
                || nameLow.contains("lignite") || nameLow.contains("brown_coal") || nameLow.contains("clay")
                || unlocLow.contains("sand") || unlocLow.contains("lignite") || unlocLow.contains("brown_coal")) {
                return true;
            }
            return false;
        }

        if (attachment == ATT_CLAW) {
            // Дерева (колоди), дошки, металобрухт NTM, залізний, діамантовий, смарагдовий і редстоун блоки
            if (b == Blocks.log || b == Blocks.log2 || b == Blocks.planks
                || b.getMaterial() == Material.wood
                || nameLow.contains("log") || nameLow.contains("plank") || nameLow.contains("wood")) {
                return true;
            }
            if (b == Blocks.iron_block || b == Blocks.diamond_block
                || b == Blocks.emerald_block || b == Blocks.redstone_block) {
                return true;
            }
            if (nameLow.contains("scrap") || unlocLow.contains("scrap")) {
                return true;
            }
            return false;
        }
        return false;
    }

    // ------------------------------------------------------------ вантаж (захоплення й вивантаження)

    public Block getCarriedBlock() {
        if (!carrying) return null;
        if (!bucketBlocks.isEmpty()) {
            return bucketBlocks.get(0).getBlock();
        }
        Block b = Block.getBlockFromName(carryName);
        return (b == null || b == Blocks.air) ? null : b;
    }

    /** Точка під гаком для сірого прицільного «привида» (клієнт): {x, висота низу гака, z}, з інтерполяцією. */
    public double[] aimPoint(float pt) {
        double dPhi = phi - prevPhi;
        double iPhi = Math.abs(dPhi) > 180.0D ? phi : prevPhi + dPhi * pt;
        double iS = prevS + (s - prevS) * pt;
        double iTh = prevTheta + (theta - prevTheta) * pt;
        double iHy = prevHy + (hy - prevHy) * pt;
        return new double[] { hookWorldX(iS, iPhi, iTh), yCoord + iHy, hookWorldZ(iS, iPhi, iTh) };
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
        if (!canLiftWithAttachment(b, w.getBlockMetadata(x, y, z))) {
            return "This attachment cannot lift " + b.getLocalizedName();
        }
        return null;
    }

    private void grab(EntityPlayer player) {
        double tip = yCoord + hy;

        // 1. Клешня може підхопити іншого гравця під собою
        if (attachment == ATT_CLAW) {
            double wx = hookWorldX(s, phi, theta);
            double wz = hookWorldZ(s, phi, theta);
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(wx - 1.3D, tip - 2.2D, wz - 1.3D, wx + 1.3D, tip + 0.5D, wz + 1.3D);
            List<?> players = worldObj.getEntitiesWithinAABB(EntityPlayer.class, box);
            for (Object o : players) {
                EntityPlayer target = (EntityPlayer) o;
                if (target != player && !target.isDead && target.ridingEntity == null) {
                    grabbedPlayerId = target.getEntityId();
                    grabbedPlayerName = target.getCommandSenderName();
                    carrying = true;
                    sync();
                    return;
                }
            }
            // 1b. ...або моба (босів не чіпаємо)
            List<?> mobs = worldObj.getEntitiesWithinAABB(net.minecraft.entity.EntityLivingBase.class, box);
            net.minecraft.entity.EntityLivingBase best = null;
            double bestD = Double.MAX_VALUE;
            for (Object o : mobs) {
                net.minecraft.entity.EntityLivingBase m = (net.minecraft.entity.EntityLivingBase) o;
                if (m instanceof EntityPlayer || m.isDead || m.ridingEntity != null || m.riddenByEntity != null) continue;
                if (m instanceof net.minecraft.entity.boss.IBossDisplayData) continue;
                double dx = m.posX - wx, dz = m.posZ - wz;
                double d = dx * dx + dz * dz;
                if (d < bestD) {
                    bestD = d;
                    best = m;
                }
            }
            if (best != null) {
                grabbedPlayerId = best.getEntityId();
                String nm = best.getCommandSenderName();
                grabbedPlayerName = (nm == null || nm.isEmpty()) ? "mob" : nm;
                carrying = true;
                sync();
                return;
            }
        }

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

        // 2. Режим ковша: забираємо кластер 2 (ширина) x 3 (довжина) x 2 (висота) = до 12 блоків
        if (attachment == ATT_BUCKET) {
            grabBucketCluster(player, cell[0], found, cell[1]);
            return;
        }

        // 2b. Клешня бере колоди рядом: пряма лінія до MAX_LOG_LINE блоків
        if (attachment == ATT_CLAW && isLogBlock(worldObj.getBlock(cell[0], found, cell[1]))) {
            grabLogLine(player, cell[0], found, cell[1]);
            return;
        }

        // 3. Режим лебідки або клешні для одного блока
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

    public static final int MAX_LOG_LINE = 9;

    private static boolean isLogBlock(Block b) {
        if (b == null) return false;
        if (b == Blocks.log || b == Blocks.log2) return true;
        String n = Block.blockRegistry.getNameForObject(b);
        return n != null && n.toLowerCase().contains("log") && b.getMaterial() == Material.wood;
    }

    private boolean logCellOk(EntityPlayer player, Block base, int species, int x, int y, int z) {
        if (!worldObj.blockExists(x, y, z)) return false;
        if (worldObj.getBlock(x, y, z) != base) return false;
        if ((worldObj.getBlockMetadata(x, y, z) & 3) != species) return false;
        if (worldObj.getTileEntity(x, y, z) != null) return false;
        return liftProblem(worldObj, player, x, y, z) == null;
    }

    /** Колоди: пряма лінія однакових колод (до 9) вздовж їхньої осі; вертикальні кладемо вздовж стріли. */
    private void grabLogLine(EntityPlayer player, int cx, int cy, int cz) {
        bucketBlocks.clear();
        carryDrops.clear();

        Block base = worldObj.getBlock(cx, cy, cz);
        int baseMeta = worldObj.getBlockMetadata(cx, cy, cz);
        int species = baseMeta & 3;
        int orient = baseMeta & 12;
        boolean alongX;
        if (orient == 4) {
            alongX = true;
        } else if (orient == 8) {
            alongX = false;
        } else {
            double a = Math.toRadians(phi);
            double fx = Math.cos(a) * DX[dir] + Math.sin(a) * (-DZ[dir]);
            double fz = Math.cos(a) * DZ[dir] + Math.sin(a) * DX[dir];
            alongX = Math.abs(fx) >= Math.abs(fz);
        }
        int ddx = alongX ? 1 : 0;
        int ddz = alongX ? 0 : 1;

        int availPos = 0, availNeg = 0;
        int maxSide = MAX_LOG_LINE - 1;
        while (availPos < maxSide && logCellOk(player, base, species, cx + ddx * (availPos + 1), cy, cz + ddz * (availPos + 1))) availPos++;
        while (availNeg < maxSide && logCellOk(player, base, species, cx - ddx * (availNeg + 1), cy, cz - ddz * (availNeg + 1))) availNeg++;

        // розподіляємо до 9 блоків: спершу симетрично (по 4), решту добираємо з довшого боку
        int p = Math.min(availPos, maxSide / 2);
        int n = Math.min(availNeg, maxSide / 2);
        int left = maxSide - p - n;
        int ep = Math.min(availPos - p, left);
        p += ep;
        left -= ep;
        n += Math.min(availNeg - n, left);

        String bName = Block.blockRegistry.getNameForObject(base);
        int meta = species | (alongX ? 4 : 8);
        for (int i = -n; i <= p; i++) {
            int wx = cx + ddx * i;
            int wz = cz + ddz * i;
            bucketBlocks.add(new ClusterEntry(ddx * i, 0, ddz * i, bName, meta));
            worldObj.setBlock(wx, cy, wz, Blocks.air, 0, 3);
        }
        carrying = true;
        carryName = bName;
        carryMeta = meta;
        sync();
    }

    private void releaseLogLine(EntityPlayer player, int cx, int baseY, int cz) {
        int y = Math.max(1, baseY);
        if (!logLineFree(player, cx, y, cz, true)) {
            msg(player, EnumChatFormatting.YELLOW, "There is no free space to put the logs here");
            return;
        }
        while (y > 1 && logLineFree(player, cx, y - 1, cz, false)) y--;
        for (ClusterEntry e : bucketBlocks) {
            Block b = e.getBlock();
            if (b == null) continue;
            worldObj.setBlock(cx + e.dx, y, cz + e.dz, b, e.meta, 3);
        }
        clearLoad();
        sync();
    }

    private boolean logLineFree(EntityPlayer player, int cx, int y, int cz, boolean checkProtection) {
        for (ClusterEntry e : bucketBlocks) {
            int tx = cx + e.dx, tz = cz + e.dz;
            if (!isFreeForBlock(tx, y, tz)) return false;
            if (checkProtection && !worldObj.canMineBlock(player, tx, y, tz)) return false;
        }
        return true;
    }

    /** Захоплення кластера 2 (ширина) x 2 (висота) x 3 (довжина) ковшем. */
    private void grabBucketCluster(EntityPlayer player, int cx, int cy, int cz) {
        bucketBlocks.clear();
        carryDrops.clear();

        // Орієнтуємо 2x3 за напрямом погляду/стріли крана
        double a = Math.toRadians(phi);
        double fx = Math.cos(a) * DX[dir] + Math.sin(a) * (-DZ[dir]);
        double fz = Math.cos(a) * DZ[dir] + Math.sin(a) * DX[dir];
        boolean alongX = Math.abs(fx) >= Math.abs(fz);

        int xMin = alongX ? cx - 1 : cx;
        int xMax = alongX ? cx + 1 : cx + 1;
        int zMin = alongX ? cz : cz - 1;
        int zMax = alongX ? cz + 1 : cz + 1;

        for (int dy = 0; dy >= -1; dy--) {
            int wy = cy + dy;
            if (wy <= 0) continue;
            for (int wx = xMin; wx <= xMax; wx++) {
                for (int wz = zMin; wz <= zMax; wz++) {
                    if (!worldObj.blockExists(wx, wy, wz)) continue;
                    Block b = worldObj.getBlock(wx, wy, wz);
                    if (b.isAir(worldObj, wx, wy, wz) || b.getMaterial().isLiquid()) continue;
                    int meta = worldObj.getBlockMetadata(wx, wy, wz);
                    if (liftProblem(worldObj, player, wx, wy, wz) != null) continue;
                    // Не чіпаємо блоки з TileEntity у кластері ковша
                    if (worldObj.getTileEntity(wx, wy, wz) != null) continue;

                    String bName = Block.blockRegistry.getNameForObject(b);
                    bucketBlocks.add(new ClusterEntry(wx - cx, dy, wz - cz, bName, meta));
                    worldObj.setBlock(wx, wy, wz, Blocks.air, 0, 3);
                }
            }
        }

        if (bucketBlocks.isEmpty()) {
            msg(player, EnumChatFormatting.RED, "No suitable blocks for the bucket in the 2x2x3 area");
            return;
        }
        carrying = true;
        carryName = bucketBlocks.get(0).blockName;
        carryMeta = bucketBlocks.get(0).meta;
        sync();
    }

    private void release(EntityPlayer player) {
        // 1. Відпускаємо підхопленого клешнею гравця
        if (grabbedPlayerId >= 0) {
            grabbedPlayerId = -1;
            grabbedPlayerName = "";
            clearLoad();
            sync();
            return;
        }

        double tip = yCoord + hy;
        int[] cell = hookCell();

        // 2. Завантаження у вагон (якщо під ковшем/гаком є вагон)
        List<Entity> targets = findCargoTargets(tip);
        if (!targets.isEmpty()) {
            List<ItemStack> load = buildAllCargoDrops();
            if (load.isEmpty()) {
                msg(player, EnumChatFormatting.RED, "This cargo cannot be loaded into a wagon");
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

        // 3. Висипання кластера з ковша
        if (!bucketBlocks.isEmpty()) {
            if (attachment == ATT_CLAW) {
                releaseLogLine(player, cell[0], (int) Math.round(tip - 1.0D), cell[1]);
            } else {
                releaseBucketCluster(player, cell[0], (int) Math.round(tip - 1.0D), cell[1]);
            }
            return;
        }

        // 4. Вивантаження одного блока
        Block b = getCarriedBlock();
        if (b == null) {
            clearLoad();
            sync();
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

    private void releaseBucketCluster(EntityPlayer player, int cx, int baseY, int cz) {
        List<ClusterEntry> remaining = new ArrayList<ClusterEntry>();
        // Сортуємо знизу вгору (dy = -1 першим, потім dy = 0), щоб верхні блоки спиралися на нижні
        Collections.sort(bucketBlocks, new Comparator<ClusterEntry>() {
            @Override
            public int compare(ClusterEntry a, ClusterEntry b) {
                return Integer.compare(a.dy, b.dy);
            }
        });

        for (ClusterEntry entry : bucketBlocks) {
            Block b = entry.getBlock();
            if (b == null) continue;
            int tx = cx + entry.dx;
            int tz = cz + entry.dz;
            int ty = Math.max(1, baseY + entry.dy + 1);
            if (!worldObj.canMineBlock(player, tx, ty, tz) || !isFreeForBlock(tx, ty, tz)) {
                remaining.add(entry);
                continue;
            }
            while (ty > 0 && isFreeForBlock(tx, ty - 1, tz)) ty--;
            worldObj.setBlock(tx, ty, tz, b, entry.meta, 3);
        }

        bucketBlocks.clear();
        if (remaining.isEmpty()) {
            clearLoad();
        } else {
            bucketBlocks.addAll(remaining);
            carryName = bucketBlocks.get(0).blockName;
            carryMeta = bucketBlocks.get(0).meta;
            msg(player, EnumChatFormatting.YELLOW, "Part of the bucket load had no free space (" + remaining.size() + " blocks left)");
        }
        sync();
    }

    private List<ItemStack> buildAllCargoDrops() {
        List<ItemStack> load = new ArrayList<ItemStack>();
        if (!bucketBlocks.isEmpty()) {
            for (ClusterEntry e : bucketBlocks) {
                Block b = e.getBlock();
                if (b == null) continue;
                Item item = Item.getItemFromBlock(b);
                if (item != null) {
                    load.add(new ItemStack(item, 1, b.damageDropped(e.meta)));
                }
            }
            return load;
        }
        Block b = getCarriedBlock();
        if (b == null) return load;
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
        bucketBlocks.clear();
        grabbedPlayerId = -1;
        grabbedPlayerName = "";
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

    private void updateGhost() {
        if (!assembled || !carrying || cargoOver || !grabbedPlayerName.isEmpty() || getCarriedBlock() == null) {
            ghostValid = false;
            return;
        }
        if ((worldObj.getTotalWorldTime() & 1L) != 0L) return;

        double tip = yCoord + hy;
        int[] cell = hookCell();
        if (hasCartWithoutStorage(tip)) {
            ghostValid = false;
            return;
        }
        int y = (int) Math.round(tip - 1.0D);
        if (attachment == ATT_BUCKET || !bucketBlocks.isEmpty()) {
            // для ковша і колод кожен блок кластера рахується на клієнті (CranePlacementGhost)
            ghostX = cell[0];
            ghostY = y;
            ghostZ = cell[1];
            ghostValid = true;
            ghostWhy = "ok";
            return;
        }
        if (!isFreeForBlock(cell[0], y, cell[1])) {
            ghostValid = false;
            return;
        }
        while (y > 0 && isFreeForBlock(cell[0], y - 1, cell[1])) y--;
        ghostX = cell[0];
        ghostY = y;
        ghostZ = cell[1];
        ghostValid = true;
        ghostWhy = "ok";
    }

    private boolean isFreeForBlock(int x, int y, int z) {
        if (y < 0 || y >= 256 || !worldObj.blockExists(x, y, z)) return false;
        Block c = worldObj.getBlock(x, y, z);
        return c.isAir(worldObj, x, y, z) || c.getMaterial().isReplaceable();
    }

    public void dropCarried() {
        if (worldObj == null || worldObj.isRemote || !carrying) return;
        if (!bucketBlocks.isEmpty()) {
            for (ClusterEntry e : bucketBlocks) {
                Block b = e.getBlock();
                if (b != null) b.dropBlockAsItem(worldObj, xCoord, yCoord, zCoord, e.meta, 0);
            }
        } else if (!carryDrops.isEmpty()) {
            for (ItemStack st : carryDrops) {
                worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 1.0D, zCoord + 0.5D, st.copy()));
            }
        } else {
            Block b = getCarriedBlock();
            if (b != null) b.dropBlockAsItem(worldObj, xCoord, yCoord, zCoord, carryMeta, 0);
        }
        clearLoad();
    }

    public void dropInventoryItems() {
        if (worldObj == null || worldObj.isRemote) return;
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != null) {
                worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 1.0D, zCoord + 0.5D, slots[i]));
                slots[i] = null;
            }
        }
    }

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
                + length + " blocks long. Right click the crane's legs to enter the cab, or right click the controller to open its menu");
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
            return "No crane track. Put this block anywhere between two lines of crane rails, at the same level as the rails, with "
                + (MIN_SPAN - 1) + " to " + (MAX_SPAN - 1) + " free blocks between the rails, at least " + MIN_LEN + " blocks long";
        }
        int need = Math.max(MIN_LEN, (int) Math.ceil(2.0D * halfFoot() + 1.0D));
        if (bestLen < need) {
            disassemble();
            return "The track is too short for the port crane: need at least " + need + " blocks of track, found " + bestLen;
        }

        String conflict = findTrackConflict(bestDir, bestBack, bestLen, bestPlus, bestMinus);
        if (conflict != null) {
            disassemble();
            return conflict;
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
                        + ": keep the space of the legs, the gate beam and the platform free";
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

    @SuppressWarnings("unchecked")
    private String findTrackConflict(int d, int back, int len, int plus, int minus) {
        if (worldObj == null) return null;
        int lx = -DZ[d];
        int lz = DX[d];
        int r1x = xCoord + lx * plus, r1z = zCoord + lz * plus;
        int r2x = xCoord - lx * minus, r2z = zCoord - lz * minus;
        int start = -back;
        int end = start + len - 1;

        for (Object obj : worldObj.loadedTileEntityList) {
            if (!(obj instanceof TileEntity) || obj == this) continue;
            TileEntity other = (TileEntity) obj;
            if (other.isInvalid() || other.yCoord != yCoord) continue;

            int oDir, oStart, oLen, oPlus, oMinus;
            String label;
            if (other instanceof TileEntityPortCrane) {
                TileEntityPortCrane pc = (TileEntityPortCrane) other;
                if (!pc.assembled) continue;
                oDir = pc.dir; oStart = pc.trackStart; oLen = pc.length; oPlus = pc.railPlus; oMinus = pc.railMinus;
                label = "port crane";
            } else if (other instanceof TileEntityCraneController) {
                TileEntityCraneController gc = (TileEntityCraneController) other;
                if (!gc.assembled) continue;
                oDir = gc.dir; oStart = gc.trackStart; oLen = gc.length; oPlus = gc.railPlus; oMinus = gc.railMinus;
                label = "gantry crane";
            } else {
                continue;
            }

            if ((d & 1) != (oDir & 1)) continue;
            int olx = -DZ[oDir];
            int olz = DX[oDir];
            int or1x = other.xCoord + olx * oPlus, or1z = other.zCoord + olz * oPlus;
            int or2x = other.xCoord - olx * oMinus, or2z = other.zCoord - olz * oMinus;

            boolean shareRail = (r1x == or1x && r1z == or1z) || (r1x == or2x && r1z == or2z)
                || (r2x == or1x && r2z == or1z) || (r2x == or2x && r2z == or2z);
            if (!shareRail) continue;

            int myA = (d == 0 || d == 2) ? (xCoord + DX[d] * start) : (zCoord + DZ[d] * start);
            int myB = (d == 0 || d == 2) ? (xCoord + DX[d] * end) : (zCoord + DZ[d] * end);
            int myMin = Math.min(myA, myB), myMax = Math.max(myA, myB);

            int oEnd = oStart + oLen - 1;
            int oA = (oDir == 0 || oDir == 2) ? (other.xCoord + DX[oDir] * oStart) : (other.zCoord + DZ[oDir] * oStart);
            int oB = (oDir == 0 || oDir == 2) ? (other.xCoord + DX[oDir] * oEnd) : (other.zCoord + DZ[oDir] * oEnd);
            int oMin = Math.min(oA, oB), oMax = Math.max(oA, oB);

            if (myMin <= oMax && oMin <= myMax) {
                return "This crane track is already occupied by another " + label + " at "
                    + other.xCoord + ", " + other.yCoord + ", " + other.zCoord;
            }
        }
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
            for (int off = -1; off <= legReach(); off++) {
                int o = side > 0 ? off : -off;
                int rx = bx + lx * (lat + o);
                int rz = bz + lz * (lat + o);
                for (int y = yCoord + 1; y < kneeCell; y++) {
                    if (blocksAt(rx, y, rz)) return new int[] { rx, y, rz };
                }
            }
            for (int off = -inward; off <= legReach(); off++) {
                int o = side > 0 ? off : -off;
                int rx = bx + lx * (lat + o);
                int rz = bz + lz * (lat + o);
                for (int y = kneeCell; y <= platTop; y++) {
                    if (blocksAt(rx, y, rz)) return new int[] { rx, y, rz };
                }
            }
        }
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

    // ------------------------------------------------------------ енергія й інвентар (2 слоти)

    private void tickEnergy() {
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            trySubscribe(worldObj, xCoord + d.offsetX, yCoord + d.offsetY, zCoord + d.offsetZ, d);
        }
        if (slots[0] != null && power < MAX_POWER) {
            power = Library.chargeTEFromItems(slots, 0, power, MAX_POWER);
        }
        if (worldObj.getTotalWorldTime() % 20 == 0) markDirty();
    }

    @Override
    public long getPower() {
        return power;
    }

    @Override
    public void setPower(long value) {
        power = value < 0 ? 0 : (value > MAX_POWER ? MAX_POWER : value);
    }

    @Override
    public long getMaxPower() {
        return MAX_POWER;
    }

    @Override
    public boolean isLoaded() {
        return loaded;
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        loaded = false;
    }

    @Override
    public int getSizeInventory() {
        return 2;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return (slot >= 0 && slot < slots.length) ? slots[slot] : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (slot < 0 || slot >= slots.length || slots[slot] == null) return null;
        ItemStack out;
        if (slots[slot].stackSize <= amount) {
            out = slots[slot];
            slots[slot] = null;
        } else {
            out = slots[slot].splitStack(amount);
            if (slots[slot].stackSize == 0) slots[slot] = null;
        }
        if (slot == 1) updateAttachmentFromSlot();
        markDirty();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        if (slot < 0 || slot >= slots.length || slots[slot] == null) return null;
        ItemStack out = slots[slot];
        slots[slot] = null;
        return out;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot < 0 || slot >= slots.length) return;
        slots[slot] = stack;
        if (stack != null && stack.stackSize > getInventoryStackLimit()) stack.stackSize = getInventoryStackLimit();
        if (slot == 1) updateAttachmentFromSlot();
        markDirty();
    }

    @Override
    public String getInventoryName() {
        return "container.sovietPortCrane";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return worldObj != null && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64.0D;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (stack == null) return false;
        if (slot == 0) return stack.getItem() instanceof IBatteryItem;
        if (slot == 1) return stack.getItem() instanceof ItemCraneAttachment;
        return false;
    }

    // ------------------------------------------------------------ синхронізація

    private void sync() {
        markDirty();
        if (worldObj != null) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setLong("power", power);
        tag.setInteger("attachment", attachment);
        if (slots[0] != null) {
            NBTTagCompound b = new NBTTagCompound();
            slots[0].writeToNBT(b);
            tag.setTag("battery", b);
        }
        if (slots[1] != null) {
            NBTTagCompound a = new NBTTagCompound();
            slots[1].writeToNBT(a);
            tag.setTag("attSlot", a);
        }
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
        tag.setString("grabbedPlayer", grabbedPlayerName);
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
        if (!bucketBlocks.isEmpty()) {
            NBTTagList list = new NBTTagList();
            for (ClusterEntry e : bucketBlocks) {
                NBTTagCompound c = new NBTTagCompound();
                c.setInteger("dx", e.dx);
                c.setInteger("dy", e.dy);
                c.setInteger("dz", e.dz);
                c.setString("name", e.blockName);
                c.setInteger("meta", e.meta);
                list.appendTag(c);
            }
            tag.setTag("bucketBlocks", list);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("power")) {
            power = (long) clamp(tag.getLong("power"), 0, MAX_POWER);
        }
        if (worldObj == null || !worldObj.isRemote) {
            slots[0] = tag.hasKey("battery") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("battery")) : null;
            slots[1] = tag.hasKey("attSlot") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("attSlot")) : null;
        }
        attachment = tag.hasKey("attachment") ? (tag.getInteger("attachment") % 3) : ATT_WINCH;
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
        grabbedPlayerName = tag.getString("grabbedPlayer");
        carryTag = tag.hasKey("carryTag") ? tag.getCompoundTag("carryTag") : null;
        carryDrops.clear();
        if (tag.hasKey("carryDrops")) {
            NBTTagList list = tag.getTagList("carryDrops", 10);
            for (int i = 0; i < list.tagCount(); i++) {
                ItemStack st = ItemStack.loadItemStackFromNBT(list.getCompoundTagAt(i));
                if (st != null) carryDrops.add(st);
            }
        }
        bucketBlocks.clear();
        if (tag.hasKey("bucketBlocks")) {
            NBTTagList list = tag.getTagList("bucketBlocks", 10);
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound c = list.getCompoundTagAt(i);
                bucketBlocks.add(new ClusterEntry(
                    c.getInteger("dx"), c.getInteger("dy"), c.getInteger("dz"),
                    c.getString("name"), c.getInteger("meta")));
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
        tag.removeTag("power");
        tag.removeTag("battery");
        tag.removeTag("attSlot");
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        boolean wasAssembled = assembled;
        readFromNBT(pkt.func_148857_g());
        if (worldObj != null && worldObj.isRemote && assembled != wasAssembled) {
            AxisAlignedBB bb = getRenderBoundingBox();
            worldObj.markBlockRangeForRenderUpdate(
                (int) Math.floor(bb.minX), (int) Math.floor(bb.minY), (int) Math.floor(bb.minZ),
                (int) Math.ceil(bb.maxX), (int) Math.ceil(bb.maxY), (int) Math.ceil(bb.maxZ));
        }
    }

    // ------------------------------------------------------------ рендер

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
        int pad = span() + 38;
        return AxisAlignedBB.getBoundingBox(
            Math.min(sx, ex) - pad, yCoord - 16, Math.min(sz, ez) - pad,
            Math.max(sx, ex) + pad + 1, yCoord + 48, Math.max(sz, ez) + pad + 1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 65536.0D;
    }
}