package com.sovietindustry.blocks;

import java.util.ArrayList;
import java.util.List;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.crane.TowerBaseGeo;
import com.sovietindustry.crane.TowerCraneGeo;
import com.sovietindustry.tileentities.TileEntityTowerBase;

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

/**
 * Нижня частина баштового крана (опорна стійка): мультиблок 5x5 у плані, 3 блоки завтовшки по шахті.
 * Ставиться по центру: блок, який ви ставите, стає центром платформи. Вхід дивиться на гравця.
 *
 * Кожна клітинка має TileEntityTowerBase зі зсувом від центру й напрямком входу; колізія береться з
 * TowerBaseGeo (настил, три стінки шахти, стопки балластних плит) і обрізається за клітинкою.
 * Драбина є лише в центральній колонці (шахта). Скафолд ставиться зверху центральної колонки.
 */
public class BlockTowerBase extends Block {

    private static boolean clearing = false;

    public BlockTowerBase() {
        super(Material.iron);
        setBlockName("sovietTowerBase");
        setBlockTextureName(SovietIndustryMod.MODID + ":tower_crane_top");
        setHardness(5.0F);
        setResistance(40.0F);
        setStepSound(soundTypeMetal);
        setLightOpacity(0);
        setCreativeTab(SovietIndustryMod.tabSoviet);
    }

    @Override
    public boolean hasTileEntity(int metadata) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return new TileEntityTowerBase();
    }

    // ------------------------------------------------------------ розміщення й видалення

    /** Напрямок входу ще невідомий, тому перевіряємо найбільшу область: 5x5 на двох нижніх рівнях і шахту. */
    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        if (y + TowerCraneGeo.BASE_BLOCKS > 255) return false;
        int r = TowerBaseGeo.RADIUS;
        for (int dy = 0; dy < TowerCraneGeo.BASE_BLOCKS; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    boolean column = dx == 0 && dz == 0;
                    if (dy >= 2 && !column) continue;
                    if (dx == 0 && dy == 0 && dz == 0) continue; // сюди ставиться сам блок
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
        int look = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3; // 0 S, 1 W, 2 N, 3 E
        int face = (look + 2) & 3; // вхід дивиться на гравця
        int r = TowerBaseGeo.RADIUS;
        for (int dy = 0; dy < TowerCraneGeo.BASE_BLOCKS; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    boolean master = dx == 0 && dy == 0 && dz == 0;
                    if (!master) {
                        if (!TowerBaseGeo.needsCell(face, dx, dy, dz)) continue;
                        world.setBlock(x + dx, y + dy, z + dz, this, 1, 2);
                    }
                    TileEntity te = world.getTileEntity(x + dx, y + dy, z + dz);
                    if (te instanceof TileEntityTowerBase) {
                        ((TileEntityTowerBase) te).setCell(dx, dy, dz, face);
                    }
                }
            }
        }
        world.markBlockForUpdate(x, y, z);
    }

    /** Знесення будь-якої клітинки прибирає всю конструкцію. */
    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity self = world.getTileEntity(x, y, z);
        if (!clearing && self instanceof TileEntityTowerBase) {
            clearing = true;
            try {
                TileEntityTowerBase s = (TileEntityTowerBase) self;
                int mx = x - s.dx, my = y - s.dy, mz = z - s.dz;
                int r = TowerBaseGeo.RADIUS;
                for (int dy = 0; dy < TowerCraneGeo.BASE_BLOCKS; dy++) {
                    for (int dx = -r; dx <= r; dx++) {
                        for (int dz = -r; dz <= r; dz++) {
                            int px = mx + dx, py = my + dy, pz = mz + dz;
                            if (px == x && py == y && pz == z) continue;
                            if (world.getBlock(px, py, pz) != this) continue;
                            TileEntity te = world.getTileEntity(px, py, pz);
                            if (te instanceof TileEntityTowerBase) {
                                TileEntityTowerBase t = (TileEntityTowerBase) te;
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

    /** Один предмет з тієї клітинки, яку зламав гравець (решта прибирається без дропу). */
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

    // ------------------------------------------------------------ фарбування

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hx, float hy, float hz) {
        ItemStack held = player.getHeldItem();
        if (held == null || held.getItem() != Items.dye) return false;
        if (world.isRemote) return true;
        TileEntity self = world.getTileEntity(x, y, z);
        if (!(self instanceof TileEntityTowerBase)) return true;
        TileEntityTowerBase s = (TileEntityTowerBase) self;
        TileEntity master = world.getTileEntity(x - s.dx, y - s.dy, z - s.dz);
        if (master instanceof TileEntityTowerBase) {
            ((TileEntityTowerBase) master).paint(held.getItemDamage());
            if (!player.capabilities.isCreativeMode) {
                player.inventory.decrStackSize(player.inventory.currentItem, 1);
            }
        }
        return true;
    }

    // ------------------------------------------------------------ колізія й драбина

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null; // колізія складається з тіл TowerBaseGeo, обрізаних за клітинкою
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB mask, List list, Entity entity) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityTowerBase)) return;
        TileEntityTowerBase s = (TileEntityTowerBase) te;
        double cx = x - s.dx + 0.5D, cy = y - s.dy, cz = z - s.dz + 0.5D; // центр основи
        for (double[] b : TowerBaseGeo.boxes(s.facing)) {
            double x0 = Math.max(cx + b[0], x), x1 = Math.min(cx + b[3], x + 1.0D);
            double y0 = Math.max(cy + b[1], y), y1 = Math.min(cy + b[4], y + 1.0D);
            double z0 = Math.max(cz + b[2], z), z1 = Math.min(cz + b[5], z + 1.0D);
            if (x1 - x0 < 1.0E-6D || y1 - y0 < 1.0E-6D || z1 - z0 < 1.0E-6D) continue;
            AxisAlignedBB bb = AxisAlignedBB.getBoundingBox(x0, y0, z0, x1, y1, z1);
            if (mask.intersectsWith(bb)) list.add(bb);
        }
    }

    /** Драбина лише в центральній колонці (шахта), а не на всій платформі. */
    @Override
    public boolean isLadder(IBlockAccess world, int x, int y, int z, EntityLivingBase entity) {
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof TileEntityTowerBase
            && ((TileEntityTowerBase) te).dx == 0 && ((TileEntityTowerBase) te).dz == 0;
    }

    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return -1; }
}
