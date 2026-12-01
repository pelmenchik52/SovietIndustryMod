package com.sovietindustry.gui;

import com.sovietindustry.tileentities.TileEntityCraneController;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/**
 * Контейнер контролера крана: слот батареї, слот насадки, інвентар гравця й синхронізація енергії з клієнтом.
 * Енергію (до 1 000 000, це 20 біт) пакети вікна передають лише по 16 біт, тому вона йде двома половинами.
 * Кнопка Rescan приходить стандартним шляхом vanilla (enchantItem), окремий пакет не потрібен.
 */
public class ContainerCraneController extends Container {

    public static final int BUTTON_RESCAN = 0;

    private static final int PROP_LO = 0, PROP_HI = 1;

    private final TileEntityCraneController crane;
    /** Енергія, яку бачить клієнт (оновлюється пакетами вікна). */
    private long shownPower = 0L;
    private int lastLo = -1, lastHi = -1;

    public ContainerCraneController(InventoryPlayer playerInv, final TileEntityCraneController crane) {
        this.crane = crane;
        addSlotToContainer(new Slot(crane, 0, 152, 17) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return crane.isItemValidForSlot(0, stack);
            }
        });
        // Слот 1: насадка (ківш або клешня), її не можна забрати, поки кран щось тримає
        addSlotToContainer(new Slot(crane, 1, 152, 37) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return crane.isItemValidForSlot(1, stack);
            }

            @Override
            public boolean canTakeStack(EntityPlayer player) {
                return !crane.carrying;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(playerInv, col, 8 + col * 18, 142));
        }
    }

    public long getShownPower() {
        return shownPower;
    }

    public TileEntityCraneController getCrane() {
        return crane;
    }

    @Override
    public void addCraftingToCrafters(ICrafting crafter) {
        super.addCraftingToCrafters(crafter);
        long p = crane.getPower();
        crafter.sendProgressBarUpdate(this, PROP_LO, (int) (p & 0xFFFFL));
        crafter.sendProgressBarUpdate(this, PROP_HI, (int) ((p >> 16) & 0xFFFFL));
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        long p = crane.getPower();
        int lo = (int) (p & 0xFFFFL);
        int hi = (int) ((p >> 16) & 0xFFFFL);
        for (Object o : crafters) {
            ICrafting c = (ICrafting) o;
            if (lo != lastLo) c.sendProgressBarUpdate(this, PROP_LO, lo);
            if (hi != lastHi) c.sendProgressBarUpdate(this, PROP_HI, hi);
        }
        lastLo = lo;
        lastHi = hi;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void updateProgressBar(int id, int value) {
        if (id == PROP_LO) {
            shownPower = (shownPower & ~0xFFFFL) | (value & 0xFFFFL);
        } else if (id == PROP_HI) {
            shownPower = (shownPower & 0xFFFFL) | ((value & 0xFFFFL) << 16);
        }
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int id) {
        if (id == BUTTON_RESCAN) {
            crane.rescan(player);
            return true;
        }
        return false;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return crane.isUseableByPlayer(player);
    }

    /** Shift+клік: батарея з слота в інвентар і назад; решта між основним інвентарем і хотбаром. */
    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack result = null;
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot != null && slot.getHasStack()) {
            ItemStack stack = slot.getStack();
            result = stack.copy();
            if (index == 0 || index == 1) {
                if (!slot.canTakeStack(player)) return null;
                if (!mergeItemStack(stack, 2, 38, true)) return null;
            } else if (crane.isItemValidForSlot(0, stack)) {
                if (!mergeItemStack(stack, 0, 1, false)) return null;
            } else if (crane.isItemValidForSlot(1, stack)) {
                if (!mergeItemStack(stack, 1, 2, false)) return null;
            } else if (index < 29) {
                if (!mergeItemStack(stack, 29, 38, false)) return null;
            } else if (!mergeItemStack(stack, 2, 29, false)) {
                return null;
            }
            if (stack.stackSize == 0) slot.putStack(null); else slot.onSlotChanged();
            if (stack.stackSize == result.stackSize) return null;
            slot.onPickupFromSlot(player, stack);
        }
        return result;
    }
}
