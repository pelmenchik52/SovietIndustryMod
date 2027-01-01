package com.sovietindustry.items;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;

/** Item registration. */
public class ModItems {
    public static Item wireCoil;
    public static Item craneRemote;
    public static Item craneBucket;
    public static Item craneClaw;
    public static Item headspanCable;
    public static Item flexFixator;

    public static void init() {
        wireCoil = new ItemWireCoil();
        GameRegistry.registerItem(wireCoil, "wireCoil");

        craneRemote = new ItemCraneRemote();
        GameRegistry.registerItem(craneRemote, "craneRemote");

        craneBucket = new ItemCraneAttachment(ItemCraneAttachment.TYPE_BUCKET, "craneBucket", "crane_bucket");
        GameRegistry.registerItem(craneBucket, "craneBucket");

        craneClaw = new ItemCraneAttachment(ItemCraneAttachment.TYPE_CLAW, "craneClaw", "crane_claw");
        GameRegistry.registerItem(craneClaw, "craneClaw");

        headspanCable = new ItemHeadspanCable();
        GameRegistry.registerItem(headspanCable, "headspanCable");
        flexFixator = new ItemFlexFixator();
        GameRegistry.registerItem(flexFixator, "flexFixator");

    }
}
