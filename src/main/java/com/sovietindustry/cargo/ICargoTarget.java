package com.sovietindustry.cargo;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

/** Place a crane can load cargo into. */
public interface ICargoTarget {
    boolean canHandle(Entity entity);

    boolean canAccept(Entity entity, List<ItemStack> stacks);

    ItemStack insert(Entity entity, ItemStack stack);
}
