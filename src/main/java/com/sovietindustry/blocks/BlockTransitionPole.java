package com.sovietindustry.blocks;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.items.ItemWireCoil;
import com.sovietindustry.tileentities.TileEntityTransitionPole;
import com.sovietindustry.tileentities.TileEntityTransitionTop;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

/** Pole that brings the feeder down to the contact network through a disconnector. */
public class BlockTransitionPole extends BlockContainer {
    public BlockTransitionPole() {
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
        return new TileEntityTransitionPole();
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
        for (int dy = 0; dy <= CatenaryConfig.mastHeight + TileEntityTransitionPole.TOP_ABOVE; dy++) {
            if (y + dy >= 256) return false;
            if (!world.getBlock(x, y + dy, z).isReplaceable(world, x, y + dy, z)) return false;
        }
        return true;
    }

    /** Same orientation as the contact mast: the arm goes right, or left when sneaking. */
    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        float angle = LepMultiblock.snapAngle(placer.rotationYaw);
        if (placer.isSneaking()) angle = (angle + 180.0F) % 360.0F;
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityTransitionPole)) return;
        TileEntityTransitionPole pole = (TileEntityTransitionPole) te;
        pole.setAngle(angle);
        LepMultiblock.buildMast(world, x, y, z, pole.mastHeight + TileEntityTransitionPole.TOP_ABOVE);
        if (world.isRemote) return;
        int ty = y + pole.mastHeight + TileEntityTransitionPole.TOP_ABOVE;
        world.setBlock(x, ty, z, ModBlocks.transitionTop, 0, 3);
        TileEntity top = world.getTileEntity(x, ty, z);
        if (top instanceof TileEntityTransitionTop) {
            ((TileEntityTransitionTop) top).setBase(x, y, z);
            ((TileEntityTransitionTop) top).setAngle(angle);
        }
    }

    /** Opens or closes the disconnector. A wire tool in hand is left to do its own job. */
    public static boolean operate(World world, int x, int y, int z, EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held != null && (held.getItem() instanceof ItemWireCoil || ItemWireCoil.isNtmWiring(held))) return false;
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityTransitionPole)) return false;
        if (!world.isRemote) {
            TileEntityTransitionPole pole = (TileEntityTransitionPole) te;
            pole.toggle();
            world.playSoundEffect(x + 0.5D, y + 1.0D, z + 0.5D, "random.click", 0.6F, pole.isClosed() ? 0.7F : 0.5F);
            player.addChatMessage(new ChatComponentText(pole.isClosed()
                ? EnumChatFormatting.GREEN + "Disconnector closed: the contact network is fed"
                : EnumChatFormatting.YELLOW + "Disconnector open: the feeder is cut off from this contact line"));
        }
        return true;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        return operate(world, x, y, z, player);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityTransitionPole) {
            TileEntityTransitionPole pole = (TileEntityTransitionPole) te;
            TileEntityTransitionTop top = pole.getTop();
            pole.disconnectAndSync();
            if (!world.isRemote && top != null) {
                top.disconnectAndSync();
                world.setBlockToAir(x, top.yCoord, z);
            }
            LepMultiblock.removeMast(world, x, y, z, pole.mastHeight + TileEntityTransitionPole.TOP_ABOVE);
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("sovietindustry:pdn_slab");
    }
}
