package com.sovietindustry.cargo;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import cpw.mods.fml.common.FMLLog;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

/**
 * Приймач для вантажних вагонів Immersive Railroading (1.11 для 1.7.10, побудований на UniversalModCore).
 * Вагон там не звичайна сутність з IInventory: справжня сутність Minecraft лише тримає обгортку Freight, а її
 * інвентар лежить у полі cargoItems. Щоб не залежати від мода під час компіляції, усе робиться через рефлексію:
 * якщо щось не збіглося з очікуваним, адаптер вимикається й пише про це в лог, а кран працює як раніше.
 */
public class ImmersiveRailroadingCargoTarget implements ICargoTarget {

    private static final String FREIGHT = "cam72cam.immersiverailroading.entity.Freight";
    private static final Field[] NONE = new Field[0];
    /** Шлях від сутності Minecraft до об'єкта Freight, окремо для кожного класу сутності. */
    private static final Map<Class<?>, Field[]> PATHS = new ConcurrentHashMap<Class<?>, Field[]>();

    private boolean broken = false;
    private Field vanillaField;
    private Constructor<?> wrapCtor;

    @Override
    public boolean canHandle(Entity entity) {
        return !broken && findFreight(entity) != null;
    }

    @Override
    public boolean canAccept(Entity entity, List<ItemStack> stacks) {
        try {
            Object handler = handlerOf(entity);
            return handler != null && plan(handler, stacks) != null;
        } catch (Throwable t) {
            fail(t);
            return false;
        }
    }

    @Override
    public ItemStack insert(Entity entity, ItemStack stack) {
        try {
            Object handler = handlerOf(entity);
            if (handler == null) return stack;
            List<ItemStack> one = new ArrayList<ItemStack>();
            one.add(stack);
            Map<Integer, ItemStack> changes = plan(handler, one);
            if (changes == null) return stack;
            for (Map.Entry<Integer, ItemStack> en : changes.entrySet()) {
                invoke(handler, "set", en.getKey(), wrap(en.getValue()));
            }
            return null;
        } catch (Throwable t) {
            fail(t);
            return stack;
        }
    }

    // ------------------------------------------------------------ укладання у слоти

    /** Розкладає стеки по слотах на копіях. Повертає зміни {слот: новий стек} або null, якщо все не влізе. */
    private Map<Integer, ItemStack> plan(Object handler, List<ItemStack> stacks) throws Throwable {
        int size = ((Number) invoke(handler, "getSlotCount")).intValue();
        ItemStack[] slot = new ItemStack[size];
        for (int i = 0; i < size; i++) slot[i] = vanilla(invoke(handler, "get", i));
        Map<Integer, ItemStack> changed = new LinkedHashMap<Integer, ItemStack>();

        for (ItemStack in : stacks) {
            ItemStack rest = in.copy();
            for (int i = 0; i < size && rest.stackSize > 0; i++) {
                ItemStack cur = slot[i];
                if (cur == null || !cur.isItemEqual(rest) || !ItemStack.areItemStackTagsEqual(cur, rest)) continue;
                int room = cur.getMaxStackSize() - cur.stackSize;
                if (room <= 0) continue;
                int move = Math.min(room, rest.stackSize);
                cur.stackSize += move;
                rest.stackSize -= move;
                changed.put(i, cur);
            }
            for (int i = 0; i < size && rest.stackSize > 0; i++) {
                if (slot[i] != null) continue;
                ItemStack put = rest.copy();
                put.stackSize = Math.min(rest.getMaxStackSize(), rest.stackSize);
                if (!slotAccepts(handler, i, put)) continue;
                slot[i] = put;
                rest.stackSize -= put.stackSize;
                changed.put(i, put);
            }
            if (rest.stackSize > 0) return null;
        }
        return changed;
    }

    private boolean slotAccepts(Object handler, int slot, ItemStack stack) throws Throwable {
        Method m = findMethod(handler.getClass(), "checkSlot", 2);
        if (m == null) return true;
        return Boolean.TRUE.equals(m.invoke(handler, slot, wrap(stack)));
    }

    // ------------------------------------------------------------ доступ до вагона через рефлексію

