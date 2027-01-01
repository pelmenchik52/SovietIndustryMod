package com.sovietindustry;

import com.sovietindustry.blocks.ModBlocks;
import com.sovietindustry.crane.TowerCraneSetup;
import com.sovietindustry.items.ModItems;

import com.hbm.items.machine.ItemCircuit.EnumCircuitType;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

/** Crafting recipes of the mod (NTM-integrated). */
public class ModRecipes {

    private static net.minecraft.item.Item coil() { return com.hbm.items.ModItems.coil_copper; }
    private static Block scaffold() { return com.hbm.blocks.ModBlocks.steel_scaffold; }
    private static Block pillar() { return com.hbm.blocks.ModBlocks.concrete_pillar; }
    private static Block concrete() { return com.hbm.blocks.ModBlocks.concrete_smooth; }
    private static ItemStack concreteSlab() {
        Block slab = com.hbm.blocks.ModBlocks.concrete_slab;
        net.minecraft.item.Item item = net.minecraft.item.Item.getItemFromBlock(slab);
        for (int meta = 0; meta < 16; meta++) {
            ItemStack st = new ItemStack(item, 1, meta);
            String name = item.getUnlocalizedName(st);
            if (name != null && name.endsWith(".concrete_smooth")) return st;
        }
        return new ItemStack(item, 1, 0);
    }
    private static net.minecraft.item.Item motor() { return com.hbm.items.ModItems.motor; }
    private static ItemStack circuit() {
        return new ItemStack(com.hbm.items.ModItems.circuit, 1, EnumCircuitType.BASIC.ordinal());
    }
    private static ItemStack circuitAdv() {
        return new ItemStack(com.hbm.items.ModItems.circuit, 1, EnumCircuitType.ADVANCED.ordinal());
    }

