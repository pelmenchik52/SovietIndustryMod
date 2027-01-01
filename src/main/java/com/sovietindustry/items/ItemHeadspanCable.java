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

/** Coil of headspan cable: strings or takes down the transverse cables of two flexible crossbeam towers by hand. */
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
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityLepDummy && ((TileEntityLepDummy) te).valid) {
            TileEntityLepDummy d = (TileEntityLepDummy) te;
            te = world.getTileEntity(d.mx, d.my, d.mz);
        }
        if (!(te instanceof TileEntityFlexMast)) return false;
        if (world.isRemote) return true;
        TileEntityFlexMast mast = (TileEntityFlexMast) te;

        if (player.isSneaking()) {
            // cables taken down by hand stay down: no automatic stringing for the pair
            mast.unstring();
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
            stack.setTagCompound(tag);
            say(player, "chat.headspan.start");
            return true;
        }

        int sx = tag.getInteger("hx"), sy = tag.getInteger("hy"), sz = tag.getInteger("hz");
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
        double[] h = TileEntityFlexMast.cableHeights(sy, first.mastHeight, mast.yCoord, mast.mastHeight);
        if (h[0] < Math.max(sy, mast.yCoord) + 2.0D) {
            say(player, "chat.headspan.height");
            return true;
        }
        first.setSpan(mast);
        mast.setSpan(first);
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
