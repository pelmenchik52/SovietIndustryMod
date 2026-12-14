package com.sovietindustry.gui;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.tileentities.TileEntityPortCrane;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.StatCollector;

/** Port crane screen. */
@SideOnly(Side.CLIENT)
public class GuiPortCrane extends GuiContainer {
    private static final int BAR_X = 10, BAR_Y = 20, BAR_W = 18, BAR_H = 52;

    private final ContainerPortCrane container;

    public GuiPortCrane(InventoryPlayer playerInv, TileEntityPortCrane crane) {
        super(new ContainerPortCrane(playerInv, crane));
        this.container = (ContainerPortCrane) inventorySlots;
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        super.initGui();
        buttonList.add(new GuiButton(ContainerPortCrane.BUTTON_RESCAN, guiLeft + 36, guiTop + 56, 108, 16,
            StatCollector.translateToLocal("gui.crane.rescan")));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == ContainerPortCrane.BUTTON_RESCAN) {
            mc.playerController.sendEnchantPacket(inventorySlots.windowId, ContainerPortCrane.BUTTON_RESCAN);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        int x = guiLeft, y = guiTop;
        drawRect(x, y, x + xSize, y + ySize, 0xFF000000);
        drawRect(x + 1, y + 1, x + xSize - 1, y + ySize - 1, 0xFFC6C6C6);
        drawRect(x + 1, y + 1, x + xSize - 1, y + 2, 0xFFFFFFFF);
        drawRect(x + 1, y + 1, x + 2, y + ySize - 1, 0xFFFFFFFF);
        drawRect(x + 1, y + ySize - 2, x + xSize - 1, y + ySize - 1, 0xFF555555);
        drawRect(x + xSize - 2, y + 1, x + xSize - 1, y + ySize - 1, 0xFF555555);

        slotBackground(x + 152 - 1, y + 17 - 1);
        slotBackground(x + 152 - 1, y + 37 - 1);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) slotBackground(x + 8 + col * 18 - 1, y + 84 + row * 18 - 1);
        }
        for (int col = 0; col < 9; col++) slotBackground(x + 8 + col * 18 - 1, y + 142 - 1);

        int bx = x + BAR_X, by = y + BAR_Y;
        drawRect(bx - 1, by - 1, bx + BAR_W + 1, by + BAR_H + 1, 0xFF000000);
        drawRect(bx, by, bx + BAR_W, by + BAR_H, 0xFF2A1A12);
        long power = container.getShownPower();
        int fill = (int) Math.round(BAR_H * (double) power / TileEntityPortCrane.MAX_POWER);
        if (fill > 0) {
            drawGradientRect(bx, by + BAR_H - fill, bx + BAR_W, by + BAR_H, 0xFFFFD21F, 0xFFD35400);
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        TileEntityPortCrane crane = container.getCrane();
        long power = container.getShownPower();
        long perSecond = TileEntityPortCrane.POWER_PER_AXIS_TICK * 20L;

        fontRendererObj.drawString(StatCollector.translateToLocal("gui.portcrane.controller"), 8, 6, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal("gui.crane.energy"), 36, 17, 0x404040);
        fontRendererObj.drawString(String.format(java.util.Locale.ROOT, "%.1f / %d kHE", power / 1000.0D, TileEntityPortCrane.MAX_POWER / 1000L), 36, 26, 0x202020);
        fontRendererObj.drawString(StatCollector.translateToLocalFormatted("gui.crane.cost", String.format(java.util.Locale.ROOT, "%,d", perSecond)), 36, 36, 0x606060);

        String attKey = crane.attachment == TileEntityPortCrane.ATT_BUCKET ? "gui.portcrane.att.bucket"
            : (crane.attachment == TileEntityPortCrane.ATT_CLAW ? "gui.portcrane.att.claw" : "gui.portcrane.att.winch");
        String track = StatCollector.translateToLocal(crane.assembled ? "gui.crane.trackOk" : "gui.crane.trackNo");
        fontRendererObj.drawString(track + " | " + StatCollector.translateToLocal(attKey), 36, 46, crane.assembled ? 0x1E7A1E : 0xA01E1E);

        String batLabel = StatCollector.translateToLocal("gui.crane.battery");
        fontRendererObj.drawString(batLabel, xSize - 8 - fontRendererObj.getStringWidth(batLabel), 6, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, 73, 0x404040);

        int mx = mouseX - guiLeft, my = mouseY - guiTop;
        if (mx >= BAR_X && mx < BAR_X + BAR_W && my >= BAR_Y && my < BAR_Y + BAR_H) {
            List<String> tip = new ArrayList<String>();
            tip.add(String.format(java.util.Locale.ROOT, "%,d / %,d HE", power, TileEntityPortCrane.MAX_POWER));
            drawHoveringText(tip, mx, my, fontRendererObj);
        }
        if (mx >= 151 && mx < 169 && my >= 36 && my < 54 && container.getCrane().getStackInSlot(1) == null) {
            List<String> tip = new ArrayList<String>();
            tip.add(StatCollector.translateToLocal("gui.portcrane.slotAttachment"));
            drawHoveringText(tip, mx, my, fontRendererObj);
        }
    }

    private void slotBackground(int x, int y) {
        drawRect(x, y, x + 18, y + 18, 0xFF8B8B8B);
        drawRect(x, y, x + 17, y + 1, 0xFF373737);
        drawRect(x, y, x + 1, y + 17, 0xFF373737);
        drawRect(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        drawRect(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
    }
}
