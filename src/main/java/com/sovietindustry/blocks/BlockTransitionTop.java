package com.sovietindustry.blocks;

import java.util.Random;

import com.sovietindustry.tileentities.TileEntityTransitionTop;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

/** Wire point of the feeder crossarm on a transition pole. */
public class BlockTransitionTop extends BlockContainer {
    public BlockTransitionTop() {
        super(Material.iron);
        setHardness(5.0F);
        setResistance(20.0F);
        setStepSound(soundTypeMetal);
        setBlockBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.6F, 0.8F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityTransitionTop();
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
    public int getMobilityFlag() {
        return 2;
    }

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) {
        return null;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!world.isRemote && te instanceof TileEntityTransitionTop) {
            int[] b = ((TileEntityTransitionTop) te).getBase();
            if (b != null && world.getBlock(b[0], b[1], b[2]) == ModBlocks.transitionPole) {
                world.func_147480_a(b[0], b[1], b[2], true);
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        return new ItemStack(ModBlocks.transitionPole);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("sovietindustry:pdn_slab");
    }
}
