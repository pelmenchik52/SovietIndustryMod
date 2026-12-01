package com.sovietindustry.gui;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.tileentities.TileEntityCraneController;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.StatCollector;

/**
 * Екран контролера крана: шкала енергії, слот батареї, слот насадки, стан колії й кнопка Rescan.
 * Усе малюється кодом, окремої текстури немає.
 */
@SideOnly(Side.CLIENT)
public class GuiCraneController extends GuiContainer {

    private static final int BAR_X = 10, BAR_Y = 20, BAR_W = 18, BAR_H = 52;

    private final ContainerCraneController container;

    public GuiCraneController(InventoryPlayer playerInv, TileEntityCraneController crane) {
        super(new ContainerCraneController(playerInv, crane));
        this.container = (ContainerCraneController) inventorySlots;
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        super.initGui();
        buttonList.add(new GuiButton(ContainerCraneController.BUTTON_RESCAN, guiLeft + 36, guiTop + 56, 108, 16,
            StatCollector.translateToLocal("gui.crane.rescan")));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == ContainerCraneController.BUTTON_RESCAN) {
            // стандартний канал vanilla: на сервері викликається Container.enchantItem
            mc.playerController.sendEnchantPacket(inventorySlots.windowId, ContainerCraneController.BUTTON_RESCAN);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        int x = guiLeft, y = guiTop;
        // панель в стилі vanilla
        drawRect(x, y, x + xSize, y + ySize, 0xFF000000);
        drawRect(x + 1, y + 1, x + xSize - 1, y + ySize - 1, 0xFFC6C6C6);
        drawRect(x + 1, y + 1, x + xSize - 1, y + 2, 0xFFFFFFFF);
        drawRect(x + 1, y + 1, x + 2, y + ySize - 1, 0xFFFFFFFF);
        drawRect(x + 1, y + ySize - 2, x + xSize - 1, y + ySize - 1, 0xFF555555);
        drawRect(x + xSize - 2, y + 1, x + xSize - 1, y + ySize - 1, 0xFF555555);

        // слот батареї, слот насадки й слоти гравця
        slotBackground(x + 152 - 1, y + 17 - 1);
        slotBackground(x + 152 - 1, y + 37 - 1);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) slotBackground(x + 8 + col * 18 - 1, y + 84 + row * 18 - 1);
        }
        for (int col = 0; col < 9; col++) slotBackground(x + 8 + col * 18 - 1, y + 142 - 1);

        // шкала енергії
        int bx = x + BAR_X, by = y + BAR_Y;
        drawRect(bx - 1, by - 1, bx + BAR_W + 1, by + BAR_H + 1, 0xFF000000);
        drawRect(bx, by, bx + BAR_W, by + BAR_H, 0xFF2A1A12);
        long power = container.getShownPower();
        int fill = (int) Math.round(BAR_H * (double) power / TileEntityCraneController.MAX_POWER);
        if (fill > 0) {
            drawGradientRect(bx, by + BAR_H - fill, bx + BAR_W, by + BAR_H, 0xFFFFD21F, 0xFFD35400);
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        TileEntityCraneController crane = container.getCrane();
        long power = container.getShownPower();
        long perSecond = TileEntityCraneController.POWER_PER_AXIS_TICK * 20L;

        fontRendererObj.drawString(StatCollector.translateToLocal("gui.crane.controller"), 8, 6, 0x404040);
        // праворуч від шкали: x 36..148, щоб не заходити на слот батареї (x 152..168, y 17..35)
        fontRendererObj.drawString(StatCollector.translateToLocal("gui.crane.energy"), 36, 18, 0x404040);
        fontRendererObj.drawString(String.format("%.1f / %d kHE", power / 1000.0D, TileEntityCraneController.MAX_POWER / 1000L), 36, 28, 0x202020);
        fontRendererObj.drawString(StatCollector.translateToLocalFormatted("gui.crane.cost", String.format("%,d", perSecond)), 36, 38, 0x606060);
        String attKey = crane.attachment == TileEntityCraneController.ATT_BUCKET ? "gui.portcrane.att.bucket"
            : (crane.attachment == TileEntityCraneController.ATT_CLAW ? "gui.portcrane.att.claw" : "gui.portcrane.att.winch");
        String track = StatCollector.translateToLocal(crane.assembled ? "gui.crane.trackOk" : "gui.crane.trackNo");
        fontRendererObj.drawString(track + " | " + StatCollector.translateToLocal(attKey), 36, 48, crane.assembled ? 0x1E7A1E : 0xA01E1E);
        fontRendererObj.drawString(StatCollector.translateToLocal("gui.crane.battery"), 134, 6, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, 73, 0x404040);

        // підказка над шкалою
        int mx = mouseX - guiLeft, my = mouseY - guiTop;
        if (mx >= BAR_X && mx < BAR_X + BAR_W && my >= BAR_Y && my < BAR_Y + BAR_H) {
            List<String> tip = new ArrayList<String>();
            tip.add(String.format("%,d / %,d HE", power, TileEntityCraneController.MAX_POWER));
            drawHoveringText(tip, mx, my, fontRendererObj);
        }
        if (mx >= 151 && mx < 169 && my >= 36 && my < 54 && crane.getStackInSlot(1) == null) {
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
