package com.sovietindustry.blocks;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntityCraneKKS10;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

/** Controller of the KKS-10 gantry crane. Behaves exactly like the gantry crane controller. */
public class BlockCraneKKS10 extends BlockCraneController {
    @SideOnly(Side.CLIENT)
    private IIcon kksTop;
    @SideOnly(Side.CLIENT)
    private IIcon kksSide;

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityCraneKKS10();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side < 2 ? kksTop : kksSide;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        kksTop = reg.registerIcon(SovietIndustryMod.MODID + ":crane_kks10_top");
        kksSide = reg.registerIcon(SovietIndustryMod.MODID + ":crane_kks10_side");
        blockIcon = kksSide;
    }
}
