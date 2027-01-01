package com.sovietindustry.tileentities;

import java.util.ArrayList;
import java.util.List;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.api.ICatenary;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * Tower of a flexible crossbeam. The player hangs the feeder insulator on it.
 * Faces are local: 0 = +X, 1 = +Z, 2 = -X (tracks), 3 = -Z.
 */
public class TileEntityFlexMast extends TileEntityLepPylon implements ICatenary {
    public static final double FEEDER_REACH = 1.35D;

    /** Fixed when the tower is placed, so a config change never breaks old towers. */
    public int mastHeight = CatenaryConfig.flexMastHeight;
    /** Height of the feeder wire above the base; negative if there is no insulator. */
    public double feederY = -1.0D;
    public int feederFace = 0;

    /** Headspan cables to the opposite tower; both towers keep the other one's position and height. */
    public boolean hasSpan = false;
    public int spanX, spanY, spanZ, spanMastHeight;
    /** World heights of the lower and upper fixing cables; they follow the config. */
    public double spanHeight, spanUpper;

    public void setSpan(TileEntityFlexMast other) {
        hasSpan = true;
        noAuto = false;
        spanX = other.xCoord;
        spanY = other.yCoord;
        spanZ = other.zCoord;
        spanMastHeight = other.mastHeight;
        applyConfigHeights();
        sync();
    }

    /** The contact wire hangs this far under the lower cable. */
    public static final double FIXATOR_DROP = 0.4D;
    private static final double AIM_REACH = 24.0D;
    private static final double AIM_RADIUS = 0.35D;

    /** {lower, upper} world heights for towers with these bases; low towers pull the cables down. */
    public static double[] cableHeights(int yA, int heightA, int yB, int heightB) {
        int ground = Math.max(yA, yB);
        double top = Math.min(yA + heightA, yB + heightB);
        double upper = Math.min(ground + CatenaryConfig.headspanUpperHeight, top - 1.0D);
        double lower = Math.min(ground + CatenaryConfig.headspanWireHeight + FIXATOR_DROP, upper - 1.0D);
        return new double[] { lower, upper };
    }

    /** World height of the sagging carrying cable; f runs from this tower (0) to the other one (1). */
    public double carryingY(double f) {
        double topA = yCoord + mastHeight - 0.15D;
        double topB = spanY + spanMastHeight - 0.15D;
        double sag = Math.max(0.0D, (topA + topB) / 2.0D - (spanUpper + 0.4D));
        return topA + (topB - topA) * f - sag * 4.0D * f * (1.0D - f);
    }

    /** Point where the player looks at one of the headspan cables. */
    public static final class Aim {
        public final TileEntityFlexMast mast;
        public final double x, z;

        public Aim(TileEntityFlexMast mast, double x, double z) {
            this.mast = mast;
            this.x = x;
            this.z = z;
        }
    }

    /** Points along the line of sight, nearest first, up to the first opaque block. */
    public static List<Vec3> sight(World world, EntityPlayer player) {
        // the client's posY is already at eye level, the server's is at the feet
        double eye = player.posY + (world.isRemote
            ? player.getEyeHeight() - player.getDefaultEyeHeight() : player.getEyeHeight());
        Vec3 look = player.getLookVec();
        List<Vec3> out = new ArrayList<Vec3>();
        for (double d = 0.5D; d <= AIM_REACH; d += 0.1D) {
            double px = player.posX + look.xCoord * d;
            double py = eye + look.yCoord * d;
            double pz = player.posZ + look.zCoord * d;
            if (world.getBlock(MathHelper.floor_double(px), MathHelper.floor_double(py),
                MathHelper.floor_double(pz)).isOpaqueCube()) break;
            out.add(Vec3.createVectorHelper(px, py, pz));
        }
        return out;
    }

