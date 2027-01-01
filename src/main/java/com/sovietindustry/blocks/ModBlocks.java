package com.sovietindustry.blocks;

import com.sovietindustry.SovietIndustryMod;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;

/** Block registration. */
public class ModBlocks {
    public static Block glassBlock;
    public static Block slate;

    public static Block lep110v1;
    public static Block contactMast;
    public static Block flexMast;
    public static Block headspanHanger;
    public static Block barrier;
    public static Block barrierLeft;
    public static Block signalMast;
    public static Block signalDwarf;
    public static Block catenaryPole;
    public static Block catenaryTruss;
    public static Block catenaryInsulator;
    public static Block catenaryTrussMiddle;
    public static Block catenaryArm;
    public static Block catenaryTopArm;
    public static Block lep110Angle;
    public static Block lep110x2;
    public static Block lep110x2Angle;
    public static Block lep330;
    public static Block lep330Angle;
    public static Block lep110Ext;
    public static Block lep110x2Ext;
    public static Block lep330Ext;
    public static Block lep330Tall;
    public static Block lep500;
    public static Block lep500Angle;
    public static Block lep500Single;
    public static Block lep500SingleSide;
    public static Block lep750;
    public static Block lep750Angle;
    public static Block lep750Single;
    public static Block lep750SingleLeft;
    public static Block lep750SingleRight;
    public static Block substation110kV;
    public static Block tractionSubstation;
    public static Block tractionPort;
    public static Block feederPole;
    public static Block transitionPole;
    public static Block transitionTop;
    public static Block substationPort110kV;
    public static Block substation330kV;
    public static Block substation500kV;
    public static Block substation750kV;
    public static Block portal750;
    public static Block craneRail;
    public static Block craneController;
    public static Block craneKks10;
    public static Block portCraneController;
    public static Block lep110Dummy;

    public static void init() {
        glassBlock = new BlockGlassBlock()
            .setBlockName("glassBlock")
            .setBlockTextureName(SovietIndustryMod.MODID + ":glass_block")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(glassBlock, "glassBlock");

        slate = new BlockSlate()
            .setBlockName("slate")
            .setBlockTextureName(SovietIndustryMod.MODID + ":slate")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(slate, "slate");

        lep110Dummy = new BlockLepDummy()
            .setBlockName("lep110Dummy");
        GameRegistry.registerBlock(lep110Dummy, "lep110Dummy");

        lep110v1 = new BlockLep110v1()
            .setBlockName("lep110v1")
            .setBlockTextureName(SovietIndustryMod.MODID + ":lep110v1")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep110v1, "lep110v1");

        contactMast = new BlockContactMast()
            .setBlockName("contactMast")
            .setBlockTextureName(SovietIndustryMod.MODID + ":lep110v1")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(contactMast, "contactMast");

        flexMast = new BlockFlexMast()
            .setBlockName("flexMast")
            .setBlockTextureName(SovietIndustryMod.MODID + ":lep110v1")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(flexMast, "flexMast");

        headspanHanger = new BlockHeadspanHanger().setBlockName("headspanHanger");
        GameRegistry.registerBlock(headspanHanger, "headspanHanger");

        barrier = new BlockBarrier()
            .setBlockName("barrier")
            .setBlockTextureName("iron_block")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(barrier, "barrier");

        barrierLeft = new BlockBarrierLeft()
            .setBlockName("barrierLeft")
            .setBlockTextureName("iron_block")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(barrierLeft, "barrierLeft");

        signalMast = new BlockSignalMast()
            .setBlockName("signalMast")
            .setBlockTextureName("iron_block")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(signalMast, "signalMast");

        signalDwarf = new BlockSignalDwarf()
            .setBlockName("signalDwarf")
            .setBlockTextureName("iron_block")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(signalDwarf, "signalDwarf");

        catenaryPole = new BlockCatenaryPole()
            .setBlockName("catenaryPole")
            .setBlockTextureName(SovietIndustryMod.MODID + ":lep110v1")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(catenaryPole, "catenaryPole");

        catenaryTruss = new BlockCatenaryTruss(false)
            .setBlockName("catenaryTruss")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(catenaryTruss, "catenaryTruss");

        catenaryInsulator = new BlockCatenaryInsulator()
            .setBlockName("catenaryInsulator")
            .setBlockTextureName("iron_block")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(catenaryInsulator, "catenaryInsulator");

        catenaryTrussMiddle = new BlockCatenaryTruss(true)
            .setBlockName("catenaryTrussMiddle")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(catenaryTrussMiddle, "catenaryTrussMiddle");

        catenaryArm = new BlockCatenaryArm()
            .setBlockName("catenaryArm")
            .setBlockTextureName("iron_block")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(catenaryArm, "catenaryArm");

        catenaryTopArm = new BlockCatenaryTopArm()
            .setBlockName("catenaryTopArm")
            .setBlockTextureName("iron_block")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(catenaryTopArm, "catenaryTopArm");

