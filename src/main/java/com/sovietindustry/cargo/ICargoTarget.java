package com.sovietindustry.cargo;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

/**
 * Приймач вантажу, який кран може завантажувати зверху: вагонетка, вагон, баржа тощо. Кран нічого не знає про
 * конкретні моди: він питає CargoRegistry. Підтримку нового мода додають окремою реалізацією цього інтерфейсу.
 */
public interface ICargoTarget {

    /** Чи вміє ця реалізація класти вантаж у цю сутність. */
    boolean canHandle(Entity entity);

    /**
     * Кладе стек у сутність. Повертає те, що не влізло (null, якщо влізло все). Вхідний стек не змінюється.
     */
    ItemStack insert(Entity entity, ItemStack stack);
}
