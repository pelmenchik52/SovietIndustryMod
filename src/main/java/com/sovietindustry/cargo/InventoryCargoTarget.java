package com.sovietindustry.cargo;

import net.minecraft.entity.Entity;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

/**
 * Універсальна реалізація: будь-яка сутність з IInventory. Сюди потрапляють ванільні вагонетки зі скринею й лійкою
 * та будь-які вагони інших модів, що реалізують IInventory.
 */
public class InventoryCargoTarget implements ICargoTarget {

    @Override
    public boolean canHandle(Entity entity) {
        return entity instanceof IInventory;
    }

    @Override
    public ItemStack insert(Entity entity, ItemStack stack) {
        IInventory inv = (IInventory) entity;
        ItemStack rest = stack.copy();
        int limit = Math.min(inv.getInventoryStackLimit(), rest.getMaxStackSize());
        int size = inv.getSizeInventory();

        // спочатку докладаємо до стеків того самого предмета
        for (int i = 0; i < size && rest.stackSize > 0; i++) {
            ItemStack cur = inv.getStackInSlot(i);
            if (cur == null || !cur.isItemEqual(rest) || !ItemStack.areItemStackTagsEqual(cur, rest)) continue;
            if (!inv.isItemValidForSlot(i, rest)) continue;
            int room = Math.min(limit, cur.getMaxStackSize()) - cur.stackSize;
            if (room <= 0) continue;
            int move = Math.min(room, rest.stackSize);
            cur.stackSize += move;
            rest.stackSize -= move;
        }
        // потім у порожні слоти
        for (int i = 0; i < size && rest.stackSize > 0; i++) {
            if (inv.getStackInSlot(i) != null || !inv.isItemValidForSlot(i, rest)) continue;
            ItemStack put = rest.copy();
            put.stackSize = Math.min(limit, rest.stackSize);
            inv.setInventorySlotContents(i, put);
            rest.stackSize -= put.stackSize;
        }
        inv.markDirty();
        return rest.stackSize <= 0 ? null : rest;
    }
}
