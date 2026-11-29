package com.sovietindustry.cargo;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

/**
 * Приймач вантажу, який кран може завантажувати зверху: вагонетка, вагон, баржа тощо. Кран нічого не знає про
 * конкретні моди: він питає CargoRegistry. Підтримку нового мода додають окремою реалізацією цього інтерфейсу.
 */
public interface ICargoTarget {

    /** Чи вміє ця реалізація класти вантаж у цю сутність. */
    boolean canHandle(Entity entity);

    /** Чи влізуть усі ці стеки разом. Нічого не змінює. */
    boolean canAccept(Entity entity, List<ItemStack> stacks);

    /**
     * Кладе стек у сутність. Повертає те, що не влізло (null, якщо влізло все). Вхідний стек не змінюється.
     */
    ItemStack insert(Entity entity, ItemStack stack);
}
