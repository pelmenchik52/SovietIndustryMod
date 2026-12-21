package com.sovietindustry.tileentities;

import com.sovietindustry.blocks.BlockCraneRail;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import api.hbm.energymk2.IEnergyReceiverMK2;
import com.hbm.blocks.BlockDummyable;
import com.hbm.lib.Library;
import com.sovietindustry.cargo.BlockPackerRegistry;
import com.sovietindustry.cargo.CargoRegistry;
import com.sovietindustry.blocks.BlockCraneController;
import com.sovietindustry.blocks.BlockLepDummy;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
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
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.items.ItemCraneAttachment;
import net.minecraft.block.material.Material;
import com.sovietindustry.network.PacketRequestPylonSync;

/** Tile entity of the gantry crane controller. */
public class TileEntityCraneController extends TileEntity implements IEnergyReceiverMK2, IInventory {
    public static final int MIN_SPAN = 8;
    public static final int MAX_SPAN = 40;
    public static final int MIN_LEN = 8;
    public static final int MAX_LEN = 64;

    public static final int MIN_HEIGHT = 10;
    public static final int MAX_HEIGHT = 32;
    public static final int DEFAULT_HEIGHT = 21;

    private static final double FOOT_MARGIN = 0.4D;
    public static final double HOOK_MIN = 1.6D;

    public static final double HOOK_TIP_DROP = 1.05D;

    public static final int ATT_WINCH = 0;
    public static final int ATT_BUCKET = 1;
    public static final int ATT_CLAW = 2;
    public static final double BUCKET_EYE = 2.74D;
    public static final double CLAW_EYE = 0.80D;
    public static final int MAX_LOG_LINE = 9;
    private static final int REMOTE_TIMEOUT = 30;
    private static final double EPS = 0.001D;
    private static final double CARGO_REACH = 3.0D;

    public static final double SPEED_S = 0.10D;
    public static final double SPEED_T = 0.10D;
    public static final double SPEED_H = 0.12D;

    public static final int DEFAULT_COLOR = 0xFAC814;

    private static final int[] DYE_COLORS = {
        0x2B2B2B, 0xB3312C, 0x3B7A1A, 0x6B4226, 0x2C3FB5, 0x7B2FBE, 0x2E8FA8, 0xABABAB,
        0x5A5A5A, 0xD88198, 0x41CD34, DEFAULT_COLOR, 0x6689D3, 0xC354CD, 0xEB8844, 0xF0F0F0 };

    private static final int[] DX = { 1, 0, -1, 0 };
    private static final int[] DZ = { 0, 1, 0, -1 };

    public boolean assembled = false;
    public int dir = 0;
    public int length = 0;
    public int trackStart = 0;
    public int railPlus = MIN_SPAN / 2;
    public int railMinus = MIN_SPAN / 2;
    public int height = DEFAULT_HEIGHT;

    public int color = DEFAULT_COLOR;

    public double s = 2.0D, t = 0.0D, h = 1.0D;
    public double targetS = 2.0D, targetT = 0.0D, targetH = 1.0D;
    public boolean moving = false;

    public double prevS = 2.0D, prevT = 0.0D, prevH = 1.0D;

    @SideOnly(Side.CLIENT)
    private boolean requestedSync = false;

    public boolean carrying = false;
    public String carryName = "";
    public int carryMeta = 0;
    private NBTTagCompound carryTag = null;
    public boolean cargoOver = false;
    private final List<ItemStack> carryDrops = new ArrayList<ItemStack>();

    public int attachment = ATT_WINCH;
    /** The load hangs on two hooks and moves as one rigid piece. */
    public boolean paired = false;
    private boolean pairSealed = false;
    private NBTTagList pairTags = new NBTTagList();
    public final List<TileEntityPortCrane.ClusterEntry> bucketBlocks = new ArrayList<TileEntityPortCrane.ClusterEntry>();
    private int grabbedEntityId = -1;
    private int clientGrabId = -1;
    public String grabbedPlayerName = "";
    public boolean ghostValid = false;
    public int ghostX, ghostY, ghostZ;

    private int tickCounter = 0;
    private boolean debugForward = true;

    private boolean remoteActive = false;
    private int lastAx = 0, lastAt = 0, lastLift = 0;
    private long lastCmdTick = 0L;

    public static final long MAX_POWER = 1000000L;
    public static final long POWER_PER_AXIS_TICK = 75L;

    private long power = 0L;
    private final ItemStack[] slots = new ItemStack[2];
    private boolean loaded = true;
    private boolean stalledNoPower = false;
    private long lastNoPowerMsg = -1000L;

    public static int cantilever(int span) {
        return (int) Math.ceil(2.5D * bridgeDepth(span) - 0.6D);
    }

    public static double bridgeDepth(int span) {
        return Math.min(4.0D, Math.max(2.5D, 1.9D + span * 0.05D));
    }

    /** Geometry hooks: a crane variant with other dimensions overrides these (the base values are the classic gantry crane). */
    public double bridgeDepthOf(int span) {
        return bridgeDepth(span);
    }

    public int cantileverOf(int span) {
        return cantilever(span);
    }

    public double footXOf(int height) {
        return rigidFootX(height);
    }

    public double topZOf(int height) {
        return rigidTopZ(height);
    }

    public double trolleyRangeOf(int span) {
        return trolleyRangeFor(span);
    }

    public int span() {
        return railPlus + railMinus;
    }

    public double centerOffset() {
        return (railPlus - railMinus) * 0.5D;
    }

    public static double rigidFootX(int height) {
        return Math.min(5.5D, Math.max(3.1D, 0.2D * height + 0.8D));
    }

    public static double rigidTopZ(int height) {
        return Math.min(2.4D, Math.max(1.0D, 0.09D * height));
    }

    public int legReach() {
        return (int) Math.ceil(topZOf(height) - 0.2D);
    }

    public double halfFoot() {
        return footXOf(height) + FOOT_MARGIN;
    }

    public double minS() {
        return trackStart + Math.ceil(halfFoot() - 0.5D);
    }

    public double maxS() {
        return Math.max(minS(), trackStart + Math.floor(length - 0.5D - halfFoot()));
    }

    public double trolleyRange() {
        return trolleyRangeOf(span());
    }

