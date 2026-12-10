package com.sovietindustry.items;

import com.sovietindustry.SovietIndustryMod;

import net.minecraft.item.Item;

/** Bucket and claw attachments of the port crane. */
public class ItemCraneAttachment extends Item {
    public static final int TYPE_BUCKET = 1;
    public static final int TYPE_CLAW = 2;

    public final int attachmentType;

    public ItemCraneAttachment(int type, String name, String iconName) {
        this.attachmentType = type;
        setUnlocalizedName(name);
        setTextureName(SovietIndustryMod.MODID + ":" + iconName);
        setCreativeTab(SovietIndustryMod.tabSoviet);
        setMaxStackSize(1);
    }
}
