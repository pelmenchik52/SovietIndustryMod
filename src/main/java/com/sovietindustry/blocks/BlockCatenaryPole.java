package com.sovietindustry.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntityCatenaryPole;

/** Reinforced concrete pole of a rigid crossbeam. */
public class BlockCatenaryPole extends BlockContainer {
    public static final int HEIGHT = 9;

    public BlockCatenaryPole() {
        super(Material.rock);
        setHardness(5.0F);
        setResistance(20.0F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 1);
        setCreativeTab(SovietIndustryMod.tabSoviet);
        setBlockBounds(0.3F, 0.0F, 0.3F, 0.7F, 1.0F, 0.7F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityCatenaryPole();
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
        if (!World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)) return false;
        for (int dy = 0; dy < HEIGHT; dy++) {
            if (y + dy >= 256) return false;
            Block b = world.getBlock(x, y + dy, z);
            if (!world.isAirBlock(x, y + dy, z) && !b.isReplaceable(world, x, y + dy, z)) return false;
        }
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        LepMultiblock.buildMast(world, x, y, z, HEIGHT);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        LepMultiblock.removeMast(world, x, y, z, HEIGHT);
        super.breakBlock(world, x, y, z, block, meta);
    }
}
