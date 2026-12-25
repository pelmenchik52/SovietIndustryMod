package com.sovietindustry.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntityCatenaryArm;

/** Side arm on top of a crossbeam that carries the feeder line of the contact masts. */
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

    /** Like the contact mast: the arm goes to the player's right, or to the left when sneaking. */
    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        float angle = LepMultiblock.snapAngle(placer.rotationYaw);
        if (placer.isSneaking()) angle = (angle + 180.0F) % 360.0F;
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityCatenaryArm) {
            ((TileEntityCatenaryArm) te).setAngle(angle);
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
