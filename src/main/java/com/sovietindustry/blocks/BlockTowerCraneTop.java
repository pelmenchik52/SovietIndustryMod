package com.sovietindustry.blocks;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntityTowerCrane;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Верхня частина баштового крана. Ставиться на останню секцію башти.
 * Люк знаходиться на нижній грані: ПКМ по ньому знизу (з драбини) — і ви в кабіні.
 */
public class BlockTowerCraneTop extends BlockContainer {

    public BlockTowerCraneTop() {
        super(Material.iron);
        setBlockName("sovietTowerCrane");
        setBlockTextureName(SovietIndustryMod.MODID + ":tower_crane_top");
        setHardness(6.0F);
        setResistance(40.0F);
        setStepSound(soundTypeMetal);
        setLightOpacity(0);
        setCreativeTab(SovietIndustryMod.tabSoviet);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityTowerCrane();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hx, float hy, float hz) {
        if (side != 0) return false; // люк лише на нижній грані
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityTowerCrane) ((TileEntityTowerCrane) te).enter(player);
        }
        return true;
    }

    /** Стріла дивиться туди, куди дивився гравець під час установки. */
    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        if (world.isRemote) return;
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityTowerCrane) {
            double snapped = Math.round((placer.rotationYaw + 90.0D) / 90.0D) * 90.0D;
            ((TileEntityTowerCrane) te).setPhiInstant(snapped);
        }
    }

    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return -1; }
}
