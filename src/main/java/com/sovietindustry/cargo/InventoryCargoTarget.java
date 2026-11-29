package com.sovietindustry.cargo;

import java.util.List;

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
    public boolean canAccept(Entity entity, List<ItemStack> stacks) {
        IInventory inv = (IInventory) entity;
        // репетиція на копіях слотів: так перевіряємо, що влізе все, нічого не змінюючи
        ItemStack[] sim = new ItemStack[inv.getSizeInventory()];
        for (int i = 0; i < sim.length; i++) {
            ItemStack st = inv.getStackInSlot(i);
            sim[i] = st == null ? null : st.copy();
        }
        for (ItemStack st : stacks) {
            if (merge(inv, sim, st.copy()) != null) return false;
        }
        return true;
    }

    @Override
    public ItemStack insert(Entity entity, ItemStack stack) {
        IInventory inv = (IInventory) entity;
        ItemStack rest = merge(inv, null, stack.copy());
        inv.markDirty();
        return rest;
    }

    /** sim == null: працюємо з живим інвентарем, інакше з копією його слотів. Повертає залишок або null. */
    private static ItemStack merge(IInventory inv, ItemStack[] sim, ItemStack rest) {
        int limit = Math.min(inv.getInventoryStackLimit(), rest.getMaxStackSize());
        int size = inv.getSizeInventory();

        for (int i = 0; i < size && rest.stackSize > 0; i++) {
            ItemStack cur = sim != null ? sim[i] : inv.getStackInSlot(i);
            if (cur == null || !cur.isItemEqual(rest) || !ItemStack.areItemStackTagsEqual(cur, rest)) continue;
            if (!inv.isItemValidForSlot(i, rest)) continue;
            int room = Math.min(limit, cur.getMaxStackSize()) - cur.stackSize;
            if (room <= 0) continue;
            int move = Math.min(room, rest.stackSize);
            cur.stackSize += move;
            rest.stackSize -= move;
        }
        for (int i = 0; i < size && rest.stackSize > 0; i++) {
            ItemStack cur = sim != null ? sim[i] : inv.getStackInSlot(i);
            if (cur != null || !inv.isItemValidForSlot(i, rest)) continue;
            ItemStack put = rest.copy();
            put.stackSize = Math.min(limit, rest.stackSize);
            if (sim != null) sim[i] = put; else inv.setInventorySlotContents(i, put);
            rest.stackSize -= put.stackSize;
        }
        return rest.stackSize <= 0 ? null : rest;
    }
}
