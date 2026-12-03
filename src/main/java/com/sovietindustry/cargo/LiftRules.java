package com.sovietindustry.cargo;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;

/**
 * Що яка насадка крана може підняти. Правила збігаються з портовим і козловим кранами
 * (там вони продубльовані в самих TileEntity), щоб баштовий кран брав ті самі блоки.
 */
public final class LiftRules {

    public static final int WINCH = 0;
    public static final int BUCKET = 1;
    public static final int CLAW = 2;

    private LiftRules() {
    }

    public static boolean canLift(int attachment, Block b) {
        if (b == null || b == Blocks.air) return false;
        if (attachment == WINCH) return true;

        String regName = Block.blockRegistry.getNameForObject(b);
        String nameLow = regName != null ? regName.toLowerCase() : "";
        String unlocLow = b.getUnlocalizedName() != null ? b.getUnlocalizedName().toLowerCase() : "";

        if (attachment == BUCKET) {
            if (b == Blocks.sand || b == Blocks.gravel || b == Blocks.dirt || b == Blocks.grass
                || b == Blocks.clay || b == Blocks.cobblestone || b == Blocks.coal_block
                || b == Blocks.soul_sand || b == Blocks.mycelium || b == Blocks.farmland
                || b.getMaterial() == Material.sand || b.getMaterial() == Material.ground
                || b.getMaterial() == Material.grass || b.getMaterial() == Material.clay) {
                return true;
            }
            return nameLow.contains("sand") || nameLow.contains("dirt") || nameLow.contains("gravel")
                || nameLow.contains("lignite") || nameLow.contains("brown_coal") || nameLow.contains("clay")
                || unlocLow.contains("sand") || unlocLow.contains("lignite") || unlocLow.contains("brown_coal");
        }

        if (attachment == CLAW) {
            if (b == Blocks.log || b == Blocks.log2 || b == Blocks.planks
                || b.getMaterial() == Material.wood
                || nameLow.contains("log") || nameLow.contains("plank") || nameLow.contains("wood")) {
                return true;
            }
            if (b == Blocks.iron_block || b == Blocks.diamond_block
                || b == Blocks.emerald_block || b == Blocks.redstone_block) {
                return true;
            }
            return nameLow.contains("scrap") || unlocLow.contains("scrap");
        }
        return false;
    }
}
