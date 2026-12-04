package com.sovietindustry.blocks;

import java.util.ArrayList;
import java.util.List;

import com.sovietindustry.SovietIndustryMod;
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
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Скафолд (шахта) під баштовим краном: мультиблок 1x1 у плані і 3 блоки заввишки.
 * meta = рівень (0 нижній, 1 середній, 2 верхній). Лише нижній блок має TileEntity і малює всю конструкцію.
 *
 * Усередині є драбина: будь-яка клітинка скафолда є драбиною, гравець лізе вгору, упираючись у стінку.
 * Стінки мають колізію по периметру блока (в межах клітинок, як у будь-якого блока), тож випасти з боку
 * неможливо, а ззовні в скафолд не зайти.
 * Верхній рівень має борт заввишки 1,5 блока, щоб не вилізти через верх.
 * Вхід у скафолд поки не реалізований.
 */
public class BlockTowerScaffold extends Block {

    /** Захист від рекурсії, коли один блок прибирає решту конструкції. */
    private static boolean clearing = false;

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

    // ------------------------------------------------------------ tile entity лише в нижньому блоці

    @Override
    public boolean hasTileEntity(int metadata) {
        return metadata == 0;
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return metadata == 0 ? new TileEntityTowerScaffold() : null;
    }

    // ------------------------------------------------------------ розміщення й видалення

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        if (y + TowerCraneGeo.SCAF_BLOCKS > 255) return false;
        for (int i = 0; i < TowerCraneGeo.SCAF_BLOCKS; i++) {
            if (!replaceable(world, x, y + i, z)) return false;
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
        for (int i = 1; i < TowerCraneGeo.SCAF_BLOCKS; i++) {
            world.setBlock(x, y + i, z, this, i, 2);
        }
        world.setBlockMetadataWithNotify(x, y, z, 0, 2);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        if (!clearing) {
            clearing = true;
            try {
                int base = y - meta;
                for (int i = 0; i < TowerCraneGeo.SCAF_BLOCKS; i++) {
                    if (i == meta) continue;
                    int by = base + i;
                    if (world.getBlock(x, by, z) == this && world.getBlockMetadata(x, by, z) == i) {
                        world.setBlockToAir(x, by, z);
                    }
                }
            } finally {
                clearing = false;
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    /** Предмет випадає один раз: лише з нижнього блока. */
    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int metadata, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<ItemStack>();
        if (metadata == 0) drops.add(new ItemStack(this, 1, 0));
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
        TileEntity te = world.getTileEntity(x, y - world.getBlockMetadata(x, y, z), z);
        if (te instanceof TileEntityTowerScaffold) {
            ((TileEntityTowerScaffold) te).paint(held.getItemDamage());
            if (!player.capabilities.isCreativeMode) {
                player.inventory.decrStackSize(player.inventory.currentItem, 1);
            }
        }
        return true;
    }

    // ------------------------------------------------------------ колізія й драбина

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null; // колізія складається зі стінок (addCollisionBoxesToList)
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB mask, List list, Entity entity) {
        int meta = world.getBlockMetadata(x, y, z);
        double h = TowerCraneGeo.SCAF_COL_HW, t = TowerCraneGeo.SCAF_WALL;
        double cx = x + 0.5D, cz = z + 0.5D;
        double y0 = y;
        double y1 = y + (meta == TowerCraneGeo.SCAF_BLOCKS - 1 ? 1.5D : 1.0D);
        add(list, mask, cx - h, y0, cz - h, cx + h, y1, cz - h + t);          // північна стінка
        add(list, mask, cx - h, y0, cz + h - t, cx + h, y1, cz + h);          // південна
        add(list, mask, cx - h, y0, cz - h + t, cx - h + t, y1, cz + h - t);  // західна
        add(list, mask, cx + h - t, y0, cz - h + t, cx + h, y1, cz + h - t);  // східна
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static void add(List list, AxisAlignedBB mask, double x0, double y0, double z0, double x1, double y1, double z1) {
        AxisAlignedBB bb = AxisAlignedBB.getBoundingBox(x0, y0, z0, x1, y1, z1);
        if (mask.intersectsWith(bb)) list.add(bb);
    }

    @Override
    public boolean isLadder(IBlockAccess world, int x, int y, int z, EntityLivingBase entity) {
        return true;
    }

    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return -1; }
}
