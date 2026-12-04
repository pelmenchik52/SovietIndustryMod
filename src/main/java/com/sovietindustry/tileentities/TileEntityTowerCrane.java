package com.sovietindustry.tileentities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.hbm.blocks.BlockDummyable;
import com.sovietindustry.blocks.BlockCraneController;
import com.sovietindustry.blocks.BlockCraneRail;
import com.sovietindustry.blocks.BlockLepDummy;
import com.sovietindustry.blocks.BlockPortCraneController;
import com.sovietindustry.blocks.BlockTowerCraneTop;
import com.sovietindustry.cargo.BlockPackerRegistry;
import com.sovietindustry.cargo.CargoRegistry;
import com.sovietindustry.cargo.LiftRules;
import com.sovietindustry.crane.TowerCraneGeo;
import com.sovietindustry.entity.EntityTowerCraneSeat;
import com.sovietindustry.items.ItemCraneAttachment;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecart;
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
import net.minecraft.block.material.Material;

/**
 * Верхня частина баштового крана КБ-674: люк знизу, кабіна, поворот стріли, візок, гак.
 * Рух крокується однаково на клієнті й сервері; сервер періодично виправляє значення.
 *
 * Вантаж (як у козлового й портового кранів): насадка ставиться ПКМ по блоку крана предметом
 * ItemCraneAttachment; у кабіні клавіша G хапає/відпускає.
 *   гак    — один блок (будь-який дозволений), блок із даними (скриня) зберігає вміст;
 *   ківш   — кластер 2x2x3 піску, землі тощо;
 *   клешня — лінія колод до 9 шт., дерево, метал, брухт, а також гравці й моби.
 * Вантаж можна опустити у вагон (CargoRegistry), як у інших кранів.
 */
public class TileEntityTowerCrane extends TileEntity {

    public static final double SPEED_PHI  = 0.45D;   // градусів/тік
    public static final double SPEED_TROL = 0.10D;   // блоків/тік
    public static final double SPEED_ROPE = 0.15D;   // блоків/тік
    private static final int CMD_TIMEOUT = 12;
    public static final int DEFAULT_COLOR = 0xC8341E;

    public static final int ATT_WINCH = LiftRules.WINCH;
    public static final int ATT_BUCKET = LiftRules.BUCKET;
    public static final int ATT_CLAW = LiftRules.CLAW;

    /** Висота провушини насадки над точкою кріплення. Має збігатися з ModelCraneAttachments (як у козлового). */
    public static final double BUCKET_EYE = TileEntityCraneController.BUCKET_EYE;
    public static final double CLAW_EYE = TileEntityCraneController.CLAW_EYE;
    public static final int MAX_LOG_LINE = 9;

    private static final double EPS = 0.001D;
    private static final double CARGO_REACH = 3.0D;

    /** Кут стріли: напрям u у світі = (cos phi, sin phi) по (x, z). */
    public double phi = 0.0D, prevPhi = 0.0D;
    public double trol = 14.0D, prevTrol = 14.0D;
    /** Довжина троса від візка до його кінця (провушини насадки або верху гака). */
    public double rope = 8.0D, prevRope = 8.0D;
    public int vSlew, vTrol, vRope;
    public int color = DEFAULT_COLOR;

    // ------------------------------------------------------------ вантаж і насадка

    public int attachment = ATT_WINCH;
    /** Встановлена насадка (лише сервер). */
    private ItemStack attItem = null;

    public boolean carrying = false;
    public String carryName = "";
    public int carryMeta = 0;
    private NBTTagCompound carryTag = null;
    private final List<ItemStack> carryDrops = new ArrayList<ItemStack>();
    /** Чи вантаж зараз над вагоном-приймачем. */
    public boolean cargoOver = false;
    /** Кластер ковша або лінія колод клешні (світові зсуви dx/dy/dz від клітинки під гаком). */
    public final List<TileEntityPortCrane.ClusterEntry> bucketBlocks = new ArrayList<TileEntityPortCrane.ClusterEntry>();
    private int grabbedEntityId = -1;
    public String grabbedPlayerName = "";

