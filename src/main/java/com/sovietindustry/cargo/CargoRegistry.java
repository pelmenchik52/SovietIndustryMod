package com.sovietindustry.cargo;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

/**
 * Реєстр приймачів вантажу. Пізніше зареєстрований має вищий пріоритет, тож адаптер конкретного мода
 * (наприклад, Immersive Railroading) перекриває універсальний InventoryCargoTarget.
 */
public final class CargoRegistry {

    private static final List<ICargoTarget> TARGETS = new CopyOnWriteArrayList<ICargoTarget>();

    static {
        TARGETS.add(new InventoryCargoTarget());
    }

    private CargoRegistry() {
    }

    public static void register(ICargoTarget target) {
        TARGETS.add(0, target);
    }

    public static boolean canHandle(Entity entity) {
        return find(entity) != null;
    }

    /** Чи влізе весь вантаж у сутність. Нічого не змінює. */
    public static boolean canAccept(Entity entity, List<ItemStack> stacks) {
        ICargoTarget t = find(entity);
        return t != null && t.canAccept(entity, stacks);
    }

    /** Кладе стек у сутність. Повертає залишок (null, якщо влізло все) або сам стек, якщо сутність не підтримується. */
    public static ItemStack insert(Entity entity, ItemStack stack) {
        ICargoTarget t = find(entity);
        return t == null ? stack : t.insert(entity, stack);
    }

    private static ICargoTarget find(Entity entity) {
        for (ICargoTarget t : TARGETS) {
            if (t.canHandle(entity)) return t;
        }
        return null;
    }
}