    public static Aim aimCable(World world, EntityPlayer player) {
        for (Vec3 p : sight(world, player)) {
            for (Object o : world.loadedTileEntityList) {
                if (!(o instanceof TileEntityFlexMast) || !((TileEntityFlexMast) o).hasSpan) continue;
                TileEntityFlexMast m = (TileEntityFlexMast) o;
                double dx = m.spanX - m.xCoord, dz = m.spanZ - m.zCoord;
                double len = Math.sqrt(dx * dx + dz * dz);
                if (len < 3.0D) continue;
                double rx = p.xCoord - m.xCoord - 0.5D, rz = p.zCoord - m.zCoord - 0.5D;
                double along = (rx * dx + rz * dz) / len;
                // the ends are taken by the insulator strings
                if (along < 1.2D || along > len - 1.2D) continue;
                double off = Math.abs(rx * dz - rz * dx) / len;
                if (off > AIM_RADIUS) continue;
                double[] heights = { m.spanHeight, m.spanUpper, m.carryingY((along - 0.2D) / (len - 0.4D)) };
                for (double h : heights) {
                    double dy = p.yCoord - h;
                    if (off * off + dy * dy <= AIM_RADIUS * AIM_RADIUS) {
                        return new Aim(m, m.xCoord + 0.5D + dx * along / len, m.zCoord + 0.5D + dz * along / len);
                    }
                }
            }
        }
        return null;
    }

    private boolean applyConfigHeights() {
        double[] h = cableHeights(yCoord, mastHeight, spanY, spanMastHeight);
        if (h[0] == spanHeight && h[1] == spanUpper) return false;
        spanHeight = h[0];
        spanUpper = h[1];
        return true;
    }

    private int spanTimer = 0;
    /** Set when the cables were taken down by hand. */
    private boolean noAuto = false;

    /** Strings the cables to a facing tower; strung ones follow the configured heights. */
    @Override
    public void updateEntity() {
        super.updateEntity();
        if (worldObj == null || worldObj.isRemote) return;
        if (hasSpan && applyConfigHeights()) sync();
        if (++spanTimer < 20) return;
        spanTimer = 0;
        if (!hasSpan) {
            if (!noAuto) stringToFacing();
        } else if (worldObj.blockExists(spanX, spanY, spanZ)) {
            // the other tower is gone or belongs to another pair
            TileEntity other = worldObj.getTileEntity(spanX, spanY, spanZ);
            if (!(other instanceof TileEntityFlexMast) || !((TileEntityFlexMast) other).isSpannedTo(this)) {
                hasSpan = false;
                sync();
            }
        }
    }

    /** Takes the cables down and keeps both towers from stringing them again by themselves. */
    public void unstring() {
        noAuto = true;
        if (hasSpan) {
            TileEntity other = worldObj.getTileEntity(spanX, spanY, spanZ);
            if (other instanceof TileEntityFlexMast) {
                ((TileEntityFlexMast) other).noAuto = true;
                other.markDirty();
            }
        }
        removeSpan();
        markDirty();
    }

    private boolean isSpannedTo(TileEntityFlexMast other) {
        return hasSpan && spanX == other.xCoord && spanY == other.yCoord && spanZ == other.zCoord;
    }

    /** True if the other tower stands straight across the tracks side of this one. */
    private boolean looksAt(TileEntityFlexMast other) {
        double[] dir = toWorldOffset(-1.0D, 0.0D, 0.0D);
        double dx = other.xCoord - xCoord, dz = other.zCoord - zCoord;
        return dx * dir[0] + dz * dir[2] > 0.0D && Math.abs(dx * dir[2] - dz * dir[0]) <= 1.0D;
    }