    /** Куди ляже вантаж (клієнт, для CranePlacementGhost). */
    public boolean ghostValid = false;
    public int ghostX, ghostY, ghostZ;

    // команди приходять з мережевого потоку — лише записуємо, застосовує updateEntity
    private volatile int cmdSlew, cmdTrol, cmdRope;
    private volatile long cmdTick = -1000L;

    private int seatEntityId = -1;
    private int syncTimer = 0;
    private int tickCounter = 0;

    // ------------------------------------------------------------ геометрія сидіння

    public double[] seatPos(double ph) {
        double a = Math.toRadians(ph);
        double mx = TowerCraneGeo.RIDER_U * Math.cos(a) - TowerCraneGeo.SEAT_W * Math.sin(a);
        double mz = TowerCraneGeo.RIDER_U * Math.sin(a) + TowerCraneGeo.SEAT_W * Math.cos(a);
        return new double[] { xCoord + 0.5D + mx, yCoord + TowerCraneGeo.SEAT_Y, zCoord + 0.5D + mz };
    }

    /** Yaw гравця, який дивиться вздовж стріли. */
    public float seatYaw() {
        return (float) (phi - 90.0D);
    }

    public void setPhiInstant(double p) {
        phi = prevPhi = ((p % 360.0D) + 360.0D) % 360.0D;
        sync();
    }

    // ------------------------------------------------------------ положення гака у світі

    public double hookWorldX(double ph, double tr) {
        return xCoord + 0.5D + tr * Math.cos(Math.toRadians(ph));
    }

    public double hookWorldZ(double ph, double tr) {
        return zCoord + 0.5D + tr * Math.sin(Math.toRadians(ph));
    }

    /** Від кінця троса до точки, де вантаж торкається насадки. */
    public double tipDrop() {
        return attachment == ATT_BUCKET ? BUCKET_EYE
            : (attachment == ATT_CLAW ? CLAW_EYE : TowerCraneGeo.HOOK_TIP_DROP);
    }

    /** Висота точки кріплення вантажу над yCoord при довжині троса r. Спільна з рендером. */
    public double hookTipLocal(double r) {
        return TowerCraneGeo.CABLE_Y - r - tipDrop();
    }

    /** Точка під гаком для сірого прицільного «привида» (клієнт): {x, висота низу гака, z}, з інтерполяцією. */
    public double[] aimPoint(float pt) {
        double dPhi = phi - prevPhi;
        double iPhi = Math.abs(dPhi) > 180.0D ? phi : prevPhi + dPhi * pt;
        double iT = prevTrol + (trol - prevTrol) * pt;
        double iR = prevRope + (rope - prevRope) * pt;
        return new double[] { hookWorldX(iPhi, iT), yCoord + hookTipLocal(iR), hookWorldZ(iPhi, iT) };
    }

    private int[] hookCell() {
        return new int[] { (int) Math.floor(hookWorldX(phi, trol)), (int) Math.floor(hookWorldZ(phi, trol)) };
    }

    private boolean blocksAt(int x, int y, int z) {
        if (y < 0) return true;
        if (!worldObj.blockExists(x, y, z)) return true;
        return worldObj.getBlock(x, y, z).getMaterial().blocksMovement();
    }

