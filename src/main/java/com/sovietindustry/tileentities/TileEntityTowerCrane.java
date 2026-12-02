package com.sovietindustry.tileentities;

import com.sovietindustry.crane.TowerCraneGeo;
import com.sovietindustry.entity.EntityTowerCraneSeat;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;

/**
 * Верхня частина баштового крана КБ-67x: люк знизу, кабіна, поворот стріли, візок, гак.
 * Рух крокується однаково на клієнті й сервері; сервер періодично виправляє значення.
 */
public class TileEntityTowerCrane extends TileEntity {

    public static final double SPEED_PHI  = 0.45D;   // градусів/тік
    public static final double SPEED_TROL = 0.10D;   // блоків/тік
    public static final double SPEED_ROPE = 0.15D;   // блоків/тік
    private static final int CMD_TIMEOUT = 12;
    public static final int DEFAULT_COLOR = 0xC8341E;

    /** Кут стріли: напрям u у світі = (cos phi, sin phi) по (x, z). */
    public double phi = 0.0D, prevPhi = 0.0D;
    public double trol = 14.0D, prevTrol = 14.0D;
    public double rope = 8.0D, prevRope = 8.0D;
    public int vSlew, vTrol, vRope;
    public int color = DEFAULT_COLOR;

    // команди приходять з мережевого потоку — лише записуємо, застосовує updateEntity
    private volatile int cmdSlew, cmdTrol, cmdRope;
    private volatile long cmdTick = -1000L;

    private int seatEntityId = -1;
    private int syncTimer = 0;

    // ------------------------------------------------------------ геометрія сидіння

    public double[] seatPos(double ph) {
        double a = Math.toRadians(ph);
        double mx = TowerCraneGeo.SEAT_U * Math.cos(a) - TowerCraneGeo.SEAT_W * Math.sin(a);
        double mz = TowerCraneGeo.SEAT_U * Math.sin(a) + TowerCraneGeo.SEAT_W * Math.cos(a);
        return new double[] { xCoord + 0.5D + mx, yCoord + TowerCraneGeo.DECK_TOP, zCoord + 0.5D + mz };
    }

    /** Yaw гравця, який дивиться вздовж стріли. */
    public float seatYaw() {
        return (float) (phi - 90.0D);
    }

    public void setPhiInstant(double p) {
        phi = prevPhi = ((p % 360.0D) + 360.0D) % 360.0D;
        sync();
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
    }

    private void step() {
        phi += vSlew * SPEED_PHI;
        if (phi >= 360.0D) { phi -= 360.0D; prevPhi -= 360.0D; }
        else if (phi < 0.0D) { phi += 360.0D; prevPhi += 360.0D; }
        trol = clamp(trol + vTrol * SPEED_TROL, TowerCraneGeo.TROL_MIN, TowerCraneGeo.TROL_MAX);
        rope = clamp(rope - vRope * SPEED_ROPE, TowerCraneGeo.ROPE_MIN, TowerCraneGeo.ROPE_MAX);
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /** slew: +1 = за годинниковою (D), trol: +1 = виліт (W), rope: +1 = гак угору (Space). */
    public void cabCommand(EntityPlayer player, int slew, int trolDir, int ropeDir) {
        if (worldObj == null) return;
        cmdSlew = (int) clamp(slew, -1, 1);
        cmdTrol = (int) clamp(trolDir, -1, 1);
        cmdRope = (int) clamp(ropeDir, -1, 1);
        cmdTick = worldObj.getTotalWorldTime();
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
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (worldObj != null && !worldObj.isRemote) {
            EntityTowerCraneSeat s = currentSeat();
            if (s != null) s.release();
        }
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
        prevPhi = phi;
        prevTrol = trol;
        prevRope = rope;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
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
