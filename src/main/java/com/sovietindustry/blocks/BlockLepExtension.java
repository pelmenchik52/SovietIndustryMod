package com.sovietindustry.blocks;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.Lep110x2;
import com.sovietindustry.tileentities.Lep330;
import com.sovietindustry.tileentities.TileEntityLep110Angle;
import com.sovietindustry.tileentities.TileEntityLepExtension;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Продовження (підставка) під анкерно-кутову опору: мультиблок висотою 3. Верх за шириною дорівнює основі
 * відповідної опори, а ноги мають той самий нахил, тому донизу секція розширюється. Опора ставиться зверху.
 */
public class BlockLepExtension extends BlockContainer {

    public static final int HEIGHT = 3;
    public static final int TYPE_110 = 0;
    public static final int TYPE_110X2 = 1;
    public static final int TYPE_330 = 2;

    public final int type;

    public BlockLepExtension(int type) {
        super(Material.iron);
        this.type = type;
        setHardness(6.0F);
        setResistance(25.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 2);
        setCreativeTab(SovietIndustryMod.tabSoviet);
    }

    /** Півширина основи самої опори (верх секції). */
    public static double topHalf(int type) {
        if (type == TYPE_330) return Lep330.angleLegHalf(0.0D);
        if (type == TYPE_110X2) return 2.15D;
        return TileEntityLep110Angle.legHalfWidth(0.0D);
    }

    /** Наскільки ширшає півширина на кожен блок донизу: той самий нахил, що й у нижньої частини опори. */
    private static double slope(int type) {
        if (type == TYPE_330) return Lep330.angleLegHalf(0.0D) - Lep330.angleLegHalf(1.0D);
        // у моделі 6-контактної шахта починається на ARM_Y[2] + 1.0 (зсув моделі)
        if (type == TYPE_110X2) return (2.15D - 0.58D) / (Lep110x2.ARM_Y[2] + 1.0D);
        return TileEntityLep110Angle.legHalfWidth(0.0D) - TileEntityLep110Angle.legHalfWidth(1.0D);
    }

    /** Півширина ніг секції на висоті y (0..HEIGHT). */
    public static double half(int type, double y) {
        return topHalf(type) + (HEIGHT - y) * slope(type);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityLepExtension();
    }

    @Override public int getRenderType() { return -1; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        float[] b = LepMultiblock.bounds(this, 0, 0, 0);
        setBlockBounds(b[0], b[1], b[2], b[3], b[4], b[5]);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && LepMultiblock.canPlaceExtension(world, x, y, z, type);
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityLepExtension) {
            ((TileEntityLepExtension) te).setAngle(LepMultiblock.snapAngle(placer.rotationYaw));
        }
        LepMultiblock.buildExtension(world, x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        LepMultiblock.removeExtension(world, x, y, z);
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("sovietindustry:lep110v1");
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        return new ItemStack(this);
    }
}
