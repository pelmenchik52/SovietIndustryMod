package com.sovietindustry.blocks;

import java.util.Random;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.items.ModItems;
import com.sovietindustry.tileentities.TileEntityHeadspanHanger;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

/** Block behind the insulator and fixator on headspan cables; no collision, so trains pass. */
public class BlockHeadspanHanger extends BlockContainer {
    public BlockHeadspanHanger() {
        super(Material.circuits);
        setHardness(1.0F);
        setStepSound(soundTypeMetal);
        setBlockBounds(0.25F, 0.0F, 0.25F, 0.75F, 0.5F, 0.75F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityHeadspanHanger();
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
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) {
        return null;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityHeadspanHanger) {
            TileEntityHeadspanHanger hanger = (TileEntityHeadspanHanger) te;
            hanger.disconnectAndSync();
            if (!world.isRemote && !hanger.noDrop) {
                dropBlockAsItem(world, x, y, z, new ItemStack(ModBlocks.catenaryInsulator));
                dropBlockAsItem(world, x, y, z, new ItemStack(ModItems.flexFixator));
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon(SovietIndustryMod.MODID + ":catenary_steel");
    }
}
