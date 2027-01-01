package com.sovietindustry.tileentities;

import com.hbm.tileentity.network.TileEntityPylonBase;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * Large click zones for the wire coil around the crossarms of the contact network, usable from afar.
 * A box is {minX, minY, minZ, maxX, maxY, maxZ} in the local coordinates of the support,
 * from its block centre and base, so it follows the height and length of that support's arm.
 */
public final class CatenaryAim {
    private CatenaryAim() {
    }

    /** The registration arm of a contact mast or transition pole. */
    public static double[] armBox(double wireHeight, double wireOffset) {
        return new double[] { -(wireOffset + 1.4D), wireHeight - 0.15D, -0.3D, -0.3D, wireHeight + 0.55D, 0.3D };
    }

    /** The feeder crossarm block on top of a transition pole. */
    public static double[] topBox() {
        return new double[] { -0.35D, 0.2D, -0.9D, 0.35D, 0.75D, 0.9D };
    }

    /** A crossbeam insulator with its contact wire one block below. */
    private static double[] insulatorBox() {
        return new double[] { -0.35D, TileEntityCatenaryInsulator.CONTACT_Y - 0.2D, -0.35D, 0.35D, 1.0D, 0.35D };
    }

    /** The first support or headspan hanger on the line of sight, or null. */
    public static TileEntityPylonBase find(World world, EntityPlayer player) {
        for (Vec3 p : TileEntityFlexMast.sight(world, player)) {
            for (Object o : world.loadedTileEntityList) {
                if (o instanceof TileEntityContactMast) {
                    TileEntityContactMast m = (TileEntityContactMast) o;
                    if (inside(m, armBox(m.wireHeight, m.wireOffset), p)) return m;
                } else if (o instanceof TileEntityTransitionTop) {
                    TileEntityTransitionTop top = (TileEntityTransitionTop) o;
                    if (inside(top, topBox(), p)) return top;
                } else if (o instanceof TileEntityCatenaryInsulator) {
                    TileEntityCatenaryInsulator ins = (TileEntityCatenaryInsulator) o;
                    if (inside(ins, insulatorBox(), p)) return ins;
                } else if (o instanceof TileEntityHeadspanHanger) {
                    TileEntityHeadspanHanger h = (TileEntityHeadspanHanger) o;
                    if (h.isHit(p)) return h;
                }
            }
        }
        return null;
    }

    private static boolean inside(TileEntityLepPylon te, double[] box, Vec3 p) {
        double dx = p.xCoord - (te.xCoord + 0.5D), dy = p.yCoord - te.yCoord, dz = p.zCoord - (te.zCoord + 0.5D);
        // undo the rotation of the support
        double th = Math.toRadians(-te.angle);
        double c = Math.cos(th), s = Math.sin(th);
        double lx = dx * c - dz * s, lz = dx * s + dz * c;
        return lx >= box[0] && lx <= box[3] && dy >= box[1] && dy <= box[4] && lz >= box[2] && lz <= box[5];
    }
}