    private Object handlerOf(Entity entity) throws Throwable {
        Object freight = findFreight(entity);
        if (freight == null) return null;
        initWrapper(freight);
        for (Class<?> k = freight.getClass(); k != null; k = k.getSuperclass()) {
            try {
                Field f = k.getDeclaredField("cargoItems");
                f.setAccessible(true);
                return f.get(freight);
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }

    /** Шукає в сутності Minecraft обгортку Freight (поле або поле всередині поля). */
    private Object findFreight(Entity entity) {
        Class<?> c = entity.getClass();
        Field[] path = PATHS.get(c);
        if (path == NONE) return null;
        if (path == null) {
            // Обгортки UniversalModCore живуть у класах cam72cam.*: решту сутностей одразу відкидаємо.
            if (!c.getName().startsWith("cam72cam.")) {
                PATHS.put(c, NONE);
                return null;
            }
            path = discover(entity);
            if (path == null) return null; // поле могло бути ще не заповнене: спробуємо знову пізніше
            PATHS.put(c, path);
        }
        try {
            Object v = entity;
            for (Field f : path) {
                v = f.get(v);
                if (v == null) return null;
            }
            return v;
        } catch (Throwable t) {
            return null;
        }
    }

    private Field[] discover(Entity entity) {
        try {
            for (Class<?> k = entity.getClass(); k != null && k != Entity.class && k != Object.class; k = k.getSuperclass()) {
                for (Field f : k.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                    f.setAccessible(true);
                    Object v = f.get(entity);
                    if (v == null) continue;
                    if (isFreight(v.getClass())) return new Field[] { f };
                    if (!v.getClass().getName().startsWith("cam72cam.")) continue;
                    for (Class<?> k2 = v.getClass(); k2 != null && k2 != Object.class; k2 = k2.getSuperclass()) {
                        for (Field g : k2.getDeclaredFields()) {
                            if (Modifier.isStatic(g.getModifiers()) || g.getType().isPrimitive()) continue;
                            g.setAccessible(true);
                            Object w = g.get(v);
                            if (w != null && isFreight(w.getClass())) return new Field[] { f, g };
                        }
                    }
                }
            }
        } catch (Throwable t) {
            fail(t);
        }
        return null;
    }

    private static boolean isFreight(Class<?> c) {
        for (; c != null; c = c.getSuperclass()) {
            if (FREIGHT.equals(c.getName())) return true;
        }
        return false;
    }

    /** Знаходить конструктор обгортки ItemStack з UniversalModCore та поле з ванільним стеком усередині. */
    private void initWrapper(Object freight) throws Throwable {
        if (wrapCtor != null && vanillaField != null) return;
        Class<?> umc = Class.forName("cam72cam.mod.item.ItemStack", true, freight.getClass().getClassLoader());
        for (Constructor<?> k : umc.getDeclaredConstructors()) {
            Class<?>[] p = k.getParameterTypes();
            if (p.length == 1 && p[0] == ItemStack.class) {
                k.setAccessible(true);
                wrapCtor = k;
            }
        }
        for (Class<?> k = umc; k != null && k != Object.class && vanillaField == null; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers()) && f.getType() == ItemStack.class) {
                    f.setAccessible(true);
                    vanillaField = f;
                    break;
                }
            }
        }
        if (wrapCtor == null || vanillaField == null) {
            throw new IllegalStateException("UniversalModCore ItemStack has an unexpected layout");
        }
    }

    private Object wrap(ItemStack stack) throws Throwable {
        return wrapCtor.newInstance(stack);
    }

    /** Копія ванільного стека з обгортки або null, якщо слот порожній. */
    private ItemStack vanilla(Object umcStack) throws Throwable {
        if (umcStack == null) return null;
        ItemStack st = (ItemStack) vanillaField.get(umcStack);
        return (st == null || st.stackSize <= 0) ? null : st.copy();
    }

    private static Method findMethod(Class<?> c, String name, int params) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            for (Method m : k.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterTypes().length == params) {
                    m.setAccessible(true);
                    return m;
                }
            }
        }
        for (Method m : c.getMethods()) {
            if (m.getName().equals(name) && m.getParameterTypes().length == params) return m;
        }
        return null;
    }

    private static Object invoke(Object target, String name, Object... args) throws Throwable {
        Method m = findMethod(target.getClass(), name, args.length);
        if (m == null) throw new NoSuchMethodException(target.getClass().getName() + "." + name);
        return m.invoke(target, args);
    }

    private void fail(Throwable t) {
        if (!broken) {
            broken = true;
            FMLLog.warning("[SovietIndustry] Immersive Railroading cargo adapter disabled: %s", String.valueOf(t));
        }
    }
}
