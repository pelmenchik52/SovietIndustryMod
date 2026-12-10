package com.sovietindustry;

import com.sovietindustry.blocks.ModBlocks;
import com.sovietindustry.crane.TowerCraneSetup;
import com.sovietindustry.items.ModItems;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

/** Crafting recipes of the mod. */
public class ModRecipes {
    public static void init() {
        // Building blocks
        shaped(new ItemStack(ModBlocks.glassBlock, 8), "LLL", "L L", "LLL",
            'L', Blocks.glass);
        shaped(new ItemStack(ModBlocks.slate, 16), "OOO", "NNN",
            'O', new ItemStack(Blocks.stone, 1, 0), 'N', Blocks.stone_slab);

        // 110 kV
        shaped(new ItemStack(ModBlocks.lep110v1), "GSG", " S ", "SSS",
            'G', Blocks.glass_pane, 'S', "ingotSteel");
        shaped(new ItemStack(ModBlocks.lep110Angle), "GSG", "SPS", "SSS",
            'G', Blocks.glass_pane, 'S', "ingotSteel", 'P', "plateSteel");
        shaped(new ItemStack(ModBlocks.lep110x2), "GSG", "GSG", "SSS",
            'G', Blocks.glass_pane, 'S', "ingotSteel");
        shaped(new ItemStack(ModBlocks.lep110x2Angle), "GSG", "GPG", "SSS",
            'G', Blocks.glass_pane, 'S', "ingotSteel", 'P', "plateSteel");

        // 330 kV
        shaped(new ItemStack(ModBlocks.lep330), "GPG", "S S", "P P",
            'G', Blocks.glass_pane, 'P', "plateSteel", 'S', "ingotSteel");
        shaped(new ItemStack(ModBlocks.lep330Angle), "GPG", "PPP", "P P",
            'G', Blocks.glass_pane, 'P', "plateSteel");
        shaped(new ItemStack(ModBlocks.lep330Tall), "GPG", " P ", "PPP",
            'G', Blocks.glass_pane, 'P', "plateSteel");

        // 500 kV
        shaped(new ItemStack(ModBlocks.lep500), "GPG", "B B", "P P",
            'G', Blocks.glass_pane, 'P', "plateSteel", 'B', "blockSteel");
        shaped(new ItemStack(ModBlocks.lep500Angle), "GBG", "BPB", "B B",
            'G', Blocks.glass_pane, 'B', "blockSteel", 'P', "plateSteel");
        shaped(new ItemStack(ModBlocks.lep500Single), " G ", " B ", "PBP",
            'G', Blocks.glass_pane, 'B', "blockSteel", 'P', "plateSteel");

        // 750 kV
        shaped(new ItemStack(ModBlocks.lep750), "GBG", "B B", "B B",
            'G', Blocks.glass_pane, 'B', "blockSteel");
        shaped(new ItemStack(ModBlocks.lep750Angle), "GBG", "BBB", "B B",
            'G', Blocks.glass_pane, 'B', "blockSteel");
        shaped(new ItemStack(ModBlocks.lep750Single), "GGG", " B ", "BBB",
            'G', Blocks.glass_pane, 'B', "blockSteel");

        // Pylon extensions
        shaped(new ItemStack(ModBlocks.lep110Ext), "SPS", "S S",
            'S', "ingotSteel", 'P', "plateSteel");
        shaped(new ItemStack(ModBlocks.lep110x2Ext), "SPS", "SPS",
            'S', "ingotSteel", 'P', "plateSteel");
        shaped(new ItemStack(ModBlocks.lep330Ext), "PPP", "P P",
            'P', "plateSteel");

        // Substations
        shaped(new ItemStack(ModBlocks.substation110kV), "GCG", "CKC", "PPP",
            'G', Blocks.glass_pane, 'C', "ingotCopper", 'K', "blockCopper", 'P', "plateSteel");
        shaped(new ItemStack(ModBlocks.substation330kV), "GCG", "K1K", "PPP",
            'G', Blocks.glass_pane, 'C', "ingotCopper", 'K', "blockCopper", '1', ModBlocks.substation110kV, 'P', "plateSteel");
        shaped(new ItemStack(ModBlocks.substation500kV), "GKG", "K3K", "BPB",
            'G', Blocks.glass_pane, 'K', "blockCopper", '3', ModBlocks.substation330kV, 'B', "blockSteel", 'P', "plateSteel");
        shaped(new ItemStack(ModBlocks.substation750kV), "GKG", "K5K", "BBB",
            'G', Blocks.glass_pane, 'K', "blockCopper", '5', ModBlocks.substation500kV, 'B', "blockSteel");
        shaped(new ItemStack(ModBlocks.portal750), "GGG", "PBP", "B B",
            'G', Blocks.glass_pane, 'P', "plateSteel", 'B', "blockSteel");

        // Cranes
        shaped(new ItemStack(ModBlocks.craneRail, 8), "SSS", "PPP",
            'S', "ingotSteel", 'P', "plateSteel");
        shaped(new ItemStack(ModBlocks.craneController), "PGP", "PRP", "PPP",
            'P', "plateSteel", 'G', Blocks.glass_pane, 'R', Items.redstone);
        shaped(new ItemStack(ModBlocks.portCraneController), "PGP", "PRP", "BPB",
            'P', "plateSteel", 'G', Blocks.glass_pane, 'R', Items.redstone, 'B', "blockSteel");
        shaped(new ItemStack(TowerCraneSetup.towerCraneTop), "BBB", "PRG", " P ",
            'B', "blockSteel", 'P', "plateSteel", 'R', Items.redstone, 'G', Blocks.glass_pane);
        shaped(new ItemStack(TowerCraneSetup.towerScaffold, 4), "S S", " S ", "S S",
            'S', "ingotSteel");
        shaped(new ItemStack(TowerCraneSetup.towerBase), "SSS", "BPB", "BBB",
            'S', "ingotSteel", 'B', "blockSteel", 'P', "plateSteel");

        // Items
        shaped(new ItemStack(ModItems.wireCoil), "CCC", "C C", "CCC",
            'C', "ingotCopper");
        shaped(new ItemStack(ModItems.craneRemote), " S ", "PRP", "PCP",
            'S', "ingotSteel", 'P', "plateSteel", 'R', Items.redstone, 'C', "ingotCopper");
        shaped(new ItemStack(ModItems.craneBucket), "S S", "P P", " P ",
            'S', "ingotSteel", 'P', "plateSteel");
        shaped(new ItemStack(ModItems.craneClaw), " S ", "P P", "S S",
            'S', "ingotSteel", 'P', "plateSteel");

        // Single-phase masts: switch between phase variants in the crafting grid
        convert(ModBlocks.lep500Single, ModBlocks.lep500SingleSide);
        convert(ModBlocks.lep500SingleSide, ModBlocks.lep500Single);
        convert(ModBlocks.lep750Single, ModBlocks.lep750SingleLeft);
        convert(ModBlocks.lep750SingleLeft, ModBlocks.lep750SingleRight);
        convert(ModBlocks.lep750SingleRight, ModBlocks.lep750Single);
    }

    private static void shaped(ItemStack output, Object... recipe) {
        GameRegistry.addRecipe(new ShapedOreRecipe(output, recipe));
    }

    private static void convert(Block from, Block to) {
        GameRegistry.addShapelessRecipe(new ItemStack(to), new ItemStack(from));
    }
}