    public static double trolleyRangeFor(int span) {
        return span * 0.5D + 1.5D * bridgeDepth(span) - 0.8D;
    }

    public double maxH() {
        return Math.max(HOOK_MIN, height - bridgeDepthOf(span()) - tipDrop() - 0.25D);
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    @Override
    public void updateEntity() {
        if (worldObj == null) return;

        if (worldObj.isRemote) {
            if (!requestedSync) {
                requestedSync = true;
                SovietIndustryMod.network.sendToServer(new PacketRequestPylonSync(xCoord, yCoord, zCoord));
            }
            prevS = s;
            prevT = t;
            prevH = h;
            if (assembled && moving) stepMotion();
            if (assembled) updateGhost();
            if (assembled) pinClientGrabbed();
            return;
        }

        tickEnergy();
        updateAttachmentFromSlot();

        if (!assembled) return;

        if (grabbedEntityId >= 0) holdGrabbedEntity();

        if (carrying) {
            if (worldObj.getTotalWorldTime() % 5 == 0) {
                Block cb = getCarriedBlock();
                boolean over = cb != null && !cargoLoadAll(cb).isEmpty() && !findCargoTargets(yCoord + hookTipLocal(h)).isEmpty();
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
            applyAxes(0, 0, 0);
        }

        if (moving) {
            if (!travelClear()) {
                targetS = s;
            }
            if (!serverStep()) {
                moving = false;
                sync();
            }
        } else if (++tickCounter % 40 == 0) {
            doScan(false);
        }
    }

    private boolean stepMotion() {
        double ns = approach(s, targetS, SPEED_S);
        double nt = approach(t, targetT, SPEED_T);
        double nh = approach(h, targetH, SPEED_H);
        boolean any = ns != s || nt != t || nh != h;
        s = ns;
        t = nt;
        h = nh;
        return any;
    }

    private static double approach(double cur, double target, double step) {
        double d = target - cur;
        if (Math.abs(d) <= step) return target;
        return cur + (d > 0 ? step : -step);
    }

    private boolean serverStep() {
        boolean any = false;
        boolean stopped = false;
        boolean noPower = false;
        for (int axis = 0; axis < 3; axis++) {
            double cur = axis == 0 ? s : (axis == 1 ? t : h);
            double target = axis == 0 ? targetS : (axis == 1 ? targetT : targetH);
            double speed = axis == 0 ? SPEED_S : (axis == 1 ? SPEED_T : SPEED_H);
            double next = approach(cur, target, speed);
            if (next == cur) continue;
            if (power < POWER_PER_AXIS_TICK) {
                noPower = true;
                continue;
            }
            if (hookBlockedAxis(axis, next) && !hookBlockedAxis(axis, cur)) {
                double ok = cur;
                double step = next - cur;
                for (int i = 0; i < 6; i++) {
                    step *= 0.5D;
                    if (!hookBlockedAxis(axis, cur + step)) {
                        ok = cur + step;
                        break;
                    }
                }
                next = ok;
                if (axis == 0) targetS = ok; else if (axis == 1) targetT = ok; else targetH = ok;
                stopped = true;
            }
            if (axis == 0) s = next; else if (axis == 1) t = next; else h = next;
            if (next != cur) {
                any = true;
                power -= POWER_PER_AXIS_TICK;
            }
        }
        if (noPower) stalledNoPower = true;
        if (stopped) sync();
        return any;
    }

    private boolean hookBlockedAxis(int axis, double value) {
        return hookBlocked(axis == 0 ? value : s, axis == 1 ? value : t, axis == 2 ? value : h);
    }

    private double hookWorldX(double ts, double tt) {
        return xCoord + 0.5D + DX[dir] * ts + (-DZ[dir]) * (centerOffset() + tt);
    }

    private double hookWorldZ(double ts, double tt) {
        return zCoord + 0.5D + DZ[dir] * ts + DX[dir] * (centerOffset() + tt);
    }

    public double hookTipLocal(double th) {
        return height - bridgeDepthOf(span()) - th - tipDrop();
    }

    public double tipDrop() {
        return attachment == ATT_BUCKET ? BUCKET_EYE : (attachment == ATT_CLAW ? CLAW_EYE : HOOK_TIP_DROP);
    }

    private boolean hookBlocked(double ts, double tt, double th) {
        double wx = hookWorldX(ts, tt);
        double wz = hookWorldZ(ts, tt);
        double tip = yCoord + hookTipLocal(th);
        if (carrying && paired) {
            for (TileEntityPortCrane.ClusterEntry e : bucketBlocks) {
                if (boxBlocked(wx + e.dx, wz + e.dz, 0.5D, tip - 1.0D, 1.0D)) return true;
            }
            return false;
        }
        if (carrying) return boxBlocked(wx, wz, 0.5D, tip - 1.0D, 1.0D);
        if (twinHooks()) {
            // both empty hooks stop on whatever is under them, not only the middle of the spreader
            for (int p = -1; p <= 1; p++) {
                double off = tt + p * hookSpread();
                if (boxBlocked(hookWorldX(ts, off), hookWorldZ(ts, off), 0.1D, tip, 0.0D)) return true;
            }
            return false;
        }
        return boxBlocked(wx, wz, 0.1D, tip, 0.0D);
    }

    private boolean boxBlocked(double wx, double wz, double half, double bottom, double tall) {
        int x0 = (int) Math.floor(wx - half + EPS);
        int x1 = (int) Math.floor(wx + half - EPS);
        int z0 = (int) Math.floor(wz - half + EPS);
        int z1 = (int) Math.floor(wz + half - EPS);
        int y0 = (int) Math.floor(bottom + EPS);
        int y1 = tall > 0.0D ? (int) Math.floor(bottom + tall - EPS) : y0;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) {
                    if (blocksAt(x, y, z)) return true;
                }
            }
        }
        return false;
    }

    private boolean travelClear() {
        double ds = targetS - s;
        if (Math.abs(ds) < 1.0E-6D) return true;
        int sign = ds > 0 ? 1 : -1;
        double next = s + sign * Math.min(Math.abs(ds), SPEED_S);
        int cell = (int) Math.floor(next + sign * halfFoot() + 0.5D);
        if (cell < trackStart || cell >= trackStart + length) return false;
        return findObstacle(cell) == null;
    }

    public void setTargets(double ns, double nt, double nh) {
        if (!assembled) return;
        double r = trolleyRange();
        targetS = clamp(ns, minS(), maxS());
        targetT = clamp(nt, -r, r);
        targetH = clamp(nh, HOOK_MIN, maxH());
        moving = true;
        sync();
    }

    public void remoteCommand(EntityPlayer player, int ax, int at, int lift, int action) {
        if (worldObj == null || worldObj.isRemote) return;
        if (!assembled) {
            msg(player, EnumChatFormatting.RED, "Crane track is not assembled. Open the controller and press Rescan first");
            return;
        }
        lastCmdTick = worldObj.getTotalWorldTime();
        if (action == 1) {
            if (carrying) release(player); else grab(player);
        }
        boolean wantsMove = ax != 0 || at != 0 || lift != 0;
        boolean hasPower = power >= POWER_PER_AXIS_TICK;
        if (wantsMove && !hasPower && worldObj.getTotalWorldTime() - lastNoPowerMsg > 40L) {
            lastNoPowerMsg = worldObj.getTotalWorldTime();
            msg(player, EnumChatFormatting.RED, "The crane has no power: connect it to an NTM power grid or put a charged battery in the controller");
        }
        if (ax != lastAx || at != lastAt || lift != lastLift || action == 1
            || (stalledNoPower && hasPower && wantsMove)) {
            lastAx = ax;
            lastAt = at;
            lastLift = lift;
            applyAxes(ax, at, lift);
        }
    }

    private void applyAxes(int ax, int at, int lift) {
        stalledNoPower = false;
        remoteActive = ax != 0 || at != 0 || lift != 0;
        lastAx = ax;
        lastAt = at;
        lastLift = lift;
        double r = trolleyRange();
        double ns = ax > 0 ? maxS() : (ax < 0 ? minS() : s);
        double nt = at > 0 ? r : (at < 0 ? -r : t);
        double nh = lift > 0 ? HOOK_MIN : (lift < 0 ? maxH() : h);
        targetS = ns;
        targetT = nt;
        targetH = nh;
        moving = ns != s || nt != t || nh != h;
        sync();
    }

    public Block getCarriedBlock() {
        if (!carrying) return null;
        if (!bucketBlocks.isEmpty()) return bucketBlocks.get(0).getBlock();
        Block b = Block.getBlockFromName(carryName);
        return (b == null || b == Blocks.air) ? null : b;
    }

    public double[] aimPoint(float pt) {
        double iS = prevS + (s - prevS) * pt;
        double iT = prevT + (t - prevT) * pt;
        double iH = prevH + (h - prevH) * pt;
        return new double[] { hookWorldX(iS, iT), yCoord + hookTipLocal(iH), hookWorldZ(iS, iT) };
    }

    private int[] hookCell() {
        return new int[] { (int) Math.floor(hookWorldX(s, t)), (int) Math.floor(hookWorldZ(s, t)) };
    }

    private String liftProblem(World w, EntityPlayer player, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        int meta = w.getBlockMetadata(x, y, z);
        if (b.isAir(w, x, y, z) || b.getMaterial().isLiquid()) return "There is nothing to lift under the hook";
        if (b instanceof BlockCraneRail) return "Crane rails cannot be lifted";
        if (b.getBlockHardness(w, x, y, z) < 0.0F) return "This block is unbreakable";
        if (b instanceof BlockCraneController || b instanceof BlockDummyable || b instanceof BlockLepDummy
            || w.getTileEntity(x, y, z) instanceof TileEntityLepPylon) {
            return "Multiblock parts cannot be lifted (they would break the structure)";
        }
        if (Block.getIdFromBlock(b) == 0 || Block.blockRegistry.getNameForObject(b) == null) return "This block cannot be lifted";
        if (!w.canMineBlock(player, x, y, z)) return "You cannot lift blocks here (protected area)";
        if (!canLiftWithAttachment(b, meta)) return "This attachment cannot lift " + b.getLocalizedName();
        return null;
    }

    private void grab(EntityPlayer player) {
        double tip = yCoord + hookTipLocal(h);

        if (attachment == ATT_CLAW && grabEntity(player, tip)) return;
        if (attachment == ATT_BUCKET && grabBucketFromWagon(player, tip)) return;
        if (twinHooks() && grabPaired(player, tip)) return;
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

        if (attachment == ATT_BUCKET) {
            grabBucketCluster(player, cell[0], found, cell[1]);
            return;
        }
        if (attachment == ATT_CLAW && isLogBlock(worldObj.getBlock(cell[0], found, cell[1]))) {
            grabLogLine(player, cell[0], found, cell[1]);
            return;
        }
        double dxs = cell[0] - xCoord;
        double dzs = cell[1] - zCoord;
        double ns = dxs * DX[dir] + dzs * DZ[dir];
        double nt = dxs * (-DZ[dir]) + dzs * DX[dir] - centerOffset();
        if (ns < minS() - EPS || ns > maxS() + EPS || Math.abs(nt) > trolleyRange() + EPS) {
            msg(player, EnumChatFormatting.RED, "The block is at the very edge of the crane's reach");
            return;
        }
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
        s = targetS = ns;
        t = targetT = nt;
        targetH = h;
        moving = false;
        sync();
    }

    private void release(EntityPlayer player) {
        if (grabbedEntityId >= 0 || !grabbedPlayerName.isEmpty()) {
            clearLoad();
            sync();
            return;
        }
        Block b = getCarriedBlock();
        if (b == null) {
            clearLoad();
            sync();
            return;
        }
        double tip = yCoord + hookTipLocal(h);
        int[] cell = hookCell();
        List<Entity> targets = findCargoTargets(tip);
        if (!targets.isEmpty()) {
            List<ItemStack> load = cargoLoadAll(b);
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
        if (targets.isEmpty() && hasCartWithoutStorage(tip)) {
            msg(player, EnumChatFormatting.RED, "This wagon has no storage (a plain minecart cannot hold items). Use a wagon with an inventory");
            return;
        }
        if (paired) {
            releasePaired(player, cell[0], (int) Math.round(tip - 1.0D), cell[1]);
            return;
        }
        if (!bucketBlocks.isEmpty()) {
            if (attachment == ATT_CLAW) {
                releaseLogLine(player, cell[0], (int) Math.round(tip - 1.0D), cell[1]);
            } else {
                releaseBucketCluster(player, cell[0], (int) Math.round(tip - 1.0D), cell[1]);
            }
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
        carrying = false;
        carryName = "";
        carryMeta = 0;
        carryTag = null;
        carryDrops.clear();
        sync();
    }

    /** Height of the block a hook at this column is resting on, or MIN_VALUE when it touches nothing. */
    private int touched(int x, int z, double tip) {
        int top = (int) Math.floor(tip - EPS);
        for (int y = top; y >= top - 1; y--) {
            if (!worldObj.getBlock(x, y, z).isAir(worldObj, x, y, z)) {
                return tip - (y + 1) > 0.6D ? Integer.MIN_VALUE : y;
            }
        }
        return Integer.MIN_VALUE;
    }

    /**
     * Two-hook pick: both hooks must rest on blocks of one level. Everything between them is taken, and the
     * row continues outwards over identical plain blocks, up to MAX_LOG_LINE blocks in total.
     * Returns false when neither hook touches anything, so the ordinary single pick can run.
     */
    private boolean grabPaired(EntityPlayer player, double tip) {
        int lx = -DZ[dir], lz = DX[dir];
        int[] k = new int[2];
        int[] level = new int[2];
        int along = 0;
        for (int i = 0; i < 2; i++) {
            double off = t + (i == 0 ? -1 : 1) * hookSpread();
            int x = (int) Math.floor(hookWorldX(s, off));
            int z = (int) Math.floor(hookWorldZ(s, off));
            k[i] = (x - xCoord) * lx + (z - zCoord) * lz;
            along = (x - xCoord) * DX[dir] + (z - zCoord) * DZ[dir];
            level[i] = touched(x, z, tip);
        }
        if (level[0] == Integer.MIN_VALUE && level[1] == Integer.MIN_VALUE) return false;
        if (level[0] != level[1]) {
            msg(player, EnumChatFormatting.YELLOW, "Both hooks must rest on the load at the same height");
            return true;
        }
        int y = level[0];
        int lo = Math.min(k[0], k[1]), hi = Math.max(k[0], k[1]);
        int anchor = (int) Math.floor((lo + hi) * 0.5D);
        int bx = xCoord + DX[dir] * along, bz = zCoord + DZ[dir] * along;

        double ns = along;
        double nt = anchor - centerOffset();
        if (ns < minS() - EPS || ns > maxS() + EPS || Math.abs(nt) > trolleyRange() + EPS) {
            msg(player, EnumChatFormatting.RED, "The load is at the very edge of the crane's reach");
            return true;
        }

        if (hi - lo + 1 > pairLimit()) {
            msg(player, EnumChatFormatting.YELLOW, "The hooks are too far apart: this crane lifts at most " + pairLimit() + " blocks at once");
            return true;
        }
        List<Integer> cells = new ArrayList<Integer>();
        for (int i = lo; i <= hi; i++) {
            int x = bx + lx * i, z = bz + lz * i;
            boolean hook = i == k[0] || i == k[1];
            if (!hook && worldObj.getBlock(x, y, z).isAir(worldObj, x, y, z)) continue;
            String problem = liftProblem(worldObj, player, x, y, z);
            if (problem != null) {
                msg(player, EnumChatFormatting.RED, problem);
                return true;
            }
            cells.add(i);
        }
        for (int side = -1; side <= 1; side += 2) {
            int from = side < 0 ? lo : hi;
            int fx = bx + lx * from, fz = bz + lz * from;
            Block base = worldObj.getBlock(fx, y, fz);
            int meta = worldObj.getBlockMetadata(fx, y, fz);
            if (worldObj.getTileEntity(fx, y, fz) != null) continue;
            for (int i = from + side; cells.size() < pairLimit(); i += side) {
                int x = bx + lx * i, z = bz + lz * i;
                if (worldObj.getBlock(x, y, z) != base || worldObj.getBlockMetadata(x, y, z) != meta
                    || worldObj.getTileEntity(x, y, z) != null || liftProblem(worldObj, player, x, y, z) != null) break;
                cells.add(i);
            }
        }

        bucketBlocks.clear();
        carryDrops.clear();
        carryTag = null;
        pairTags = new NBTTagList();
        pairSealed = false;
        for (int i : cells) {
            int x = bx + lx * i, z = bz + lz * i;
            Block b = worldObj.getBlock(x, y, z);
            int meta = worldObj.getBlockMetadata(x, y, z);
            String name = Block.blockRegistry.getNameForObject(b);
            TileEntity te = worldObj.getTileEntity(x, y, z);
            List<ItemStack> drops = new ArrayList<ItemStack>();
            NBTTagCompound saved = new NBTTagCompound();
            if (te != null) {
                te.writeToNBT(saved);
                drops.addAll(BlockPackerRegistry.pack(b, meta, te));
                if (drops.isEmpty()) pairSealed = true;
                if (worldObj.getBlock(x, y, z) == b) {
                    TileEntity left = worldObj.getTileEntity(x, y, z);
                    if (left instanceof IInventory) {
                        IInventory inv = (IInventory) left;
                        for (int n = 0; n < inv.getSizeInventory(); n++) inv.setInventorySlotContents(n, null);
                    }
                    if (left != null) worldObj.removeTileEntity(x, y, z);
                }
            }
            if (drops.isEmpty()) {
                Item item = Item.getItemFromBlock(b);
                if (item != null) drops.add(new ItemStack(item, 1, b.damageDropped(meta)));
            }
            carryDrops.addAll(drops);
            pairTags.appendTag(saved);
            bucketBlocks.add(new TileEntityPortCrane.ClusterEntry(lx * (i - anchor), 0, lz * (i - anchor), name, meta));
            if (worldObj.getBlock(x, y, z) == b) worldObj.setBlock(x, y, z, Blocks.air, 0, 3);
        }
        carrying = true;
        paired = true;
        carryName = bucketBlocks.get(0).blockName;
        carryMeta = bucketBlocks.get(0).meta;
        s = targetS = ns;
        t = targetT = nt;
        targetH = h;
        moving = false;
        sync();
        return true;
    }

    /** Puts a two-hook load down in one piece: it stops as soon as any part of it finds support. */
    private void releasePaired(EntityPlayer player, int cx, int baseY, int cz) {
        int y = Math.max(1, baseY);
        if (!logLineFree(player, cx, y, cz, true)) {
            msg(player, EnumChatFormatting.YELLOW, "There is no free space to put the load here");
            return;
        }
        while (y > 1 && logLineFree(player, cx, y - 1, cz, false)) y--;
        for (int i = 0; i < bucketBlocks.size(); i++) {
            TileEntityPortCrane.ClusterEntry e = bucketBlocks.get(i);
            Block b = e.getBlock();
            if (b == null) continue;
            int x = cx + e.dx, z = cz + e.dz;
            worldObj.setBlock(x, y, z, b, e.meta, 3);
            NBTTagCompound saved = pairTags.getCompoundTagAt(i);
            TileEntity te = saved.hasKey("id") ? worldObj.getTileEntity(x, y, z) : null;
            if (te != null) {
                saved.setInteger("x", x);
                saved.setInteger("y", y);
                saved.setInteger("z", z);
                te.readFromNBT(saved);
                te.markDirty();
                worldObj.markBlockForUpdate(x, y, z);
            }
        }
        clearLoad();
        sync();
    }

    private List<ItemStack> cargoLoadAll(Block single) {
        if (paired) {
            List<ItemStack> all = new ArrayList<ItemStack>();
            if (!pairSealed) {
                for (ItemStack st : carryDrops) all.add(st.copy());
            }
            return all;
        }
        if (bucketBlocks.isEmpty()) return cargoLoad(single);
        List<ItemStack> load = new ArrayList<ItemStack>();
        for (TileEntityPortCrane.ClusterEntry e : bucketBlocks) {
            Block cb = e.getBlock();
            if (cb == null) continue;
            Item item = Item.getItemFromBlock(cb);
            if (item != null) load.add(new ItemStack(item, 1, cb.damageDropped(e.meta)));
        }
        return load;
    }

    private void updateAttachmentFromSlot() {
        if (worldObj != null && worldObj.isRemote) return;
        int next = ATT_WINCH;
        if (slots[1] != null && slots[1].getItem() instanceof ItemCraneAttachment) {
            next = ((ItemCraneAttachment) slots[1].getItem()).attachmentType;
        }
        if (next != attachment) {
            attachment = next;
            h = clamp(h, HOOK_MIN, maxH());
            targetH = clamp(targetH, HOOK_MIN, maxH());
            sync();
        }
    }

    public boolean canLiftWithAttachment(Block b, int meta) {
        if (b == null || b == Blocks.air) return false;
        if (attachment == ATT_WINCH) return true;

        String regName = Block.blockRegistry.getNameForObject(b);
        String nameLow = regName != null ? regName.toLowerCase() : "";
        String unlocLow = b.getUnlocalizedName() != null ? b.getUnlocalizedName().toLowerCase() : "";

        if (attachment == ATT_BUCKET) {
            if (b == Blocks.sand || b == Blocks.gravel || b == Blocks.dirt || b == Blocks.grass
                || b == Blocks.clay || b == Blocks.cobblestone || b == Blocks.coal_block
                || b == Blocks.soul_sand || b == Blocks.mycelium || b == Blocks.farmland
                || b.getMaterial() == Material.sand || b.getMaterial() == Material.ground
                || b.getMaterial() == Material.grass || b.getMaterial() == Material.clay) {
                return true;
            }
            return nameLow.contains("sand") || nameLow.contains("dirt") || nameLow.contains("gravel")
                || nameLow.contains("lignite") || nameLow.contains("brown_coal") || nameLow.contains("clay")
                || unlocLow.contains("sand") || unlocLow.contains("lignite") || unlocLow.contains("brown_coal");
        }

        if (attachment == ATT_CLAW) {
            if (b == Blocks.log || b == Blocks.log2 || b == Blocks.planks
                || b.getMaterial() == Material.wood
                || nameLow.contains("log") || nameLow.contains("plank") || nameLow.contains("wood")) {
                return true;
            }
            if (b == Blocks.iron_block || b == Blocks.diamond_block
                || b == Blocks.emerald_block || b == Blocks.redstone_block) {
                return true;
            }
            return nameLow.contains("scrap") || unlocLow.contains("scrap");
        }
        return false;
    }

    private boolean grabEntity(EntityPlayer player, double tip) {
        double wx = hookWorldX(s, t);
        double wz = hookWorldZ(s, t);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(wx - 1.3D, tip - 2.2D, wz - 1.3D, wx + 1.3D, tip + 0.5D, wz + 1.3D);
        List<?> players = worldObj.getEntitiesWithinAABB(EntityPlayer.class, box);
        for (Object o : players) {
            EntityPlayer target = (EntityPlayer) o;
            if (target != player && !target.isDead && target.ridingEntity == null) {
                grabbedEntityId = target.getEntityId();
                grabbedPlayerName = target.getCommandSenderName();
                carrying = true;
                sync();
                return true;
            }
        }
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
        if (best == null) return false;
        grabbedEntityId = best.getEntityId();
        String nm = best.getCommandSenderName();
        grabbedPlayerName = (nm == null || nm.isEmpty()) ? "mob" : nm;
        carrying = true;
        sync();
        return true;
    }

    private void holdGrabbedEntity() {
        Entity e = worldObj.getEntityByID(grabbedEntityId);
        if (e instanceof net.minecraft.entity.EntityLivingBase && !e.isDead) {
            net.minecraft.entity.EntityLivingBase gp = (net.minecraft.entity.EntityLivingBase) e;
            if (gp instanceof EntityPlayer && ((EntityPlayer) gp).isSneaking()) {
                clearLoad();
                sync();
                return;
            }
            double gx = hookWorldX(s, t);
            double gz = hookWorldZ(s, t);
            double gy = yCoord + hookTipLocal(h) - (gp instanceof EntityPlayer ? 1.9D : 0.2D + gp.height);
            gp.setPositionAndUpdate(gx, gy, gz);
            gp.motionX = 0.0D;
            gp.motionY = 0.0D;
            gp.motionZ = 0.0D;
            gp.fallDistance = 0.0F;
        } else {
            clearLoad();
            sync();
        }
    }

    /** Client side: keeps a lifted mob glued to the hook every tick, so its own gravity does not make it jitter. */
    private void pinClientGrabbed() {
        if (clientGrabId < 0 || !carrying) return;
        Entity e = worldObj.getEntityByID(clientGrabId);
        if (!(e instanceof net.minecraft.entity.EntityLivingBase) || e instanceof EntityPlayer || e.isDead) return;
        double gx = hookWorldX(s, t);
        double gz = hookWorldZ(s, t);
        double gy = yCoord + hookTipLocal(h) - (0.2D + e.height);
        e.setPosition(gx, gy, gz);
        e.motionX = 0.0D;
        e.motionY = 0.0D;
        e.motionZ = 0.0D;
        e.fallDistance = 0.0F;
    }

    private boolean trackAlongX() {
        return (dir & 1) == 0;
    }

    private static final int BUCKET_WAGON_LOAD = 12;

    /**
     * Bucket over a wagon: takes up to 12 blocks of loose material from the first suitable slot.
     * Returns true when a wagon was under the hook (the grab is handled, with or without a result).
     */
    private boolean grabBucketFromWagon(EntityPlayer player, double tip) {
        List<Entity> targets = findCargoTargets(tip);
        if (targets.isEmpty()) return false;
        for (Entity e : targets) {
            if (!(e instanceof IInventory)) continue;
            IInventory inv = (IInventory) e;
            for (int slot = 0; slot < inv.getSizeInventory(); slot++) {
                ItemStack st = inv.getStackInSlot(slot);
                if (st == null || st.stackSize <= 0 || !(st.getItem() instanceof net.minecraft.item.ItemBlock)) continue;
                Block b = Block.getBlockFromItem(st.getItem());
                if (b == null || b == Blocks.air) continue;
                int meta = st.getItem().getMetadata(st.getItemDamage());
                if (b.hasTileEntity(meta) || b instanceof BlockCraneRail || b instanceof BlockCraneController
                    || b instanceof BlockDummyable || b instanceof BlockLepDummy) continue;
                if (!canLiftWithAttachment(b, meta)) continue;
                String bName = Block.blockRegistry.getNameForObject(b);
                if (bName == null) continue;
                ItemStack taken = inv.decrStackSize(slot, Math.min(BUCKET_WAGON_LOAD, st.stackSize));
                if (taken == null || taken.stackSize <= 0) continue;
                inv.markDirty();
                fillBucketLoad(bName, meta, taken.stackSize);
                return true;
            }
        }
        msg(player, EnumChatFormatting.YELLOW, "There is no loose material in the wagon that the bucket can take");
        return true;
    }

    /** Lays {@code count} blocks out in the same 3x2x2 shape the bucket uses when it scoops from the ground (bottom layer first). */
    private void fillBucketLoad(String bName, int meta, int count) {
        bucketBlocks.clear();
        carryDrops.clear();
        carryTag = null;
        boolean alongX = trackAlongX();
        int[] ox = alongX ? new int[] { -1, 0, 1 } : new int[] { 0, 1 };
        int[] oz = alongX ? new int[] { 0, 1 } : new int[] { -1, 0, 1 };
        int left = count;
        for (int dy = -1; dy <= 0 && left > 0; dy++) {
            for (int dx : ox) {
                for (int dz : oz) {
                    if (left <= 0) break;
                    bucketBlocks.add(new TileEntityPortCrane.ClusterEntry(dx, dy, dz, bName, meta));
                    left--;
                }
            }
        }
        carrying = true;
        carryName = bName;
        carryMeta = meta;
        sync();
    }

    private void grabBucketCluster(EntityPlayer player, int cx, int cy, int cz) {
        bucketBlocks.clear();
        carryDrops.clear();
        boolean alongX = trackAlongX();
        int xMin = alongX ? cx - 1 : cx;
        int xMax = cx + 1;
        int zMin = alongX ? cz : cz - 1;
        int zMax = cz + 1;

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
                    if (worldObj.getTileEntity(wx, wy, wz) != null) continue;
                    String bName = Block.blockRegistry.getNameForObject(b);
                    bucketBlocks.add(new TileEntityPortCrane.ClusterEntry(wx - cx, dy, wz - cz, bName, meta));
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

    private void releaseBucketCluster(EntityPlayer player, int cx, int baseY, int cz) {
        List<TileEntityPortCrane.ClusterEntry> remaining = new ArrayList<TileEntityPortCrane.ClusterEntry>();
        Collections.sort(bucketBlocks, new Comparator<TileEntityPortCrane.ClusterEntry>() {
            @Override
            public int compare(TileEntityPortCrane.ClusterEntry a, TileEntityPortCrane.ClusterEntry b) {
                return Integer.compare(a.dy, b.dy);
            }
        });
        for (TileEntityPortCrane.ClusterEntry entry : bucketBlocks) {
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

    private void grabLogLine(EntityPlayer player, int cx, int cy, int cz) {
        bucketBlocks.clear();
        carryDrops.clear();

        Block base = worldObj.getBlock(cx, cy, cz);
        int baseMeta = worldObj.getBlockMetadata(cx, cy, cz);
        int species = baseMeta & 3;
        int orient = baseMeta & 12;
        boolean alongX = orient == 4 ? true : (orient == 8 ? false : trackAlongX());
        int ddx = alongX ? 1 : 0;
        int ddz = alongX ? 0 : 1;

        int availPos = 0, availNeg = 0;
        int maxSide = MAX_LOG_LINE - 1;
        while (availPos < maxSide && logCellOk(player, base, species, cx + ddx * (availPos + 1), cy, cz + ddz * (availPos + 1))) availPos++;
        while (availNeg < maxSide && logCellOk(player, base, species, cx - ddx * (availNeg + 1), cy, cz - ddz * (availNeg + 1))) availNeg++;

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
            bucketBlocks.add(new TileEntityPortCrane.ClusterEntry(ddx * i, 0, ddz * i, bName, meta));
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
        for (TileEntityPortCrane.ClusterEntry e : bucketBlocks) {
            Block b = e.getBlock();
            if (b == null) continue;
            worldObj.setBlock(cx + e.dx, y, cz + e.dz, b, e.meta, 3);
        }
        clearLoad();
        sync();
    }

    private boolean logLineFree(EntityPlayer player, int cx, int y, int cz, boolean checkProtection) {
        for (TileEntityPortCrane.ClusterEntry e : bucketBlocks) {
            int tx = cx + e.dx, tz = cz + e.dz;
            if (!isFreeForBlock(tx, y, tz)) return false;
            if (checkProtection && !worldObj.canMineBlock(player, tx, y, tz)) return false;
        }
        return true;
    }

    private void updateGhost() {
        if (!carrying || cargoOver || !grabbedPlayerName.isEmpty() || getCarriedBlock() == null) {
            ghostValid = false;
            return;
        }
        if ((worldObj.getTotalWorldTime() & 1L) != 0L) return;
        double tip = yCoord + hookTipLocal(h);
        int[] cell = hookCell();
        if (hasCartWithoutStorage(tip)) {
            ghostValid = false;
            return;
        }
        int y = (int) Math.round(tip - 1.0D);
        if (!bucketBlocks.isEmpty()) {
            ghostX = cell[0];
            ghostY = y;
            ghostZ = cell[1];
            ghostValid = true;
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
        bucketBlocks.clear();
        paired = false;
        pairSealed = false;
        pairTags = new NBTTagList();
        grabbedEntityId = -1;
        grabbedPlayerName = "";
    }

    private AxisAlignedBB cargoZone(double tip) {
        double bottom = tip - 1.0D;
        double wx = hookWorldX(s, t);
        double wz = hookWorldZ(s, t);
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
            if (e.isDead) continue;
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

    public void dropCarried() {
        if (worldObj == null || worldObj.isRemote || !carrying) return;
        if (!bucketBlocks.isEmpty() && !paired) {
            for (TileEntityPortCrane.ClusterEntry e : bucketBlocks) {
                Block cb = e.getBlock();
                if (cb == null) continue;
                Item item = Item.getItemFromBlock(cb);
                if (item == null) continue;
                worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 1.0D, zCoord + 0.5D,
                    new ItemStack(item, 1, cb.damageDropped(e.meta))));
            }
            clearLoad();
            return;
        }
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

    public void debugSweep(EntityPlayer player) {
        if (!assembled) {
            msg(player, EnumChatFormatting.RED, "Crane track is not assembled. Open the controller and press Rescan first");
            return;
        }
        if (power < POWER_PER_AXIS_TICK) {
            msg(player, EnumChatFormatting.RED, "The crane has no power");
            return;
        }
        double r = trolleyRange() - 0.5D;
        if (debugForward) {
            setTargets(maxS(), r, maxH());
        } else {
            setTargets(minS(), -r, HOOK_MIN + 1.0D);
        }
        debugForward = !debugForward;
    }

    public void paint(int dyeDamage) {
        color = DYE_COLORS[dyeDamage & 15];
        sync();
    }

    /** Zero for a single hook; otherwise half the distance between the two hooks of the spreader. */
    public double hookSpread() {
        return 0.0D;
    }

    /** Most blocks one two-hook pick can take. */
    public int pairLimit() {
        return MAX_LOG_LINE;
    }

    private boolean twinHooks() {
        return hookSpread() > 0.0D && attachment == ATT_WINCH;
    }

    public int minHeight() {
        return MIN_HEIGHT;
    }

    public int maxHeight() {
        return MAX_HEIGHT;
    }

    public void cycleHeight(EntityPlayer player) {
        height = height >= maxHeight() ? minHeight() : height + 1;
        rescan(player);
    }

    public void rescan(EntityPlayer player) {
        String err = doScan(true);
        if (err != null) {
            msg(player, EnumChatFormatting.RED, err);
        } else {
            msg(player, EnumChatFormatting.GREEN, "Crane track found: " + (span() - 1) + " free blocks between the rails, "
                + length + " blocks long, bridge height " + height + ". Right click with a Crane Rail to change the height, "
                + "with a dye to repaint, sneak + right click with an empty hand to test movement");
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

        height = (int) clamp(height, minHeight(), maxHeight());
        int need = Math.max(MIN_LEN, (int) Math.ceil(2.0D * halfFoot() + 1.0D));
        if (bestLen < need) {
            disassemble();
            return "The track is too short for this crane height: need at least " + need + " blocks of track, found " + bestLen;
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
                        + ": keep the space above the rails and the bridge row free up to height " + height;
                }
            }
            alignRails();
        }

        assembled = true;
        boolean changed = !wasAssembled || oldDir != dir || oldLen != length || oldStart != trackStart || oldPlus != railPlus || oldMinus != railMinus;
        double r = trolleyRange();
        s = clamp(s, minS(), maxS());
        t = clamp(t, -r, r);
        h = clamp(h, HOOK_MIN, maxH());
        targetS = clamp(targetS, minS(), maxS());
        targetT = clamp(targetT, -r, r);
        targetH = clamp(targetH, HOOK_MIN, maxH());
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
        if (!assembled && !moving) return;
        assembled = false;
        moving = false;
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
        int topCell = yCoord + height - 1;
        int depthCells = (int) Math.ceil(bridgeDepthOf(span()));
        int bottomCell = Math.max(yCoord + 1, yCoord + height - depthCells);
        int cant = cantileverOf(span()) + 2;

        for (int side = -1; side <= 1; side += 2) {
            int lat = side > 0 ? railPlus : -railMinus;
            for (int off = -legReach(); off <= legReach(); off++) {
                int rx = bx + lx * (lat + off);
                int rz = bz + lz * (lat + off);
                for (int y = yCoord + 1; y <= topCell; y++) {
                    if (blocksAt(rx, y, rz)) return new int[] { rx, y, rz };
                }
            }
        }
        for (int off = -(railMinus + cant); off <= railPlus + cant; off++) {
            int rx = bx + lx * off;
            int rz = bz + lz * off;
            for (int y = bottomCell; y <= topCell; y++) {
                if (blocksAt(rx, y, rz)) return new int[] { rx, y, rz };
            }
        }
        return null;
    }

    private boolean blocksAt(int x, int y, int z) {
        if (!worldObj.blockExists(x, y, z)) return true;
        Block b = worldObj.getBlock(x, y, z);
        return b.getMaterial().blocksMovement();
    }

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

    public void dropBattery() {
        if (worldObj == null || worldObj.isRemote) return;
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) continue;
            worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 1.0D, zCoord + 0.5D, slots[i]));
            slots[i] = null;
        }
    }

    @Override
    public int getSizeInventory() {
        return 2;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot >= 0 && slot < 2 ? slots[slot] : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (slot < 0 || slot >= 2 || slots[slot] == null) return null;
        ItemStack out;
        if (slots[slot].stackSize <= amount) {
            out = slots[slot];
            slots[slot] = null;
        } else {
            out = slots[slot].splitStack(amount);
            if (slots[slot].stackSize == 0) slots[slot] = null;
        }
        markDirty();
        if (slot == 1) updateAttachmentFromSlot();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        if (slot < 0 || slot >= 2 || slots[slot] == null) return null;
        ItemStack out = slots[slot];
        slots[slot] = null;
        return out;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot < 0 || slot >= 2) return;
        slots[slot] = stack;
        if (stack != null && stack.stackSize > getInventoryStackLimit()) stack.stackSize = getInventoryStackLimit();
        markDirty();
        if (slot == 1) updateAttachmentFromSlot();
    }

    @Override
    public String getInventoryName() {
        return "container.sovietCraneController";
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
    public void openInventory() {
    }

    @Override
    public void closeInventory() {
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (stack == null) return false;
        if (slot == 0) return stack.getItem() instanceof api.hbm.energymk2.IBatteryItem;
        if (slot == 1) return stack.getItem() instanceof ItemCraneAttachment;
        return false;
    }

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
        tag.setInteger("height", height);
        tag.setInteger("color", color);
        tag.setDouble("s", s);
        tag.setDouble("t", t);
        tag.setDouble("h", h);
        tag.setDouble("targetS", targetS);
        tag.setDouble("targetT", targetT);
        tag.setDouble("targetH", targetH);
        tag.setBoolean("moving", moving);
        tag.setBoolean("carrying", carrying);
        tag.setBoolean("cargoOver", cargoOver);
        tag.setBoolean("paired", paired);
        tag.setBoolean("pairSealed", pairSealed);
        tag.setTag("pairTags", pairTags.copy());
        tag.setString("carryName", carryName);
        tag.setInteger("carryMeta", carryMeta);
        tag.setString("grabbedPlayer", grabbedPlayerName);
        if (!bucketBlocks.isEmpty()) {
            NBTTagList cl = new NBTTagList();
            for (TileEntityPortCrane.ClusterEntry e : bucketBlocks) {
                NBTTagCompound c = new NBTTagCompound();
                c.setInteger("dx", e.dx);
                c.setInteger("dy", e.dy);
                c.setInteger("dz", e.dz);
                c.setString("name", e.blockName);
                c.setInteger("meta", e.meta);
                cl.appendTag(c);
            }
            tag.setTag("bucketBlocks", cl);
        }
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
        if (tag.hasKey("power")) {
            power = (long) clamp(tag.getLong("power"), 0, MAX_POWER);
        }
        if (worldObj == null || !worldObj.isRemote) {
            slots[0] = tag.hasKey("battery") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("battery")) : null;
            slots[1] = tag.hasKey("attSlot") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("attSlot")) : null;
        }
        assembled = tag.getBoolean("assembled");
        dir = tag.getInteger("dir") & 3;
        length = tag.getInteger("length");
        trackStart = tag.getInteger("trackStart");
        railPlus = (int) clamp(tag.hasKey("railPlus") ? tag.getInteger("railPlus") : MIN_SPAN / 2, 1, MAX_SPAN - 1);
        railMinus = (int) clamp(tag.hasKey("railMinus") ? tag.getInteger("railMinus") : MIN_SPAN / 2, 1, MAX_SPAN - 1);
        height = (int) clamp(tag.hasKey("height") ? tag.getInteger("height") : DEFAULT_HEIGHT, minHeight(), maxHeight());
        color = tag.hasKey("color") ? tag.getInteger("color") : DEFAULT_COLOR;
        s = tag.getDouble("s");
        t = tag.getDouble("t");
        h = tag.getDouble("h");
        targetS = tag.getDouble("targetS");
        targetT = tag.getDouble("targetT");
        targetH = tag.getDouble("targetH");
        moving = tag.getBoolean("moving");
        carrying = tag.getBoolean("carrying");
        cargoOver = tag.getBoolean("cargoOver");
        paired = tag.getBoolean("paired");
        pairSealed = tag.getBoolean("pairSealed");
        pairTags = (NBTTagList) tag.getTagList("pairTags", 10).copy();
        carryName = tag.getString("carryName");
        carryMeta = tag.getInteger("carryMeta");
        attachment = tag.hasKey("attachment") ? (tag.getInteger("attachment") % 3) : ATT_WINCH;
        grabbedPlayerName = tag.getString("grabbedPlayer");
        clientGrabId = (worldObj != null && worldObj.isRemote && tag.hasKey("grabId")) ? tag.getInteger("grabId") : -1;
        bucketBlocks.clear();
        if (tag.hasKey("bucketBlocks")) {
            NBTTagList cl = tag.getTagList("bucketBlocks", 10);
            for (int i = 0; i < cl.tagCount(); i++) {
                NBTTagCompound c = cl.getCompoundTagAt(i);
                bucketBlocks.add(new TileEntityPortCrane.ClusterEntry(
                    c.getInteger("dx"), c.getInteger("dy"), c.getInteger("dz"),
                    c.getString("name"), c.getInteger("meta")));
            }
        }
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
        prevT = t;
        prevH = h;
    }
    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        tag.removeTag("carryDrops");
        tag.removeTag("carryTag");
        tag.removeTag("pairTags");
        tag.removeTag("power");
        tag.setInteger("grabId", grabbedEntityId);
        tag.removeTag("battery");
        tag.removeTag("attSlot");
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        boolean wasAssembled = assembled;
        readFromNBT(pkt.func_148857_g());
        if (worldObj != null && assembled != wasAssembled) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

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
        int pad = span() + cantileverOf(span()) + 4;
        return AxisAlignedBB.getBoundingBox(
            Math.min(sx, ex) - pad, yCoord, Math.min(sz, ez) - pad,
            Math.max(sx, ex) + pad + 1, yCoord + height + 4, Math.max(sz, ez) + pad + 1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 65536.0D;
    }
}
