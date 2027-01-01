package com.sovietindustry.blocks;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.items.ModItems;
import com.sovietindustry.tileentities.TileEntityFlexMast;

/** Lattice tower of a flexible crossbeam (headspan). */
public class BlockFlexMast extends BlockContainer {
    public BlockFlexMast() {
        super(Material.iron);
        setHardness(5.0F);
        setResistance(20.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 1);
        setCreativeTab(SovietIndustryMod.tabSoviet);
        setBlockBounds(0.05F, 0.0F, 0.05F, 0.95F, 1.0F, 0.95F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityFlexMast();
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
        for (int dy = 0; dy < CatenaryConfig.flexMastHeight; dy++) {
            if (y + dy >= 256) return false;
            if (!world.isAirBlock(x, y + dy, z) && !world.getBlock(x, y + dy, z).isReplaceable(world, x, y + dy, z)) {
                return false;
            }
        }
        return true;
    }

    /** The tracks side goes to the player's right, or to the left when sneaking. */
    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        float angle = LepMultiblock.snapAngle(placer.rotationYaw);
        if (placer.isSneaking()) angle = (angle + 180.0F) % 360.0F;
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityFlexMast) {
            ((TileEntityFlexMast) te).setAngle(angle);
            LepMultiblock.buildMast(world, x, y, z, ((TileEntityFlexMast) te).mastHeight);
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        return operate(world, x, y, z, player, side, y + (double) hitY);
    }

    /**
     * Hangs or removes a part at the clicked height; (x, y, z) is the tower base.
     * Insulator or fixator in hand adds it, Shift with an empty hand removes the nearest one.
     */
    static boolean operate(World world, int x, int y, int z, EntityPlayer player, int side, double hitWorldY) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityFlexMast)) return false;
        TileEntityFlexMast mast = (TileEntityFlexMast) te;

        ItemStack held = player.getHeldItem();
        Item insulator = Item.getItemFromBlock(ModBlocks.catenaryInsulator);
        boolean isInsulator = held != null && held.getItem() == insulator;
        boolean isFixator = held != null && held.getItem() == ModItems.flexFixator;
        boolean remove = held == null && player.isSneaking();
        if (!isInsulator && !isFixator && !remove) return false;
        if (world.isRemote) return true;

        // heights snap to a quarter of a block
        double height = Math.round((hitWorldY - y) * 4.0D) / 4.0D;
        int face = localFace(side, mast.angle, player);

        if (remove) {
            int removed = mast.removeNear(hitWorldY - y, face);
            if (removed != 0) {
                give(player, new ItemStack(removed == 1 ? insulator : ModItems.flexFixator));
            }
            return true;
        }
        boolean added = isInsulator ? mast.addFeeder(height, face) : mast.addFixator(height, face);
        if (!added) {
            player.addChatMessage(new ChatComponentTranslation(
                isInsulator ? "chat.flexMast.hasInsulator" : "chat.flexMast.hasFixator"));
        } else if (!player.capabilities.isCreativeMode) {
            held.stackSize--;
            if (held.stackSize <= 0) {
                player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            }
            player.inventoryContainer.detectAndSendChanges();
        }
        return true;
    }

    /** Tower face nearest to the clicked block side; for the top or bottom, the side facing the player. */
    private static int localFace(int side, float angle, EntityPlayer player) {
        double world;
        if (side == 5) world = 0.0D;
        else if (side == 3) world = 90.0D;
        else if (side == 4) world = 180.0D;
        else if (side == 2) world = 270.0D;
        else world = player.rotationYaw - 90.0D;
        int face = (int) Math.round((world - angle) / 90.0D) % 4;
        return face < 0 ? face + 4 : face;
    }

    private static void give(EntityPlayer player, ItemStack stack) {
        if (player.capabilities.isCreativeMode) return;
        if (!player.inventory.addItemStackToInventory(stack)) {
            player.dropPlayerItemWithRandomChoice(stack, false);
        }
        player.inventoryContainer.detectAndSendChanges();
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityFlexMast) {
            TileEntityFlexMast mast = (TileEntityFlexMast) te;
            mast.disconnectAndSync();
            if (!world.isRemote) mast.removeSpan();
            // the hung parts fall with the tower
            if (!world.isRemote) {
                if (mast.hasFeeder()) {
                    dropBlockAsItem(world, x, y, z, new ItemStack(ModBlocks.catenaryInsulator));
                }
                if (mast.fixators.length > 0) {
                    dropBlockAsItem(world, x, y, z, new ItemStack(ModItems.flexFixator, mast.fixators.length));
                }
            }
            LepMultiblock.removeMast(world, x, y, z, mast.mastHeight);
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
