package com.sovietindustry.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.sovietindustry.SovietIndustryMod;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * One block of the lattice girder of a rigid crossbeam.
 * Metadata bit 0: runs along Z. Bit 1: the diagonal descends towards the positive end.
 */
public class BlockCatenaryTruss extends Block {
    /** Set by the client proxy. */
    public static int renderId = 0;

    /** The middle block of a girder has crossed diagonals. */
    public final boolean middle;

    public BlockCatenaryTruss(boolean middle) {
        super(Material.iron);
        this.middle = middle;
        setHardness(3.0F);
        setResistance(15.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 1);
    }

    @Override
    public int getRenderType() {
        return renderId;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        if ((world.getBlockMetadata(x, y, z) & 1) != 0) {
            setBlockBounds(0.25F, 0.0F, 0.0F, 0.75F, 0.7F, 1.0F);
        } else {
            setBlockBounds(0.0F, 0.0F, 0.25F, 1.0F, 0.7F, 0.75F);
        }
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    /** The girder runs across the view; the diagonal looks like "\\", or "/" when sneaking. */
    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int facing = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        int meta = facing & 1;
        boolean descends = (facing >= 2) != placer.isSneaking();
        world.setBlockMetadataWithNotify(x, y, z, descends ? meta | 2 : meta, 2);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon(SovietIndustryMod.MODID + ":lep_steel");
    }
}
