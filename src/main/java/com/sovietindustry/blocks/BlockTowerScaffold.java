package com.sovietindustry.blocks;

import java.util.ArrayList;
import java.util.List;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.crane.TowerBaseGeo;
import com.sovietindustry.crane.TowerCraneGeo;
import com.sovietindustry.tileentities.TileEntityTowerScaffold;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Mast section of the tower crane. */
public class BlockTowerScaffold extends Block {
    protected static boolean clearing = false;

    public BlockTowerScaffold() {
        super(Material.iron);
        setBlockName("sovietTowerScaffold");
        setBlockTextureName(SovietIndustryMod.MODID + ":tower_crane_top");
        setHardness(4.0F);
        setResistance(30.0F);
        setStepSound(soundTypeMetal);
        setLightOpacity(0);
        setCreativeTab(SovietIndustryMod.tabSoviet);
    }

    protected int radius() { return TowerBaseGeo.SCAF_RADIUS; }
    protected int height() { return TowerCraneGeo.SCAF_BLOCKS; }
    protected double[][] boxes(int facing) { return TowerBaseGeo.scaffoldBoxes(facing); }
    protected TileEntityTowerScaffold newTile() { return new TileEntityTowerScaffold(); }
    protected boolean inPlacementArea(int dx, int dy, int dz) { return true; }
    protected boolean ladderAt(TileEntityTowerScaffold te) { return true; }

    @Override
    public boolean hasTileEntity(int metadata) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return newTile();
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        if (y + height() > 255) return false;
        int r = radius();
        for (int dy = 0; dy < height(); dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    if (!inPlacementArea(dx, dy, dz)) continue;
                    if (!replaceable(world, x + dx, y + dy, z + dz)) return false;
                }
            }
        }
        return true;
    }

    private static boolean replaceable(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        return b.isAir(w, x, y, z) || b.getMaterial().isReplaceable();
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        if (world.isRemote) return;
        int look = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        int face = (look + 2) & 3;
        TileEntity below = world.getTileEntity(x, y - 1, z);
        if (below instanceof TileEntityTowerScaffold && world.getBlock(x, y - 1, z) instanceof BlockTowerScaffold) {
            face = ((TileEntityTowerScaffold) below).facing;
        }
        double[][] boxes = boxes(face);
        int r = radius();
        for (int dy = 0; dy < height(); dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    boolean master = dx == 0 && dy == 0 && dz == 0;
                    if (!master) {
                        if (!TowerBaseGeo.needsCell(boxes, dx, dy, dz)) continue;
                        world.setBlock(x + dx, y + dy, z + dz, this, 1, 2);
                    }
                    TileEntity te = world.getTileEntity(x + dx, y + dy, z + dz);
                    if (te instanceof TileEntityTowerScaffold) {
                        ((TileEntityTowerScaffold) te).setCell(dx, dy, dz, face);
                    }
                }
            }
        }
        world.markBlockForUpdate(x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity self = world.getTileEntity(x, y, z);
        if (!clearing && self instanceof TileEntityTowerScaffold) {
            clearing = true;
            try {
                TileEntityTowerScaffold s = (TileEntityTowerScaffold) self;
                int mx = x - s.dx, my = y - s.dy, mz = z - s.dz;
                int r = radius();
                for (int dy = 0; dy < height(); dy++) {
                    for (int dx = -r; dx <= r; dx++) {
                        for (int dz = -r; dz <= r; dz++) {
                            int px = mx + dx, py = my + dy, pz = mz + dz;
                            if (px == x && py == y && pz == z) continue;
                            if (world.getBlock(px, py, pz) != this) continue;
                            TileEntity te = world.getTileEntity(px, py, pz);
                            if (te instanceof TileEntityTowerScaffold) {
                                TileEntityTowerScaffold t = (TileEntityTowerScaffold) te;
                                if (t.dx == dx && t.dy == dy && t.dz == dz) world.setBlockToAir(px, py, pz);
                            }
                        }
                    }
                }
            } finally {
                clearing = false;
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int metadata, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<ItemStack>();
        drops.add(new ItemStack(this, 1, 0));
        return drops;
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hx, float hy, float hz) {
        ItemStack held = player.getHeldItem();
        if (held == null || held.getItem() != Items.dye) return false;
        if (world.isRemote) return true;
        TileEntity self = world.getTileEntity(x, y, z);
        if (!(self instanceof TileEntityTowerScaffold)) return true;
        TileEntityTowerScaffold s = (TileEntityTowerScaffold) self;
        TileEntity master = world.getTileEntity(x - s.dx, y - s.dy, z - s.dz);
        if (master instanceof TileEntityTowerScaffold) {
            ((TileEntityTowerScaffold) master).paint(held.getItemDamage());
            if (!player.capabilities.isCreativeMode) {
                player.inventory.decrStackSize(player.inventory.currentItem, 1);
            }
        }
        return true;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB mask, List list, Entity entity) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityTowerScaffold)) return;
        TileEntityTowerScaffold s = (TileEntityTowerScaffold) te;
        double cx = x - s.dx + 0.5D, cy = y - s.dy, cz = z - s.dz + 0.5D;
        for (double[] b : boxes(s.facing)) {
            double x0 = Math.max(cx + b[0], x), x1 = Math.min(cx + b[3], x + 1.0D);
            double y0 = Math.max(cy + b[1], y), y1 = cy + b[4];
            double z0 = Math.max(cz + b[2], z), z1 = Math.min(cz + b[5], z + 1.0D);
            if (x1 - x0 < 1.0E-6D || y1 - y0 < 1.0E-6D || z1 - z0 < 1.0E-6D) continue;
            AxisAlignedBB bb = AxisAlignedBB.getBoundingBox(x0, y0, z0, x1, y1, z1);
            if (mask.intersectsWith(bb)) list.add(bb);
        }
    }

    @Override
    public boolean isLadder(IBlockAccess world, int x, int y, int z, EntityLivingBase entity) {
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof TileEntityTowerScaffold && ladderAt((TileEntityTowerScaffold) te);
    }

    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return -1; }
}