    public static void init() {
        shaped(new ItemStack(ModBlocks.glassBlock, 8), "LLL", "L L", "LLL",
            'L', Blocks.glass);
        shaped(new ItemStack(ModBlocks.slate, 16), "OOO", "NNN",
            'O', new ItemStack(Blocks.stone, 1, 0), 'N', Blocks.stone_slab);

        shaped(new ItemStack(ModBlocks.contactMast), "PPC", " Z ", " Z ",
            'C', coil(), 'P', "plateSteel", 'Z', pillar());
        shaped(new ItemStack(ModItems.flexFixator, 4), "PSS",
            'P', "plateSteel", 'S', "ingotSteel");
        shaped(new ItemStack(ModItems.headspanCable), " SS", "SPS", "SS ",
            'P', "plateSteel", 'S', "ingotSteel");
        shaped(new ItemStack(ModBlocks.flexMast), "CAC", " A ", " Z ",
            'C', coil(), 'A', scaffold(), 'Z', concrete());
        shaped(new ItemStack(ModBlocks.lep110v1), "CPC", " A ", " Z ",
            'C', coil(), 'P', "plateSteel", 'A', scaffold(), 'Z', pillar());
        shaped(new ItemStack(ModBlocks.lep110Angle), "CPC", "SAS", "AAA",
            'C', coil(), 'P', "plateSteel", 'S', "ingotSteel", 'A', scaffold());
        shaped(new ItemStack(ModBlocks.lep110x2), "CPC", "CAC", " Z ",
            'C', coil(), 'P', "plateSteel", 'A', scaffold(), 'Z', pillar());
        shaped(new ItemStack(ModBlocks.lep110x2Angle), "CPC", "CAC", "SAS",
            'C', coil(), 'P', "plateSteel", 'S', "ingotSteel", 'A', scaffold());

        shaped(new ItemStack(ModBlocks.lep330), "CPC", "CAC", "PZP",
            'C', coil(), 'P', "plateSteel", 'A', scaffold(), 'Z', pillar());
        shaped(new ItemStack(ModBlocks.lep330Angle), "CPC", "PAP", "AZA",
            'C', coil(), 'P', "plateSteel", 'A', scaffold(), 'Z', concrete());
        shaped(new ItemStack(ModBlocks.lep330Tall), "CAC", "CAC", "PZP",
            'C', coil(), 'P', "plateSteel", 'A', scaffold(), 'Z', concrete());

        shaped(new ItemStack(ModBlocks.lep500), "CPC", "A A", "PZP",
            'C', coil(), 'P', "plateSteel", 'A', scaffold(), 'Z', concrete());
        shaped(new ItemStack(ModBlocks.lep500Angle), "CAC", "APA", "AAA",
            'C', coil(), 'A', scaffold(), 'P', "plateSteel");
        shaped(new ItemStack(ModBlocks.lep500Single), " C ", " A ", "PZP",
            'C', coil(), 'A', scaffold(), 'P', "plateSteel", 'Z', concrete());

        shaped(new ItemStack(ModBlocks.lep750), "CAC", "AZA", "A A",
            'C', coil(), 'A', scaffold(), 'Z', concrete());
        shaped(new ItemStack(ModBlocks.lep750Angle), "CAC", "AAA", "AAA",
            'C', coil(), 'A', scaffold());
        shaped(new ItemStack(ModBlocks.lep750Single), "CCC", " A ", "AZA",
            'C', coil(), 'A', scaffold(), 'Z', concrete());

        shaped(new ItemStack(ModBlocks.lep110Ext), "APA", "A A",
            'A', scaffold(), 'P', "plateSteel");
        shaped(new ItemStack(ModBlocks.lep110x2Ext), "APA", "APA",
            'A', scaffold(), 'P', "plateSteel");
        shaped(new ItemStack(ModBlocks.lep330Ext), "PAP", "A A", "PAP",
            'A', scaffold(), 'P', "plateSteel");

        shaped(new ItemStack(ModBlocks.substation110kV), "PCP", "CKC", "ZZZ",
            'C', coil(), 'K', "blockCopper", 'P', "plateSteel", 'Z', concrete());
        shaped(new ItemStack(ModBlocks.feederPole, 2), "CSC", " S ", " Z ",
            'C', coil(), 'S', "ingotSteel", 'Z', concrete());
        shaped(new ItemStack(ModBlocks.transitionPole), "CKC", " M ", " Z ",
            'C', coil(), 'K', circuit(), 'M', ModBlocks.contactMast, 'Z', concrete());
        shaped(new ItemStack(ModBlocks.tractionSubstation), "CNC", "K1K", "ZZZ",
            'C', coil(), 'N', circuit(), 'K', "blockCopper", '1', ModBlocks.substation110kV, 'Z', concrete());
        shaped(new ItemStack(ModBlocks.substation330kV), "CNC", "K1K", "PZP",
            'C', coil(), 'N', circuit(), 'K', "blockCopper", '1', ModBlocks.substation110kV,
            'P', "plateSteel", 'Z', concrete());
        shaped(new ItemStack(ModBlocks.substation500kV), "CNC", "K3K", "BZB",
            'C', coil(), 'N', circuit(), 'K', "blockCopper", '3', ModBlocks.substation330kV,
            'B', "blockSteel", 'Z', concrete());
        shaped(new ItemStack(ModBlocks.substation750kV), "CDC", "K5K", "BZB",
            'C', coil(), 'D', circuitAdv(), 'K', "blockCopper", '5', ModBlocks.substation500kV,
            'B', "blockSteel", 'Z', concrete());
        shaped(new ItemStack(ModBlocks.portal750), "CCC", "PAP", "B B",
            'C', coil(), 'P', "plateSteel", 'A', scaffold(), 'B', "blockSteel");

        shaped(new ItemStack(ModBlocks.craneRail, 8), "SSS", "PPP",
            'S', "ingotSteel", 'P', "plateSteel");
        shaped(new ItemStack(ModBlocks.craneController), "PNP", "CMC", "BRB",
            'P', "plateSteel", 'N', circuit(), 'C', coil(), 'M', motor(),
            'B', "blockSteel", 'R', Items.redstone);
        shaped(new ItemStack(ModBlocks.craneKks10), "PDP", "CMC", "BRB",
            'P', "plateSteel", 'D', circuitAdv(), 'C', coil(), 'M', motor(),
            'B', "blockSteel", 'R', Items.redstone);
        shaped(new ItemStack(ModBlocks.portCraneController), "PDP", "CMC", "BNB",
            'P', "plateSteel", 'D', circuitAdv(), 'C', coil(), 'M', motor(),
            'B', "blockSteel", 'N', circuit());
        shaped(new ItemStack(TowerCraneSetup.towerCraneTop), "BGB", "MNM", "PAP",
            'B', "blockSteel", 'G', Blocks.glass_pane, 'M', motor(), 'N', circuit(),
            'P', "plateSteel", 'A', scaffold());
        shaped(new ItemStack(TowerCraneSetup.towerScaffold, 4), "S S", " S ", "S S",
            'S', "ingotSteel");
        shaped(new ItemStack(TowerCraneSetup.towerBase), "ZAZ", "LBL", "ZPZ",
            'Z', concrete(), 'A', scaffold(), 'L', concreteSlab(), 'B', "blockSteel", 'P', "plateSteel");

        shaped(new ItemStack(ModItems.wireCoil), "CCC", "C C", "CCC",
            'C', "ingotCopper");
        shaped(new ItemStack(ModItems.craneRemote), " C ", "PRP", "PNP",
            'C', coil(), 'P', "plateSteel", 'R', Items.redstone, 'N', circuit());
        shaped(new ItemStack(ModItems.craneBucket), "S S", "PMP", " P ",
            'S', "ingotSteel", 'P', "plateSteel", 'M', motor());
        shaped(new ItemStack(ModItems.craneClaw), "SMS", "P P", "S S",
            'S', "ingotSteel", 'P', "plateSteel", 'M', motor());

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