    private void stringToFacing() {
        TileEntityFlexMast best = null;
        double bestDist = CatenaryConfig.maxSpan;
        for (Object o : worldObj.loadedTileEntityList) {
            if (o == this || !(o instanceof TileEntityFlexMast)) continue;
            TileEntityFlexMast m = (TileEntityFlexMast) o;
            if (m.hasSpan || m.noAuto || m.isInvalid() || !looksAt(m) || !m.looksAt(this)) continue;
            double dx = m.xCoord - xCoord, dz = m.zCoord - zCoord;
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist < 3.0D || dist > bestDist) continue;
            // towers that differ too much in height cannot carry the cables
            double low = cableHeights(yCoord, mastHeight, m.yCoord, m.mastHeight)[0];
            if (low < Math.max(yCoord, m.yCoord) + 2.0D) continue;
            best = m;
            bestDist = dist;
        }
        if (best == null) return;
        setSpan(best);
        best.setSpan(this);
    }

    /** Takes the cables down from both towers. */
    public void removeSpan() {
        if (!hasSpan) return;
        hasSpan = false;
        sync();
        TileEntity other = worldObj.getTileEntity(spanX, spanY, spanZ);
        if (other instanceof TileEntityFlexMast) {
            TileEntityFlexMast o = (TileEntityFlexMast) other;
            if (o.hasSpan && o.spanX == xCoord && o.spanY == yCoord && o.spanZ == zCoord) {
                o.hasSpan = false;
                o.sync();
            }
        }
    }

    public boolean hasFeeder() {
        return feederY >= 0.0D;
    }

    /** Point in local coordinates: r goes out of the face, s sideways. */
    public static double[] onFace(int face, double r, double s) {
        switch (face) {
            case 1: return new double[] { -s, r };
            case 2: return new double[] { -r, -s };
            case 3: return new double[] { s, -r };
            default: return new double[] { r, s };
        }
    }

    public boolean addFeeder(double y, int face) {
        if (hasFeeder()) return false;
        feederY = Math.max(1.0D, Math.min(mastHeight - 0.75D, y));
        feederFace = face;
        sync();
        return true;
    }

    /** Takes down the insulator if the height is within a block of its string. */
    public boolean removeFeeder(double y) {
        if (!hasFeeder() || y < feederY - 1.0D || y > feederY + 1.75D) return false;
        disconnectAndSync();
        feederY = -1.0D;
        sync();
        return true;
    }

    private void sync() {
        markDirty();
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    /** One mount always exists for the base class; without an insulator nothing can be connected to it. */
    @Override
    protected double[][] getLocalMounts() {
        if (!hasFeeder()) return new double[][] { { 0.0D, mastHeight, 0.0D } };
        double[] p = onFace(feederFace, FEEDER_REACH, 0.0D);
        return new double[][] { { p[0], feederY, p[1] } };
    }

    @Override
    public Vec3 getMessengerPos() {
        return null;
    }

    @Override
    public Vec3 getFeederPos() {
        return hasFeeder() ? getMountPos()[0] : null;
    }

    @Override
    public ConnectionType getConnectionType() {
        return ConnectionType.SINGLE;
    }

    @Override
    public double getMaxWireLength() {
        return CatenaryConfig.maxSpan;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setInteger("flexH", mastHeight);
        nbt.setBoolean("noAuto", noAuto);
        nbt.setDouble("feedY", feederY);
        nbt.setInteger("feedFace", feederFace);
        if (hasSpan) {
            nbt.setIntArray("span", new int[] { spanX, spanY, spanZ, spanMastHeight });
            nbt.setDouble("spanH", spanHeight);
            nbt.setDouble("spanU", spanUpper);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        noAuto = nbt.getBoolean("noAuto");
        int[] span = nbt.getIntArray("span");
        hasSpan = span.length == 4;
        if (hasSpan) {
            spanX = span[0];
            spanY = span[1];
            spanZ = span[2];
            spanMastHeight = span[3];
            spanHeight = nbt.getDouble("spanH");
            spanUpper = nbt.hasKey("spanU") ? nbt.getDouble("spanU") : spanHeight + 1.2D;
        }
        if (nbt.hasKey("flexH")) {
            mastHeight = nbt.getInteger("flexH");
            feederY = nbt.getDouble("feedY");
            feederFace = nbt.getInteger("feedFace");
        } else {
            // towers placed before: 10 blocks with everything built in
            mastHeight = 10;
            feederY = 9.05D;
            feederFace = 0;
        }
    }
}
