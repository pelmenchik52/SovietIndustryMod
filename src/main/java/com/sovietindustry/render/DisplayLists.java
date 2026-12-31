package com.sovietindustry.render;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.GLAllocation;

/**
 * Geometry compiled once and shared by every block with the same shape.
 * Bind textures outside the lists; a list holds only vertices.
 */
@SideOnly(Side.CLIENT)
public final class DisplayLists {
    private static final Map<List<Object>, Integer> LISTS = new HashMap<List<Object>, Integer>();

    private DisplayLists() {
    }

    public static List<Object> key(Object... parts) {
        return Arrays.asList(parts);
    }

    /** Draws the list if it has been compiled already. */
    public static boolean call(List<Object> key) {
        Integer id = LISTS.get(key);
        if (id == null) return false;
        GL11.glCallList(id.intValue());
        return true;
    }

    public static void begin(List<Object> key) {
        int id = GLAllocation.generateDisplayLists(1);
        LISTS.put(key, Integer.valueOf(id));
        GL11.glNewList(id, GL11.GL_COMPILE);
    }

    /** Closes the list and draws it for the first time. */
    public static void end(List<Object> key) {
        GL11.glEndList();
        call(key);
    }
}
