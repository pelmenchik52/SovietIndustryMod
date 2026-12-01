package com.sovietindustry.blocks;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.gui.GuiHandler;
import com.sovietindustry.tileentities.TileEntityPortCrane;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

/**
 * Контролер портового крана.
 * ПКМ порожньою рукою: зібрати кран або відкрити меню (енергія, батарея, слот насадки, Rescan).
 * Shift + ПКМ порожньою рукою: сісти в кабіну.
 * ПКМ фарбою: перефарбувати кабіну й противагу.
 */
public class BlockPortCraneController extends BlockContainer {

    @SideOnly(Side.CLIENT)
    private IIcon iconTop;
    @SideOnly(Side.CLIENT)
    private IIcon iconSide;

    public BlockPortCraneController() {
        super(Material.iron);
        setHardness(5.0F);
        setResistance(30.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 1);
        setCreativeTab(SovietIndustryMod.tabSoviet);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityPortCrane();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        if (world.isRemote) return true;
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityPortCrane)) return false;
        TileEntityPortCrane crane = (TileEntityPortCrane) te;
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() == Items.dye) {
            crane.paint(held.getItemDamage());
            if (!player.capabilities.isCreativeMode) {
                player.inventory.decrStackSize(player.inventory.currentItem, 1);
            }
        } else if (player.isSneaking() && crane.assembled) {
            crane.enter(player);
        } else if (!crane.assembled) {
            crane.rescan(player);
        } else {
            player.openGui(SovietIndustryMod.instance, GuiHandler.PORT_CRANE, world, x, y, z);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityPortCrane) {
            ((TileEntityPortCrane) te).dropCarried();
            ((TileEntityPortCrane) te).dropInventoryItems();
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side < 2 ? iconTop : iconSide;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        iconTop = reg.registerIcon(SovietIndustryMod.MODID + ":port_crane_controller_top");
        iconSide = reg.registerIcon(SovietIndustryMod.MODID + ":port_crane_controller_side");
        blockIcon = iconSide;
    }
}