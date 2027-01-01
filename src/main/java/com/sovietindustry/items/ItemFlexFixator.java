package com.sovietindustry.items;

import java.util.List;

import com.sovietindustry.SovietIndustryMod;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

/** Fixator hung on a flexible crossbeam tower; the tower handles the click. */
public class ItemFlexFixator extends Item {
    public ItemFlexFixator() {
        setUnlocalizedName("flexFixator");
        setTextureName(SovietIndustryMod.MODID + ":flex_fixator");
        setCreativeTab(SovietIndustryMod.tabSoviet);
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean adv) {
        list.add(StatCollector.translateToLocal("item.flexFixator.tip"));
    }
}
