package com.sovietindustry.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntityContactMast;

/** Intermediate mast of a railway contact network. */
public class BlockContactMast extends BlockContainer {
    public BlockContactMast() {
        super(Material.rock);
        setHardness(5.0F);
        setResistance(20.0F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 1);
        setCreativeTab(SovietIndustryMod.tabSoviet);
        setBlockBounds(0.25F, 0.0F, 0.25F, 0.75F, 1.0F, 0.75F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityContactMast();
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
        for (int dy = 0; dy < CatenaryConfig.mastHeight; dy++) {
            if (y + dy >= 256) return false;
            Block b = world.getBlock(x, y + dy, z);
            if (!world.isAirBlock(x, y + dy, z) && !b.isReplaceable(world, x, y + dy, z)) return false;
        }
        return true;
    }

    /** The arm goes to the player's right, or to the left when sneaking. */
    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        float angle = LepMultiblock.snapAngle(placer.rotationYaw);
        if (placer.isSneaking()) angle = (angle + 180.0F) % 360.0F;
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityContactMast) {
            TileEntityContactMast mast = (TileEntityContactMast) te;
            mast.setAngle(angle);
            LepMultiblock.buildMast(world, x, y, z, mast.mastHeight);
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityContactMast) {
            TileEntityContactMast mast = (TileEntityContactMast) te;
            mast.disconnectAndSync();
            LepMultiblock.removeMast(world, x, y, z, mast.mastHeight);
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
