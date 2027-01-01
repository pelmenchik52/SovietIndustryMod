package com.sovietindustry.items;

import java.util.List;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.blocks.ModBlocks;
import com.sovietindustry.tileentities.TileEntityFlexMast;
import com.sovietindustry.tileentities.TileEntityHeadspanHanger;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

/** Fixator of a flexible crossbeam: on a tower (the tower handles the click) or on the cables over a track. */
public class ItemFlexFixator extends Item {
    public ItemFlexFixator() {
        setUnlocalizedName("flexFixator");
        setTextureName(SovietIndustryMod.MODID + ":flex_fixator");
        setCreativeTab(SovietIndustryMod.tabSoviet);
    }

    /** Click on a headspan cable, or on the ground under it; Shift takes the hanger down. */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
                             int side, float hx, float hy, float hz) {
        return use(stack, player, world, new int[] { x, y, z });
    }

    /** The cables are out of the normal reach, so a click into the air counts too. */
    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        use(stack, player, world, null);
        return stack;
    }

    private boolean use(ItemStack stack, EntityPlayer player, World world, int[] ground) {
        if (player.isSneaking()) {
            TileEntityHeadspanHanger hanger = TileEntityHeadspanHanger.aimed(world, player);
            if (hanger == null && ground != null) {
                hanger = TileEntityHeadspanHanger.above(world, ground[0], ground[1], ground[2]);
            }
            if (hanger == null) return false;
            if (!world.isRemote) {
                hanger.noDrop = player.capabilities.isCreativeMode;
                world.setBlockToAir(hanger.xCoord, hanger.yCoord, hanger.zCoord);
            }
            return true;
        }

        TileEntityFlexMast.Aim aim = TileEntityFlexMast.aimCable(world, player);
        if (aim == null && ground != null) aim = under(world, ground[0], ground[1], ground[2]);
        if (aim == null) return false;
        if (world.isRemote) return true;

        int x = MathHelper.floor_double(aim.x), z = MathHelper.floor_double(aim.z);
        int cy = (int) Math.floor(aim.mast.spanHeight);
        if (TileEntityHeadspanHanger.above(world, x, aim.mast.yCoord, z) != null || !world.isAirBlock(x, cy, z)) {
            say(player, "chat.hanger.busy");
            return true;
        }
        Item insulator = Item.getItemFromBlock(ModBlocks.catenaryInsulator);
        boolean creative = player.capabilities.isCreativeMode;
        if (!creative && !player.inventory.consumeInventoryItem(insulator)) {
            say(player, "chat.hanger.needInsulator");
            return true;
        }
        world.setBlock(x, cy, z, ModBlocks.headspanHanger);
        TileEntity te = world.getTileEntity(x, cy, z);
        if (te instanceof TileEntityHeadspanHanger) {
            ((TileEntityHeadspanHanger) te).attach(aim.mast, aim.x - (x + 0.5D), aim.z - (z + 0.5D));
        }
        if (!creative) stack.stackSize--;
        player.inventoryContainer.detectAndSendChanges();
        say(player, "chat.hanger.done");
        return true;
    }

    /** The cable point above a clicked block. */
    private static TileEntityFlexMast.Aim under(World world, int x, int y, int z) {
        TileEntityFlexMast.Aim best = null;
        double bestOff = 0.75D;
        for (Object o : world.loadedTileEntityList) {
            if (!(o instanceof TileEntityFlexMast) || !((TileEntityFlexMast) o).hasSpan) continue;
            TileEntityFlexMast m = (TileEntityFlexMast) o;
            double dx = m.spanX - m.xCoord, dz = m.spanZ - m.zCoord;
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len < 3.0D || m.spanHeight <= y + 1) continue;
            double px = x - m.xCoord, pz = z - m.zCoord;
            double along = (px * dx + pz * dz) / len;
            double off = Math.abs(px * dz - pz * dx) / len;
            if (along < 1.2D || along > len - 1.2D || off > bestOff) continue;
            bestOff = off;
            best = new TileEntityFlexMast.Aim(m, m.xCoord + 0.5D + dx * along / len, m.zCoord + 0.5D + dz * along / len);
        }
        return best;
    }

    private static void say(EntityPlayer player, String key) {
        player.addChatMessage(new ChatComponentTranslation(key));
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean adv) {
        list.add(StatCollector.translateToLocal("item.flexFixator.tip"));
    }
}
