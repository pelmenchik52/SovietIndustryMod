package com.sovietindustry.blocks;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntityFeederPole;
import com.sovietindustry.tileentities.TileEntityLepDummy;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Lattice pole for a feeder line. */
public class BlockFeederPole extends BlockContainer {
    public BlockFeederPole() {
        super(Material.iron);
        setHardness(3.0F);
        setResistance(10.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 1);
        setCreativeTab(SovietIndustryMod.tabSoviet);
        setBlockBounds(0.15F, 0.0F, 0.15F, 0.85F, 1.0F, 0.85F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityFeederPole();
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
        for (int dy = 0; dy < TileEntityFeederPole.HEIGHT; dy++) {
            if (!world.getBlock(x, y + dy, z).isReplaceable(world, x, y + dy, z)) return false;
        }
        return World.doesBlockHaveSolidTopSurface(world, x, y - 1, z);
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        if (world.isRemote) return;
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityFeederPole) {
            ((TileEntityFeederPole) te).setAngle(BlockTractionSubstation.angleFor(placer.rotationYaw));
        }
        for (int dy = 1; dy < TileEntityFeederPole.HEIGHT; dy++) {
            world.setBlock(x, y + dy, z, ModBlocks.lep110Dummy, 0, 3);
            TileEntity d = world.getTileEntity(x, y + dy, z);
            if (d instanceof TileEntityLepDummy) ((TileEntityLepDummy) d).setMaster(x, y, z);
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!world.isRemote && te instanceof TileEntityFeederPole) {
            ((TileEntityFeederPole) te).disconnectAndSync();
            for (int dy = 1; dy < TileEntityFeederPole.HEIGHT; dy++) {
                TileEntity d = world.getTileEntity(x, y + dy, z);
                if (d instanceof TileEntityLepDummy && ((TileEntityLepDummy) d).my == y) {
                    world.setBlockToAir(x, y + dy, z);
                }
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("sovietindustry:pdn_slab");
    }
}
