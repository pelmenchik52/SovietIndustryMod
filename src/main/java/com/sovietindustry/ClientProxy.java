package com.sovietindustry;

import com.sovietindustry.render.LepWireRenderer;
import com.sovietindustry.tileentities.TileEntityLepPylon;
import net.minecraft.tileentity.TileEntity;
import com.sovietindustry.render.RenderSubstation110kV;
import com.sovietindustry.render.RenderSubstation330kV;
import com.sovietindustry.render.RenderSubstation500kV;
import com.sovietindustry.render.RenderSubstation750kV;
import com.sovietindustry.render.RenderPortal750;
import com.sovietindustry.render.RenderCraneController;
import com.sovietindustry.render.RenderCraneKKS10;
import com.sovietindustry.tileentities.TileEntityCraneController;
import com.sovietindustry.tileentities.TileEntityCraneKKS10;
import com.sovietindustry.tileentities.TileEntityPortal750;
import com.sovietindustry.tileentities.TileEntitySubstation330kV;
import com.sovietindustry.tileentities.TileEntitySubstation500kV;
import com.sovietindustry.tileentities.TileEntitySubstation750kV;
import com.sovietindustry.tileentities.TileEntitySubstation110kV;
import com.sovietindustry.tileentities.TileEntitySubstationPort110kV;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import com.sovietindustry.blocks.ModBlocks;
import com.sovietindustry.render.ItemRenderLepPylon;
import net.minecraft.item.Item;
import net.minecraftforge.client.MinecraftForgeClient;
import com.sovietindustry.render.RenderLep110Angle;
import com.sovietindustry.render.RenderLep110v1;
import com.sovietindustry.tileentities.TileEntityLep110Angle;
import com.sovietindustry.tileentities.TileEntityLep110v1;
import com.sovietindustry.tileentities.TileEntityLep110x2;
import com.sovietindustry.tileentities.TileEntityLep110x2Angle;
import com.sovietindustry.render.RenderLep110x2;
import com.sovietindustry.render.RenderLep330;
import com.sovietindustry.render.RenderLep500;
import com.sovietindustry.render.RenderLep750;
import com.sovietindustry.tileentities.TileEntityLep330;
import com.sovietindustry.tileentities.TileEntityLep330Angle;
import com.sovietindustry.tileentities.TileEntityLep330Tall;
import com.sovietindustry.tileentities.TileEntityLep500;
import com.sovietindustry.tileentities.TileEntityLep500Angle;
import com.sovietindustry.tileentities.TileEntityLep500Single;
import com.sovietindustry.tileentities.TileEntityLep500SingleSide;
import com.sovietindustry.tileentities.TileEntityLep750;
import com.sovietindustry.tileentities.TileEntityLep750Angle;
import com.sovietindustry.tileentities.TileEntityLep750Single;
import com.sovietindustry.tileentities.TileEntityLep750SingleLeft;
import com.sovietindustry.tileentities.TileEntityLep750SingleRight;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client-only registration of renderers and screens. */
@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {
    @Override
    public void openCraneRemote(net.minecraft.item.ItemStack remote) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (!com.sovietindustry.items.ItemCraneRemote.isBound(remote)) {
            mc.thePlayer.addChatMessage(new net.minecraft.util.ChatComponentText(
                net.minecraft.util.EnumChatFormatting.YELLOW + net.minecraft.util.StatCollector.translateToLocal("gui.crane.unbound")));
            return;
        }
        net.minecraft.nbt.NBTTagCompound tag = remote.getTagCompound();
        if (tag.getInteger("cdim") != mc.theWorld.provider.dimensionId) {
            mc.thePlayer.addChatMessage(new net.minecraft.util.ChatComponentText(
                net.minecraft.util.EnumChatFormatting.RED + net.minecraft.util.StatCollector.translateToLocal("gui.crane.otherDim")));
            return;
        }
        mc.displayGuiScreen(new com.sovietindustry.gui.GuiCraneRemote(tag.getInteger("cx"), tag.getInteger("cy"), tag.getInteger("cz")));
    }

    @Override
    public void registerRenderers() {
        super.registerRenderers();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new com.sovietindustry.render.LepPlacementGhost());
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityContactMast.class,
            new com.sovietindustry.render.RenderContactMast());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.contactMast),
            new com.sovietindustry.render.ItemRenderContactMast());
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityHeadspanHanger.class,
            new com.sovietindustry.render.RenderHeadspanHanger());
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityFlexMast.class,
            new com.sovietindustry.render.RenderFlexMast());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.flexMast),
            new com.sovietindustry.render.ItemRenderFlexMast());
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityBarrier.class,
            new com.sovietindustry.render.RenderBarrier());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.barrier),
            new com.sovietindustry.render.ItemRenderBarrier(false));
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityBarrierLeft.class,
            new com.sovietindustry.render.RenderBarrier());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.barrierLeft),
            new com.sovietindustry.render.ItemRenderBarrier(true));
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntitySignal.class,
            new com.sovietindustry.render.RenderSignal());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.signalMast),
            new com.sovietindustry.render.ItemRenderSignal(false));
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntitySignalDwarf.class,
            new com.sovietindustry.render.RenderSignal());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.signalDwarf),
            new com.sovietindustry.render.ItemRenderSignal(true));
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityCatenaryPole.class,
            new com.sovietindustry.render.RenderCatenaryPole());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.catenaryPole),
            new com.sovietindustry.render.ItemRenderCatenaryPole());
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityCatenaryInsulator.class,
            new com.sovietindustry.render.RenderCatenaryInsulator());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.catenaryInsulator),
            new com.sovietindustry.render.ItemRenderCatenaryInsulator());
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityCatenaryArm.class,
            new com.sovietindustry.render.RenderCatenaryArm());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.catenaryArm),
            new com.sovietindustry.render.ItemRenderCatenaryArm());
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityCatenaryTopArm.class,
            new com.sovietindustry.render.RenderCatenaryTopArm());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.catenaryTopArm),
            new com.sovietindustry.render.ItemRenderCatenaryTopArm());
        com.sovietindustry.blocks.BlockCatenaryTruss.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(
            new com.sovietindustry.render.RenderCatenaryTruss(com.sovietindustry.blocks.BlockCatenaryTruss.renderId));
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep110v1.class, new RenderLep110v1());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep110Angle.class, new RenderLep110Angle());
        RenderLep110x2 x2Renderer = new RenderLep110x2();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep110x2.class, x2Renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep110x2Angle.class, x2Renderer);
        RenderLep330 l330Renderer = new RenderLep330();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep330.class, l330Renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep330Angle.class, l330Renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep330Tall.class, l330Renderer);
        RenderLep500 l500Renderer = new RenderLep500();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep500.class, l500Renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep500Angle.class, l500Renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep500Single.class, l500Renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep500SingleSide.class, l500Renderer);
        RenderLep750 l750Renderer = new RenderLep750();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep750.class, l750Renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep750Angle.class, l750Renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep750Single.class, l750Renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep750SingleLeft.class, l750Renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLep750SingleRight.class, l750Renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntitySubstation110kV.class, new RenderSubstation110kV());
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityTractionSubstation.class,
            new com.sovietindustry.render.RenderTractionSubstation());
        TileEntitySpecialRenderer tractionWires = new TileEntitySpecialRenderer() {
            @Override
            public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
                LepWireRenderer.render((TileEntityLepPylon) te, x, y, z);
            }
        };
        ClientRegistry.bindTileEntitySpecialRenderer(
            com.sovietindustry.tileentities.TileEntityTractionInput.class, tractionWires);
        ClientRegistry.bindTileEntitySpecialRenderer(
            com.sovietindustry.tileentities.TileEntityTractionOutput.class, tractionWires);
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.tractionSubstation),
            new com.sovietindustry.render.ItemRenderTractionSubstation());
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityFeederPole.class,
            new com.sovietindustry.render.RenderFeederPole());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.feederPole),
            new com.sovietindustry.render.ItemRenderFeederPole());
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityTransitionPole.class,
            new com.sovietindustry.render.RenderTransitionPole());
        ClientRegistry.bindTileEntitySpecialRenderer(
            com.sovietindustry.tileentities.TileEntityTransitionTop.class, tractionWires);
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.transitionPole),
            new com.sovietindustry.render.ItemRenderTransitionPole());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntitySubstation330kV.class, new RenderSubstation330kV());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntitySubstation750kV.class, new RenderSubstation750kV());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityPortal750.class, new RenderPortal750());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityCraneController.class, new RenderCraneController());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityCraneKKS10.class, new RenderCraneKKS10());
        com.sovietindustry.render.CranePlacementGhost.register();
        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityPortCrane.class,
            new com.sovietindustry.render.RenderPortCrane());
        RenderingRegistry.registerEntityRenderingHandler(com.sovietindustry.entity.EntityPortCraneSeat.class,
            new com.sovietindustry.render.RenderPortCraneSeat());
        com.sovietindustry.client.PortCraneClient portCraneClient = new com.sovietindustry.client.PortCraneClient();
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(portCraneClient);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(portCraneClient);
        RenderingRegistry.registerEntityRenderingHandler(com.sovietindustry.entity.EntityGantryCabSeat.class,
            new com.sovietindustry.render.RenderPortCraneSeat());
        com.sovietindustry.client.GantryCabClient gantryCabClient = new com.sovietindustry.client.GantryCabClient();
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(gantryCabClient);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(gantryCabClient);
        com.sovietindustry.crane.TowerCraneSetup.clientInit();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntitySubstation500kV.class, new RenderSubstation500kV());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntitySubstationPort110kV.class, new TileEntitySpecialRenderer() {
            @Override
            public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
                LepWireRenderer.render((TileEntityLepPylon) te, x, y, z);
            }
        });

        ClientRegistry.bindTileEntitySpecialRenderer(com.sovietindustry.tileentities.TileEntityLepExtension.class,
            new com.sovietindustry.render.RenderLepExtension());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.lep110Ext),
            new com.sovietindustry.render.ItemRenderLepExtension(0));
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.lep110x2Ext),
            new com.sovietindustry.render.ItemRenderLepExtension(1));
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.lep330Ext),
            new com.sovietindustry.render.ItemRenderLepExtension(2));
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep110v1),
            new ItemRenderLepPylon(false)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep110Angle),
            new ItemRenderLepPylon(true)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep110x2),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_X2)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep110x2Angle),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_X2_ANGLE)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep330),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_330)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep330Angle),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_330_ANGLE)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep330Tall),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_330_TALL)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep500),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_500)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep500Angle),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_500_ANGLE)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep500Single),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_500_SINGLE)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep500SingleSide),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_500_SINGLE_SIDE)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep750),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_750)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep750Angle),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_750_ANGLE)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep750Single),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_750_SINGLE)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep750SingleLeft),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_750_SINGLE_LEFT)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.lep750SingleRight),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_750_SINGLE_RIGHT)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.substation110kV),
            new ItemRenderLepPylon(false, true)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.substation330kV),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_SUBSTATION_330)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.substation750kV),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_SUBSTATION_750)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.substation500kV),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_SUBSTATION_500)
        );
        MinecraftForgeClient.registerItemRenderer(
            Item.getItemFromBlock(ModBlocks.portal750),
            new ItemRenderLepPylon(ItemRenderLepPylon.KIND_PORTAL_750)
        );
    }
}
