package com.sovietindustry.blocks;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.items.ItemCraneAttachment;
import com.sovietindustry.tileentities.TileEntityTowerCrane;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Верхня частина баштового крана.
 *   ПКМ з будь-якої сторони: сісти в кабіну.
 *   ПКМ предметом-насадкою (ківш, клешня): встановити її на гак (стара повертається).
 *   Shift + ПКМ порожньою рукою: зняти насадку.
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
        if (world.isRemote) return true;
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityTowerCrane)) return true;
        TileEntityTowerCrane crane = (TileEntityTowerCrane) te;

        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() == Items.dye) {
            crane.paint(held.getItemDamage());
            if (!player.capabilities.isCreativeMode) {
                player.inventory.decrStackSize(player.inventory.currentItem, 1);
            }
            return true;
        }
        if (held != null && held.getItem() instanceof ItemCraneAttachment) {
            crane.installAttachment(player, held);
            return true;
        }
        if (player.isSneaking() && held == null && crane.removeAttachment(player)) {
            return true;
        }
        crane.enter(player);
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        if (world.isRemote) return;
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityTowerCrane) {
            double snapped = Math.round((placer.rotationYaw + 90.0D) / 90.0D) * 90.0D;
            ((TileEntityTowerCrane) te).setPhiInstant(snapped);
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityTowerCrane) {
            ((TileEntityTowerCrane) te).dropCarried();    // вантаж на гаку не зникає разом із краном
            ((TileEntityTowerCrane) te).dropAttachment(); // і насадка теж
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return -1; }
}
