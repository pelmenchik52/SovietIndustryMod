package com.sovietindustry.gui;

import com.sovietindustry.tileentities.TileEntityCraneController;

import cpw.mods.fml.common.network.IGuiHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Єдиний обробник GUI мода: сервер створює контейнер, клієнт додатково екран. */
public class GuiHandler implements IGuiHandler {

    public static final int CRANE_CONTROLLER = 0;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (id == CRANE_CONTROLLER && te instanceof TileEntityCraneController) {
            return new ContainerCraneController(player.inventory, (TileEntityCraneController) te);
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (id == CRANE_CONTROLLER && te instanceof TileEntityCraneController) {
            return new GuiCraneController(player.inventory, (TileEntityCraneController) te);
        }
        return null;
    }
}