    /** Чи входить гак (або куб вантажу під ним) у тверді блоки. Незавантажений чанк вважається перешкодою. */
    private boolean hookBlocked(double ph, double tr, double r) {
        double wx = hookWorldX(ph, tr);
        double wz = hookWorldZ(ph, tr);
        double tip = yCoord + hookTipLocal(r);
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

    // ------------------------------------------------------------ тик

    @Override
    public void updateEntity() {
        if (worldObj == null) return;
        prevPhi = phi;
        prevTrol = trol;
        prevRope = rope;

        if (!worldObj.isRemote) {
            boolean fresh = worldObj.getTotalWorldTime() - cmdTick <= CMD_TIMEOUT;
            int ns = fresh ? cmdSlew : 0;
            int nt = fresh ? cmdTrol : 0;
            int nr = fresh ? cmdRope : 0;
            if (ns != vSlew || nt != vTrol || nr != vRope) {
                vSlew = ns;
                vTrol = nt;
                vRope = nr;
                syncTimer = 0;
                sync();
            }
        }

        if (vSlew != 0 || vTrol != 0 || vRope != 0) {
            step();
            if (!worldObj.isRemote && ++syncTimer >= 10) {
                syncTimer = 0;
                sync();
            }
        }

        if (worldObj.isRemote) {
            updateGhost();
            return;
        }

        if (grabbedEntityId >= 0) holdGrabbedEntity();

        if (carrying && grabbedEntityId < 0) {
            if (++tickCounter % 5 == 0) {
                Block cb = getCarriedBlock();
                boolean over = cb != null && !cargoLoadAll(cb).isEmpty() && !findCargoTargets(yCoord + hookTipLocal(rope)).isEmpty();
                if (over != cargoOver) {
                    cargoOver = over;
                    sync();
                }
            }
        } else if (cargoOver) {
            cargoOver = false;
            sync();
        }
    }

    /**
     * Один крок руху. Кожна вісь перевіряється на зіткнення гака (або вантажу на ньому) з блоками: однаково
     * на клієнті й сервері, тож швидкості не чіпаємо, а вісь, що впирається в блок, просто стоїть.
     */
    private void step() {
        if (vSlew != 0) {
            double np = normPhi(phi + vSlew * SPEED_PHI);
            if (!(hookBlocked(np, trol, rope) && !hookBlocked(phi, trol, rope))) {
                if (np < phi - 180.0D) prevPhi -= 360.0D;       // перехід через 0/360 без стрибка інтерполяції
                else if (np > phi + 180.0D) prevPhi += 360.0D;
                phi = np;
            }
        }
        if (vTrol != 0) {
            double nt = clamp(trol + vTrol * SPEED_TROL, TowerCraneGeo.TROL_MIN, TowerCraneGeo.TROL_MAX);
            if (!(hookBlocked(phi, nt, rope) && !hookBlocked(phi, trol, rope))) trol = nt;
        }
        if (vRope != 0) {
            double nr = clamp(rope - vRope * SPEED_ROPE, TowerCraneGeo.ROPE_MIN, TowerCraneGeo.ROPE_MAX);
            if (!(hookBlocked(phi, trol, nr) && !hookBlocked(phi, trol, rope))) rope = nr;
        }
    }

    private static double normPhi(double p) {
        p %= 360.0D;
        return p < 0.0D ? p + 360.0D : p;
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /** slew: +1 = за годинниковою (D), trol: +1 = виліт (W), rope: +1 = гак угору (R), action: 1 = хапати/відпустити (G). */
    public void cabCommand(EntityPlayer player, int slew, int trolDir, int ropeDir, int action) {
        if (worldObj == null) return;
        cmdSlew = (int) clamp(slew, -1, 1);
        cmdTrol = (int) clamp(trolDir, -1, 1);
        cmdRope = (int) clamp(ropeDir, -1, 1);
        cmdTick = worldObj.getTotalWorldTime();
        if (action == 1 && !worldObj.isRemote) {
            if (carrying) release(player); else grab(player);
        }
    }

    public void stopAll() {
        cmdSlew = cmdTrol = cmdRope = 0;
    }

    // ------------------------------------------------------------ вхід через люк

    private EntityTowerCraneSeat currentSeat() {
        if (seatEntityId < 0 || worldObj == null) return null;
        Entity e = worldObj.getEntityByID(seatEntityId);
        if (e instanceof EntityTowerCraneSeat && !e.isDead) return (EntityTowerCraneSeat) e;
        seatEntityId = -1;
        return null;
    }

    public void enter(EntityPlayer player) {
        if (worldObj == null || worldObj.isRemote || player == null) return;
        if (player.ridingEntity != null) return;
        EntityTowerCraneSeat seat = currentSeat();
        if (seat != null && seat.hasRiderOrPending()) {
            player.addChatMessage(new ChatComponentTranslation("msg.towercrane.occupied"));
            return;
        }
        if (seat != null) seat.setDead();

        seat = new EntityTowerCraneSeat(worldObj, xCoord, yCoord, zCoord);
        double[] p = seatPos(phi);
        seat.setPosition(p[0], p[1], p[2]);
        seat.rotationYaw = seatYaw();
        seat.setEntry(player.posX, player.boundingBox.minY, player.posZ);
        seat.setPendingRider(player.getEntityId());
        worldObj.spawnEntityInWorld(seat);
        seatEntityId = seat.getEntityId();
        player.addChatMessage(new ChatComponentTranslation("msg.towercrane.hint"));
        msg(player, EnumChatFormatting.GRAY, "G: grab / release the load");
    }

    // ------------------------------------------------------------ насадка (ківш, клешня)

    /** ПКМ предметом-насадкою по блоку крана. Якщо насадка вже стоїть, вона повертається гравцеві. */
    public boolean installAttachment(EntityPlayer player, ItemStack held) {
        if (worldObj == null || worldObj.isRemote || held == null || !(held.getItem() instanceof ItemCraneAttachment)) return false;
        if (carrying) {
            msg(player, EnumChatFormatting.YELLOW, "Release the load before changing the attachment");
            return false;
        }
        ItemStack old = attItem;
        attItem = held.copy();
        attItem.stackSize = 1;
        held.stackSize--;
        giveToPlayer(player, old);
        applyAttachmentChange();
        return true;
    }

    /** Shift + ПКМ порожньою рукою: зняти насадку. */
    public boolean removeAttachment(EntityPlayer player) {
        if (worldObj == null || worldObj.isRemote || attItem == null) return false;
        if (carrying) {
            msg(player, EnumChatFormatting.YELLOW, "Release the load before changing the attachment");
            return false;
        }
        ItemStack old = attItem;
        attItem = null;
        giveToPlayer(player, old);
        applyAttachmentChange();
        return true;
    }

    private void giveToPlayer(EntityPlayer player, ItemStack st) {
        if (st == null) return;
        if (player == null || !player.inventory.addItemStackToInventory(st)) {
            worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 1.0D, zCoord + 0.5D, st));
        }
    }