        lep110Angle = new BlockLep110Angle()
            .setBlockName("lep110Angle")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep110Angle, "lep110Angle");

        lep110x2 = new BlockLep110x2()
            .setBlockName("lep110x2")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep110x2, "lep110x2");

        lep110x2Angle = new BlockLep110x2Angle()
            .setBlockName("lep110x2Angle")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep110x2Angle, "lep110x2Angle");

        lep330 = new BlockLep330()
            .setBlockName("lep330")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep330, "lep330");

        lep330Angle = new BlockLep330Angle()
            .setBlockName("lep330Angle")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep330Angle, "lep330Angle");

        lep330Tall = new BlockLep330Tall()
            .setBlockName("lep330Tall")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep330Tall, "lep330Tall");

        lep500 = new BlockLep500()
            .setBlockName("lep500")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep500, "lep500");

        lep500Angle = new BlockLep500Angle()
            .setBlockName("lep500Angle")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep500Angle, "lep500Angle");

        lep500Single = new BlockLep500Single()
            .setBlockName("lep500Single")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep500Single, "lep500Single");
        lep500SingleSide = new BlockLep500SingleSide()
            .setBlockName("lep500SingleSide")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep500SingleSide, "lep500SingleSide");

        lep750 = new BlockLep750()
            .setBlockName("lep750")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep750, "lep750");

        lep750Angle = new BlockLep750Angle()
            .setBlockName("lep750Angle")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep750Angle, "lep750Angle");

        lep750Single = new BlockLep750Single()
            .setBlockName("lep750Single")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep750Single, "lep750Single");

        lep750SingleLeft = new BlockLep750SingleLeft()
            .setBlockName("lep750SingleLeft")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep750SingleLeft, "lep750SingleLeft");
        lep750SingleRight = new BlockLep750SingleRight()
            .setBlockName("lep750SingleRight")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(lep750SingleRight, "lep750SingleRight");

        substation110kV = new BlockSubstation110kV()
            .setBlockName("substation110kV")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(substation110kV, "substation110kV");

        tractionSubstation = new BlockTractionSubstation()
            .setBlockName("tractionSubstation")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(tractionSubstation, "tractionSubstation");

        feederPole = new BlockFeederPole().setBlockName("feederPole");
        GameRegistry.registerBlock(feederPole, "feederPole");

        transitionPole = new BlockTransitionPole().setBlockName("transitionPole");
        GameRegistry.registerBlock(transitionPole, "transitionPole");

        transitionTop = new BlockTransitionTop().setBlockName("transitionTop");
        GameRegistry.registerBlock(transitionTop, "transitionTop");

        tractionPort = new BlockTractionPort()
            .setBlockName("tractionPort");
        GameRegistry.registerBlock(tractionPort, "tractionPort");

        substationPort110kV = new BlockSubstationPort110kV()
            .setBlockName("substationPort110kV");
        GameRegistry.registerBlock(substationPort110kV, "substationPort110kV");

        substation330kV = new BlockSubstation330kV()
            .setBlockName("substation330kV")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(substation330kV, "substation330kV");

        substation500kV = new BlockSubstation500kV()
            .setBlockName("substation500kV")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(substation500kV, "substation500kV");

        substation750kV = new BlockSubstation750kV()
            .setBlockName("substation750kV")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(substation750kV, "substation750kV");

        portal750 = new BlockPortal750()
            .setBlockName("portal750")
            .setCreativeTab(SovietIndustryMod.tabSoviet);
        GameRegistry.registerBlock(portal750, "portal750");

        lep110Ext = new BlockLepExtension(BlockLepExtension.TYPE_110)
            .setBlockName("lep110Ext");
        GameRegistry.registerBlock(lep110Ext, "lep110Ext");

        lep110x2Ext = new BlockLepExtension(BlockLepExtension.TYPE_110X2)
            .setBlockName("lep110x2Ext");
        GameRegistry.registerBlock(lep110x2Ext, "lep110x2Ext");

        lep330Ext = new BlockLepExtension(BlockLepExtension.TYPE_330)
            .setBlockName("lep330Ext");
        GameRegistry.registerBlock(lep330Ext, "lep330Ext");

        craneRail = new BlockCraneRail()
            .setBlockName("craneRail");
        GameRegistry.registerBlock(craneRail, "craneRail");

        craneController = new BlockCraneController()
            .setBlockName("craneController");
        GameRegistry.registerBlock(craneController, "craneController");

        craneKks10 = new BlockCraneKKS10()
            .setBlockName("craneKks10");
        GameRegistry.registerBlock(craneKks10, "craneKks10");

        portCraneController = new BlockPortCraneController()
            .setBlockName("portCraneController");
        GameRegistry.registerBlock(portCraneController, "portCraneController");
    }
}
