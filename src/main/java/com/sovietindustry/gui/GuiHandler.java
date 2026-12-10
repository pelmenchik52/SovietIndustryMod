package com.sovietindustry.gui;

import com.sovietindustry.tileentities.TileEntityCraneController;
import com.sovietindustry.tileentities.TileEntityPortCrane;

import cpw.mods.fml.common.network.IGuiHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Opens containers and screens by GUI id. */
public class GuiHandler implements IGuiHandler {
    public static final int CRANE_CONTROLLER = 0;
    public static final int PORT_CRANE = 1;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (id == CRANE_CONTROLLER && te instanceof TileEntityCraneController) {
            return new ContainerCraneController(player.inventory, (TileEntityCraneController) te);
        }
        if (id == PORT_CRANE && te instanceof TileEntityPortCrane) {
            return new ContainerPortCrane(player.inventory, (TileEntityPortCrane) te);
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (id == CRANE_CONTROLLER && te instanceof TileEntityCraneController) {
            return new GuiCraneController(player.inventory, (TileEntityCraneController) te);
        }
        if (id == PORT_CRANE && te instanceof TileEntityPortCrane) {
            return new GuiPortCrane(player.inventory, (TileEntityPortCrane) te);
        }
        return null;
    }
}