    private void applyAttachmentChange() {
        attachment = (attItem != null && attItem.getItem() instanceof ItemCraneAttachment)
            ? ((ItemCraneAttachment) attItem.getItem()).attachmentType : ATT_WINCH;
        // точка кріплення змінила висоту: не лишаємо насадку в землі
        int guard = 0;
        while (hookBlocked(phi, trol, rope) && rope > TowerCraneGeo.ROPE_MIN && guard++ < 400) {
            rope = Math.max(TowerCraneGeo.ROPE_MIN, rope - 0.25D);
        }
        prevRope = rope;
        sync();
    }

    // ------------------------------------------------------------ захоплення

    public Block getCarriedBlock() {
        if (!carrying) return null;
        if (!bucketBlocks.isEmpty()) return bucketBlocks.get(0).getBlock();
        Block b = Block.getBlockFromName(carryName);
        return (b == null || b == Blocks.air) ? null : b;
    }

    /** Чи можна цей блок піднімати краном. Повертає null, якщо можна, інакше причину. */
    private String liftProblem(World w, EntityPlayer player, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        if (b.isAir(w, x, y, z) || b.getMaterial().isLiquid()) return "There is nothing to lift under the hook";
        if (b instanceof BlockCraneRail) return "Crane rails cannot be lifted";
        if (b.getBlockHardness(w, x, y, z) < 0.0F) return "This block is unbreakable";
        if (b instanceof BlockCraneController || b instanceof BlockPortCraneController
            || b instanceof BlockTowerCraneTop || b instanceof BlockDummyable || b instanceof BlockLepDummy
            || w.getTileEntity(x, y, z) instanceof TileEntityLepPylon) {
            return "Multiblock parts cannot be lifted (they would break the structure)";
        }
        if (Block.getIdFromBlock(b) == 0 || Block.blockRegistry.getNameForObject(b) == null) return "This block cannot be lifted";
        if (!w.canMineBlock(player, x, y, z)) return "You cannot lift blocks here (protected area)";
        if (!LiftRules.canLift(attachment, b)) return "This attachment cannot lift " + b.getLocalizedName();
        return null;
    }

