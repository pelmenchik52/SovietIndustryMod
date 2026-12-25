package com.sovietindustry.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntityCatenaryArm;

/** Arm bolted to the side of a crossbeam or its pole; carries the feeder line of the contact masts. */
public class BlockCatenaryArm extends BlockContainer {
    public BlockCatenaryArm() {
        super(Material.iron);
        setHardness(3.0F);
        setResistance(10.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 1);
        setCreativeTab(SovietIndustryMod.tabSoviet);
        setBlockBounds(0.3F, 0.0F, 0.3F, 0.7F, 1.0F, 0.7F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityCatenaryArm();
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

    /** Mounted only on the side of a block: pole, girder end and so on. */
    @Override
    public boolean canPlaceBlockOnSide(World world, int x, int y, int z, int side) {
        if (side < 2) return false;
        ForgeDirection out = ForgeDirection.getOrientation(side);
        return !world.isAirBlock(x - out.offsetX, y, z - out.offsetZ) && canPlaceBlockAt(world, x, y, z);
    }

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ,
                             int meta) {
        return side;
    }

    /** The arm points away from the clicked face. */
    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int side = world.getBlockMetadata(x, y, z);
        float angle = side == 2 ? 90.0F : side == 3 ? 270.0F : side == 4 ? 0.0F : 180.0F;
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityCatenaryArm) {
            ((TileEntityCatenaryArm) te).setAngle(angle);
        }
    }

    /** Falls off when the block it is bolted to is removed. */
    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        int side = world.getBlockMetadata(x, y, z);
        if (world.isRemote || side < 2) return;
        ForgeDirection out = ForgeDirection.getOrientation(side);
        if (world.isAirBlock(x - out.offsetX, y, z - out.offsetZ)) {
            dropBlockAsItem(world, x, y, z, 0, 0);
            world.setBlockToAir(x, y, z);
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityCatenaryArm) {
            ((TileEntityCatenaryArm) te).disconnectAndSync();
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
