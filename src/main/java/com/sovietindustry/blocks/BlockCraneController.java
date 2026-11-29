package com.sovietindustry.blocks;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.gui.GuiHandler;
import com.sovietindustry.items.ItemCraneRemote;
import com.sovietindustry.tileentities.TileEntityCraneController;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

/**
 * Контролер портального крана. Ставиться на початку колії, посередині між двома лініями рейок,
 * на тому ж рівні, що й рейки. Тут зберігається стан крана, а сам кран малює TESR.
 *
 * ПКМ порожньою рукою: відкрити екран контролера (енергія, батарея, кнопка Rescan). ПКМ блоком Crane Rail: змінити висоту моста (по колу).
 * ПКМ фарбою: перефарбувати кран.
 * Shift + ПКМ порожньою рукою: тестовий рух крана (поки немає пульта).
 */
public class BlockCraneController extends BlockContainer {

    @SideOnly(Side.CLIENT)
    private IIcon iconTop;
    @SideOnly(Side.CLIENT)
    private IIcon iconSide;

    public BlockCraneController() {
        super(Material.iron);
        setHardness(5.0F);
        setResistance(30.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 1);
        setCreativeTab(SovietIndustryMod.tabSoviet);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityCraneController();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        if (world.isRemote) return true;
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityCraneController)) return false;
        TileEntityCraneController crane = (TileEntityCraneController) te;
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() instanceof ItemCraneRemote) {
            ItemCraneRemote.bind(held, x, y, z, world.provider.dimensionId);
            player.addChatMessage(new ChatComponentText(EnumChatFormatting.GREEN + "Remote bound to this crane controller ("
                + x + ", " + y + ", " + z + "). Right click in the air to open the control screen"));
        } else if (held != null && held.getItem() == Items.dye) {
            crane.paint(held.getItemDamage());
            if (!player.capabilities.isCreativeMode) {
                player.inventory.decrStackSize(player.inventory.currentItem, 1);
            }
        } else if (held != null && held.getItem() == Item.getItemFromBlock(ModBlocks.craneRail)) {
            crane.cycleHeight(player);
        } else if (player.isSneaking()) {
            crane.debugSweep(player);
        } else {
            player.openGui(SovietIndustryMod.instance, GuiHandler.CRANE_CONTROLLER, world, x, y, z);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityCraneController) {
            ((TileEntityCraneController) te).dropCarried(); // щоб вантаж на гаку не зник разом із контролером
            ((TileEntityCraneController) te).dropBattery(); // і батарея зі слота теж
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side < 2 ? iconTop : iconSide;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        iconTop = reg.registerIcon(SovietIndustryMod.MODID + ":crane_controller_top");
        iconSide = reg.registerIcon(SovietIndustryMod.MODID + ":crane_controller_side");
        blockIcon = iconSide;
    }
}