    private void grab(EntityPlayer player) {
        double tip = yCoord + hookTipLocal(rope);

        // 1. Клешня може підхопити гравця або моба під собою
        if (attachment == ATT_CLAW && grabEntity(player, tip)) return;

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

        // 2. Ківш: кластер 2 x 3 x 2
        if (attachment == ATT_BUCKET) {
            grabBucketCluster(player, cell[0], found, cell[1]);
            return;
        }
        // 3. Клешня: лінія колод
        if (attachment == ATT_CLAW && isLogBlock(worldObj.getBlock(cell[0], found, cell[1]))) {
            grabLogLine(player, cell[0], found, cell[1]);
            return;
        }

        // 4. Гак (або клешня) і один блок. Гак стає точно над центром клітинки, інакше вантаж чіпляв би сусідні блоки.
        double dx = cell[0] + 0.5D - (xCoord + 0.5D);
        double dz = cell[1] + 0.5D - (zCoord + 0.5D);
        double r = Math.sqrt(dx * dx + dz * dz);
        if (r < TowerCraneGeo.TROL_MIN - 0.3D || r > TowerCraneGeo.TROL_MAX + 0.3D) {
            msg(player, EnumChatFormatting.RED, "The block is at the very edge of the crane's reach");
            return;
        }
        double nphi = normPhi(Math.toDegrees(Math.atan2(dz, dx)));

        Block b = worldObj.getBlock(cell[0], found, cell[1]);
        carryMeta = worldObj.getBlockMetadata(cell[0], found, cell[1]);
        carryName = Block.blockRegistry.getNameForObject(b);
        carryTag = null;
        carryDrops.clear();
        TileEntity te = worldObj.getTileEntity(cell[0], found, cell[1]);
        if (te != null) {
            // Зберігаємо все, що знає блок, а потім звільняємо його інвентар, інакше при знятті блока
            // скриня викинула б вміст на землю (дублювання).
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
        phi = prevPhi = nphi;
        trol = prevTrol = clamp(r, TowerCraneGeo.TROL_MIN, TowerCraneGeo.TROL_MAX);
        sync();
    }

    /** Відпускає вантаж у клітинку під гаком, у вагон під ним, або відпускає істоту. */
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
        double tip = yCoord + hookTipLocal(rope);
        int[] cell = hookCell();

        // Якщо під вантажем вагон (або інша сутність-приймач), вантаж кладеться в нього, а не у світ.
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
        if (hasCartWithoutStorage(tip)) {
            msg(player, EnumChatFormatting.RED, "This wagon has no storage (a plain minecart cannot hold items). Use a wagon with an inventory");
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
        clearLoad();
        sync();
    }

    // ------------------------------------------------------------ істоти (клешня)

    private boolean grabEntity(EntityPlayer player, double tip) {
        double wx = hookWorldX(phi, trol);
        double wz = hookWorldZ(phi, trol);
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
        List<?> mobs = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box);
        EntityLivingBase best = null;
        double bestD = Double.MAX_VALUE;
        for (Object o : mobs) {
            EntityLivingBase m = (EntityLivingBase) o;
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

    /** Утримання підхопленої істоти під клешнею. Гравець може вирватися, натиснувши Shift. */
    private void holdGrabbedEntity() {
        Entity e = worldObj.getEntityByID(grabbedEntityId);
        if (e instanceof EntityLivingBase && !e.isDead) {
            EntityLivingBase gp = (EntityLivingBase) e;
            if (gp instanceof EntityPlayer && ((EntityPlayer) gp).isSneaking()) {
                clearLoad();
                sync();
                return;
            }
            double gx = hookWorldX(phi, trol);
            double gz = hookWorldZ(phi, trol);
            double gy = yCoord + hookTipLocal(rope) - (gp instanceof EntityPlayer ? 1.9D : 0.2D + gp.height);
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

    // ------------------------------------------------------------ ківш

    /** Довга сторона ковша й колод іде вздовж стріли: true, якщо стріла ближча до осі X. */
    private boolean boomAlongX() {
        double a = Math.toRadians(phi);
        return Math.abs(Math.cos(a)) >= Math.abs(Math.sin(a));
    }

    /** Захоплення кластера 2 (ширина) x 2 (висота) x 3 (довжина вздовж стріли) ковшем. */
    private void grabBucketCluster(EntityPlayer player, int cx, int cy, int cz) {
        bucketBlocks.clear();
        carryDrops.clear();
        boolean alongX = boomAlongX();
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

    // ------------------------------------------------------------ колоди (клешня)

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
        boolean alongX = orient == 4 ? true : (orient == 8 ? false : boomAlongX());
        int ddx = alongX ? 1 : 0;
        int ddz = alongX ? 0 : 1;

        int availPos = 0, availNeg = 0;
        int maxSide = MAX_LOG_LINE - 1;
        while (availPos < maxSide && logCellOk(player, base, species, cx + ddx * (availPos + 1), cy, cz + ddz * (availPos + 1))) availPos++;
        while (availNeg < maxSide && logCellOk(player, base, species, cx - ddx * (availNeg + 1), cy, cz - ddz * (availNeg + 1))) availNeg++;

        // до 9 блоків: спершу симетрично (по 4), решту добираємо з довшого боку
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

    // ------------------------------------------------------------ вагони й допоміжне

    /** Що кладеться у вагон: увесь кластер ковша або колоди, інакше один блок. */
    private List<ItemStack> cargoLoadAll(Block single) {
        List<ItemStack> load = new ArrayList<ItemStack>();
        if (!bucketBlocks.isEmpty()) {
            for (TileEntityPortCrane.ClusterEntry e : bucketBlocks) {
                Block cb = e.getBlock();
                if (cb == null) continue;
                Item item = Item.getItemFromBlock(cb);
                if (item != null) load.add(new ItemStack(item, 1, cb.damageDropped(e.meta)));
            }
            return load;
        }
        if (!carryDrops.isEmpty()) {
            for (ItemStack st : carryDrops) load.add(st.copy());
        } else if (carryTag == null) {
            Item item = Item.getItemFromBlock(single);
            if (item != null) load.add(new ItemStack(item, 1, single.damageDropped(carryMeta)));
        }
        return load; // порожній: блок має дані, а упакувальника для нього немає
    }

    private void clearLoad() {
        carrying = false;
        carryName = "";
        carryMeta = 0;
        carryTag = null;
        carryDrops.clear();
        bucketBlocks.clear();
        grabbedEntityId = -1;
        grabbedPlayerName = "";
    }

    private AxisAlignedBB cargoZone(double tip) {
        double bottom = tip - 1.0D;
        double wx = hookWorldX(phi, trol);
        double wz = hookWorldZ(phi, trol);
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
            if (e.isDead || e instanceof EntityTowerCraneSeat || e instanceof EntityPlayer) continue;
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
            if (e instanceof EntityMinecart && !CargoRegistry.canHandle(e)) return true;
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

    /** Призрак місця, куди ляже вантаж (лише клієнт). Для ковша й колод кожен блок рахує CranePlacementGhost. */
    private void updateGhost() {
        if (!carrying || cargoOver || !grabbedPlayerName.isEmpty() || getCarriedBlock() == null) {
            ghostValid = false;
            return;
        }
        if ((worldObj.getTotalWorldTime() & 1L) != 0L) return;
        double tip = yCoord + hookTipLocal(rope);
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

    // ------------------------------------------------------------ коли блок ламають

    /** Викидає вантаж предметами, щоб він не зник разом із краном. */
    public void dropCarried() {
        if (worldObj == null || worldObj.isRemote || !carrying) return;
        if (!bucketBlocks.isEmpty()) {
            for (TileEntityPortCrane.ClusterEntry e : bucketBlocks) {
                Block cb = e.getBlock();
                if (cb == null) continue;
                Item item = Item.getItemFromBlock(cb);
                if (item == null) continue;
                worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 1.0D, zCoord + 0.5D,
                    new ItemStack(item, 1, cb.damageDropped(e.meta))));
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

    public void dropAttachment() {
        if (worldObj == null || worldObj.isRemote || attItem == null) return;
        worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 1.0D, zCoord + 0.5D, attItem));
        attItem = null;
        attachment = ATT_WINCH;
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (worldObj != null && !worldObj.isRemote) {
            EntityTowerCraneSeat s = currentSeat();
            if (s != null) s.release();
        }
    }

    private static void msg(EntityPlayer p, EnumChatFormatting color, String text) {
        if (p != null) p.addChatMessage(new ChatComponentText(color + text));
    }

    private static final int[] DYE_COLORS = {
        0x2B2B2B, 0xB3312C, 0x3B7A1A, 0x6B4226, 0x2C3FB5, 0x7B2FBE, 0x2E8FA8, 0xABABAB,
        0x5A5A5A, 0xD88198, 0x41CD34, 0xFAC814, 0x6689D3, 0xC354CD, 0xEB8844, 0xF0F0F0 };

    /** Фарбування фарбником (індекс = пошкодження предмета Items.dye). */
    public void paint(int dyeDamage) {
        color = DYE_COLORS[dyeDamage & 15];
        sync();
    }

    // ------------------------------------------------------------ синхронізація

    private void sync() {
        markDirty();
        if (worldObj != null) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setDouble("phi", phi);
        tag.setDouble("trol", trol);
        tag.setDouble("rope", rope);
        tag.setInteger("vSlew", vSlew);
        tag.setInteger("vTrol", vTrol);
        tag.setInteger("vRope", vRope);
        tag.setInteger("color", color);
        tag.setInteger("attachment", attachment);
        if (attItem != null) {
            NBTTagCompound a = new NBTTagCompound();
            attItem.writeToNBT(a);
            tag.setTag("attSlot", a);
        }
        tag.setBoolean("carrying", carrying);
        tag.setBoolean("cargoOver", cargoOver);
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
        phi = tag.getDouble("phi");
        trol = tag.hasKey("trol") ? clamp(tag.getDouble("trol"), TowerCraneGeo.TROL_MIN, TowerCraneGeo.TROL_MAX) : 14.0D;
        rope = tag.hasKey("rope") ? clamp(tag.getDouble("rope"), TowerCraneGeo.ROPE_MIN, TowerCraneGeo.ROPE_MAX) : 8.0D;
        vSlew = (int) clamp(tag.getInteger("vSlew"), -1, 1);
        vTrol = (int) clamp(tag.getInteger("vTrol"), -1, 1);
        vRope = (int) clamp(tag.getInteger("vRope"), -1, 1);
        color = tag.hasKey("color") ? tag.getInteger("color") : DEFAULT_COLOR;
        attachment = tag.hasKey("attachment") ? (tag.getInteger("attachment") % 3) : ATT_WINCH;
        if (worldObj == null || !worldObj.isRemote) {
            attItem = tag.hasKey("attSlot") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("attSlot")) : null;
            if (attItem != null && attItem.getItem() instanceof ItemCraneAttachment) {
                attachment = ((ItemCraneAttachment) attItem.getItem()).attachmentType;
            }
        }
        carrying = tag.getBoolean("carrying");
        cargoOver = tag.getBoolean("cargoOver");
        carryName = tag.getString("carryName");
        carryMeta = tag.getInteger("carryMeta");
        grabbedPlayerName = tag.getString("grabbedPlayer");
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
        prevPhi = phi;
        prevTrol = trol;
        prevRope = rope;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        tag.removeTag("carryDrops");
        tag.removeTag("carryTag"); // клієнту вміст вантажу не потрібен, а він може бути великим
        tag.removeTag("attSlot");
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readFromNBT(pkt.func_148857_g());
    }

    // ------------------------------------------------------------ рендер

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        double r = TowerCraneGeo.JIB_LEN + 3.0D;
        return AxisAlignedBB.getBoundingBox(
            xCoord + 0.5D - r, yCoord - TowerCraneGeo.ROPE_MAX - 6.0D, zCoord + 0.5D - r,
            xCoord + 0.5D + r, yCoord + TowerCraneGeo.APEX_Y + 4.0D, zCoord + 0.5D + r);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 65536.0D;
    }
}
