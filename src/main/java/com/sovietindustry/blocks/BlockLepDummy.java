package com.sovietindustry.blocks;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.hbm.tileentity.network.TileEntityPylonBase;
import com.sovietindustry.items.ItemWireCoil;
import com.sovietindustry.tileentities.TileEntityLepDummy;
import com.sovietindustry.tileentities.TileEntityLepPylon;
import com.sovietindustry.tileentities.TileEntitySubstation330kV;
import com.sovietindustry.tileentities.TileEntitySubstation500kV;
import com.sovietindustry.tileentities.TileEntitySubstation750kV;
import com.sovietindustry.tileentities.TileEntityPortal750;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

/** Invisible filler block of pylon and substation multiblocks. */
public class BlockLepDummy extends BlockContainer {
    public BlockLepDummy() {
        super(Material.rock);
        setHardness(4.0F);
        setResistance(15.0F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 1);
        setBlockBounds(0.25F, 0.0F, 0.25F, 0.75F, 1.0F, 0.75F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityLepDummy();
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
    public Item getItemDropped(int meta, Random rand, int fortune) {
        return null;
    }

    @Override
    public int quantityDropped(Random rand) {
        return 0;
    }

    @Override
    public int getMobilityFlag() {
        return 2;
    }

    private TileEntityLepDummy getDummy(IBlockAccess world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityLepDummy && ((TileEntityLepDummy) te).valid) {
            return (TileEntityLepDummy) te;
        }
        return null;
    }

    private static boolean isTower(Block b) {
        return b instanceof BlockLepExtension || b == ModBlocks.catenaryPole || b == ModBlocks.contactMast || b == ModBlocks.flexMast || b == ModBlocks.lep110v1 || b == ModBlocks.lep110Angle || b == ModBlocks.substation110kV || b == ModBlocks.tractionSubstation || b == ModBlocks.feederPole || b == ModBlocks.transitionPole
            || b == ModBlocks.lep110x2 || b == ModBlocks.lep110x2Angle
            || b == ModBlocks.lep330 || b == ModBlocks.lep330Angle || b == ModBlocks.lep330Tall
            || b == ModBlocks.substation330kV || b == ModBlocks.substation750kV || b == ModBlocks.substation500kV
            || b == ModBlocks.portal750
            || b == ModBlocks.lep500 || b == ModBlocks.lep500Angle || b instanceof BlockLep500Single
            || b == ModBlocks.lep750 || b == ModBlocks.lep750Angle || b instanceof BlockLep750Single;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        TileEntityLepDummy d = getDummy(world, x, y, z);
        if (d == null) {
            setBlockBounds(0.25F, 0.0F, 0.25F, 0.75F, 1.0F, 0.75F);
            return;
        }
        float angle = 0.0F;
        TileEntity mt = world.getTileEntity(d.mx, d.my, d.mz);
        if (mt instanceof TileEntityLepPylon) angle = ((TileEntityLepPylon) mt).angle;
        float[] b = LepMultiblock.bounds(world.getBlock(d.mx, d.my, d.mz), x - d.mx, y - d.my, z - d.mz, angle);
        setBlockBounds(b[0], b[1], b[2], b[3], b[4], b[5]);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        // parts hung on a flexible crossbeam tower
        TileEntity cell = world.getTileEntity(x, y, z);
        if (cell instanceof TileEntityLepDummy && ((TileEntityLepDummy) cell).valid) {
            TileEntityLepDummy d = (TileEntityLepDummy) cell;
            if (world.getBlock(d.mx, d.my, d.mz) == ModBlocks.flexMast
                && BlockFlexMast.operate(world, d.mx, d.my, d.mz, player, side, y + (double) hitY)) {
                return true;
            }
        }
        // the drive box at the foot of a transition pole
        TileEntity part = world.getTileEntity(x, y, z);
        if (part instanceof TileEntityLepDummy) {
            TileEntityLepDummy d = (TileEntityLepDummy) part;
            if (y - d.my <= 2 && world.getBlock(d.mx, d.my, d.mz) == ModBlocks.transitionPole
                && BlockTransitionPole.operate(world, d.mx, d.my, d.mz, player)) {
                return true;
            }
        }
        ItemStack held = player.getHeldItem();
        if (held == null || !ItemWireCoil.isNtmWiring(held) || player.isSneaking()) return false;
        TileEntityPylonBase target = ItemWireCoil.resolve(world, x, y, z);
        if (target == null) return false;
        if (target instanceof com.sovietindustry.api.ITractionPort) {
            if (!world.isRemote) {
                player.addChatMessage(new ChatComponentText(EnumChatFormatting.RED
                    + "Use the Soviet Industry Wire Coil on this traction substation"));
            }
            return true;
        }
        if (target instanceof TileEntitySubstation330kV) {
            if (!world.isRemote) {
                player.addChatMessage(new ChatComponentText(EnumChatFormatting.RED
                    + "Use the Soviet Industry Wire Coil with a 330 kV angle tower on this substation"));
            }
            return true;
        }
        if (target instanceof TileEntitySubstation500kV) {
            if (!world.isRemote) {
                player.addChatMessage(new ChatComponentText(EnumChatFormatting.RED
                    + "Use the Soviet Industry Wire Coil with a 500 kV angle tower on this substation"));
            }
            return true;
        }
        if (target instanceof TileEntityPortal750) {
            if (!world.isRemote) {
                player.addChatMessage(new ChatComponentText(EnumChatFormatting.RED
                    + "Use the Soviet Industry Wire Coil on this 750 kV portal"));
            }
            return true;
        }
        if (target instanceof TileEntitySubstation750kV) {
            if (!world.isRemote) {
                player.addChatMessage(new ChatComponentText(EnumChatFormatting.RED
                    + "Use the Soviet Industry Wire Coil with a 750 kV angle tower on this substation"));
            }
            return true;
        }
        return held.getItem().onItemUse(held, player, world, target.xCoord, target.yCoord, target.zCoord,
            side, hitX, hitY, hitZ);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (world.isRemote) return;
        TileEntityLepDummy d = getDummy(world, x, y, z);
        if (d != null && !world.blockExists(d.mx, d.my, d.mz)) return;
        if (d == null || !isTower(world.getBlock(d.mx, d.my, d.mz))) {
            world.setBlockToAir(x, y, z);
        }
    }

    @Override
public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
    TileEntity te = world.getTileEntity(x, y, z);
    if (te instanceof TileEntityLepDummy) {
        TileEntityLepDummy d = (TileEntityLepDummy) te;
        if (d.valid && !world.isAirBlock(d.mx, d.my, d.mz)) {
            Block master = world.getBlock(d.mx, d.my, d.mz);
            if (master != this) {
                world.setBlockToAir(d.mx, d.my, d.mz);
            }
        }
    }
    super.breakBlock(world, x, y, z, block, meta);
}

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        TileEntityLepDummy d = getDummy(world, x, y, z);
        if (d != null) {
            Block m = world.getBlock(d.mx, d.my, d.mz);
            if (isTower(m)) return new ItemStack(m);
        }
        return new ItemStack(ModBlocks.lep110v1);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public void registerBlockIcons(net.minecraft.client.renderer.texture.IIconRegister reg) {
        blockIcon = reg.registerIcon("sovietindustry:pdn_slab");
    }
}
