package com.sovietindustry;

import com.sovietindustry.tileentities.TileEntitySubstation110kV;
import com.sovietindustry.tileentities.TileEntitySubstationPort110kV;
import com.sovietindustry.tileentities.TileEntitySubstation330kV;
import com.sovietindustry.tileentities.TileEntitySubstation500kV;
import com.sovietindustry.tileentities.TileEntitySubstation750kV;
import com.sovietindustry.tileentities.TileEntityPortal750;
import com.sovietindustry.tileentities.TileEntityCraneController;
import com.sovietindustry.tileentities.TileEntityCraneKKS10;
import com.sovietindustry.tileentities.TileEntityPortCrane;
import com.sovietindustry.tileentities.TileEntityLep110Angle;
import com.sovietindustry.tileentities.TileEntityLep110v1;
import com.sovietindustry.tileentities.TileEntityLepDummy;
import cpw.mods.fml.common.registry.GameRegistry;
import com.sovietindustry.tileentities.TileEntityLep110x2;
import com.sovietindustry.tileentities.TileEntityLep110x2Angle;
import com.sovietindustry.tileentities.TileEntityLep330;
import com.sovietindustry.tileentities.TileEntityLep330Angle;
import com.sovietindustry.tileentities.TileEntityLep330Tall;
import com.sovietindustry.tileentities.TileEntityLep500;
import com.sovietindustry.tileentities.TileEntityLep500Angle;
import com.sovietindustry.tileentities.TileEntityLep750;
import com.sovietindustry.tileentities.TileEntityLep500Single;
import com.sovietindustry.tileentities.TileEntityLep500SingleSide;
import com.sovietindustry.tileentities.TileEntityLep750Angle;
import com.sovietindustry.tileentities.TileEntityLep750Single;
import com.sovietindustry.tileentities.TileEntityLep750SingleLeft;
import com.sovietindustry.tileentities.TileEntityLep750SingleRight;

/** Registration shared by the client and the dedicated server. */
public class CommonProxy {
    public void registerTileEntities() {
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntitySignal.class, "SovietSignalMast");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntitySignalDwarf.class, "SovietSignalDwarf");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityBarrier.class, "SovietBarrier");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityContactMast.class, "SovietContactMast");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityFlexMast.class, "SovietFlexMast");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityHeadspanHanger.class,
            "SovietHeadspanHanger");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityBarrierLeft.class, "SovietBarrierLeft");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityCatenaryPole.class, "SovietCatenaryPole");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityCatenaryInsulator.class, "SovietCatenaryInsulator");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityCatenaryArm.class, "SovietCatenaryArm");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityCatenaryTopArm.class, "SovietCatenaryTopArm");
        GameRegistry.registerTileEntity(TileEntityLep110v1.class, "SovietLep110v1");
        GameRegistry.registerTileEntity(TileEntityLep110Angle.class, "SovietLep110Angle");
        GameRegistry.registerTileEntity(TileEntityLepDummy.class, "SovietLepDummy");
        GameRegistry.registerTileEntity(TileEntitySubstation110kV.class, "TileEntitySubstation110kV");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityTractionSubstation.class,
            "TileEntityTractionSubstation");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityTractionInput.class,
            "TileEntityTractionInput");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityTractionOutput.class,
            "TileEntityTractionOutput");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityFeederPole.class,
            "TileEntityFeederPole");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityTransitionPole.class,
            "TileEntityTransitionPole");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityTransitionTop.class,
            "TileEntityTransitionTop");
        GameRegistry.registerTileEntity(TileEntitySubstationPort110kV.class, "TileEntitySubstationPort110kV");
        GameRegistry.registerTileEntity(TileEntitySubstation330kV.class, "TileEntitySubstation330kV");
        GameRegistry.registerTileEntity(TileEntitySubstation750kV.class, "TileEntitySubstation750kV");
        GameRegistry.registerTileEntity(TileEntityPortal750.class, "SovietPortal750");
        GameRegistry.registerTileEntity(TileEntitySubstation500kV.class, "TileEntitySubstation500kV");
        GameRegistry.registerTileEntity(TileEntityLep110x2.class, "SovietLep110x2");
        GameRegistry.registerTileEntity(TileEntityLep110x2Angle.class, "SovietLep110x2Angle");
        GameRegistry.registerTileEntity(TileEntityLep330.class, "SovietLep330");
        GameRegistry.registerTileEntity(TileEntityLep330Angle.class, "SovietLep330Angle");
        GameRegistry.registerTileEntity(com.sovietindustry.tileentities.TileEntityLepExtension.class, "SovietLepExtension");
        GameRegistry.registerTileEntity(TileEntityLep330Tall.class, "SovietLep330Tall");
        GameRegistry.registerTileEntity(TileEntityLep500.class, "SovietLep500");
        GameRegistry.registerTileEntity(TileEntityLep500Angle.class, "SovietLep500Angle");
        GameRegistry.registerTileEntity(TileEntityLep750.class, "SovietLep750");
        GameRegistry.registerTileEntity(TileEntityLep750Angle.class, "SovietLep750Angle");
        GameRegistry.registerTileEntity(TileEntityLep500Single.class, "SovietLep500Single");
        GameRegistry.registerTileEntity(TileEntityLep500SingleSide.class, "SovietLep500SingleSide");
        GameRegistry.registerTileEntity(TileEntityLep750Single.class, "SovietLep750Single");
        GameRegistry.registerTileEntity(TileEntityLep750SingleLeft.class, "SovietLep750SingleLeft");
        GameRegistry.registerTileEntity(TileEntityLep750SingleRight.class, "SovietLep750SingleRight");
        GameRegistry.registerTileEntity(TileEntityCraneController.class, "SovietCraneController");
        GameRegistry.registerTileEntity(TileEntityCraneKKS10.class, "SovietCraneKKS10");
        GameRegistry.registerTileEntity(TileEntityPortCrane.class, "SovietPortCrane");
    }

    public void registerRenderers() {}

    public void openCraneRemote(net.minecraft.item.ItemStack remote) {}
}
