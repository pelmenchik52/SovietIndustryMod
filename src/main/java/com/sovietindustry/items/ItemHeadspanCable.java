package com.sovietindustry.items;

import java.util.List;

import com.sovietindustry.CatenaryConfig;
import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntityFlexMast;
import com.sovietindustry.tileentities.TileEntityLepDummy;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

/** Stretches the transverse cables of a headspan between two flexible crossbeam towers. */
public class ItemHeadspanCable extends Item {
    public ItemHeadspanCable() {
        setMaxStackSize(1);
        setUnlocalizedName("headspanCable");
        setTextureName(SovietIndustryMod.MODID + ":headspan_cable");
        setCreativeTab(SovietIndustryMod.tabSoviet);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
                             int side, float hx, float hy, float hz) {
        double hit = y + (double) hy;
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityLepDummy && ((TileEntityLepDummy) te).valid) {
            TileEntityLepDummy d = (TileEntityLepDummy) te;
            te = world.getTileEntity(d.mx, d.my, d.mz);
        }
        if (!(te instanceof TileEntityFlexMast)) return false;
        if (world.isRemote) return true;
        TileEntityFlexMast mast = (TileEntityFlexMast) te;

        if (player.isSneaking()) {
            mast.removeSpan();
            stack.setTagCompound(null);
            say(player, "chat.headspan.removed");
            return true;
        }
        if (mast.hasSpan) {
            say(player, "chat.headspan.busy");
            return true;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey("hx")) {
            tag = new NBTTagCompound();
            tag.setInteger("hx", mast.xCoord);
            tag.setInteger("hy", mast.yCoord);
            tag.setInteger("hz", mast.zCoord);
            tag.setDouble("hh", hit);
            stack.setTagCompound(tag);
            say(player, "chat.headspan.start");
            return true;
        }

        int sx = tag.getInteger("hx"), sy = tag.getInteger("hy"), sz = tag.getInteger("hz");
        double height = tag.getDouble("hh");
        stack.setTagCompound(null);
        TileEntity other = world.getTileEntity(sx, sy, sz);
        if (!(other instanceof TileEntityFlexMast) || other == mast || ((TileEntityFlexMast) other).hasSpan) {
            say(player, "chat.headspan.badStart");
            return true;
        }
        TileEntityFlexMast first = (TileEntityFlexMast) other;
        double dx = mast.xCoord - sx, dz = mast.zCoord - sz;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 3.0D || dist > CatenaryConfig.maxSpan) {
            say(player, "chat.headspan.distance");
            return true;
        }
        // the lower cable is horizontal, at the height of the first click
        double low = Math.max(sy, mast.yCoord) + 2.0D;
        double high = Math.min(sy + first.mastHeight, mast.yCoord + mast.mastHeight) - 2.2D;
        if (low > high) {
            say(player, "chat.headspan.height");
            return true;
        }
        height = Math.round(Math.max(low, Math.min(high, height)) * 4.0D) / 4.0D;
        first.setSpan(mast, height);
        mast.setSpan(first, height);
        say(player, "chat.headspan.done");
        return true;
    }

    private static void say(EntityPlayer player, String key) {
        player.addChatMessage(new ChatComponentTranslation(key));
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean adv) {
        list.add(StatCollector.translateToLocal("item.headspanCable.tip"));
    }
}
