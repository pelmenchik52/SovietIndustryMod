package com.sovietindustry.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntityCatenaryTopArm;

/** Feeder support standing on top of the girder of a rigid crossbeam. */
public class BlockCatenaryTopArm extends BlockContainer {
    public BlockCatenaryTopArm() {
        super(Material.iron);
        setHardness(3.0F);
        setResistance(10.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 1);
        setCreativeTab(SovietIndustryMod.tabSoviet);
        setBlockBounds(0.35F, 0.0F, 0.35F, 0.65F, 1.0F, 0.65F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityCatenaryTopArm();
    }

    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && world.getBlock(x, y - 1, z) instanceof BlockCatenaryTruss;
    }

    /** The arm points along the girder, the way the player looks; the other way when sneaking. */
    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityCatenaryTopArm)) return;
        double yaw = Math.toRadians(placer.rotationYaw);
        boolean alongZ = (world.getBlockMetadata(x, y - 1, z) & 1) != 0;
        boolean positive = (alongZ ? Math.cos(yaw) : -Math.sin(yaw)) >= 0.0D;
        if (placer.isSneaking()) positive = !positive;
        float angle = alongZ ? (positive ? 270.0F : 90.0F) : (positive ? 180.0F : 0.0F);
        ((TileEntityCatenaryTopArm) te).setAngle(angle);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (world.isRemote || world.getBlock(x, y - 1, z) instanceof BlockCatenaryTruss) return;
        dropBlockAsItem(world, x, y, z, 0, 0);
        world.setBlockToAir(x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityCatenaryTopArm) {
            ((TileEntityCatenaryTopArm) te).disconnectAndSync();
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
