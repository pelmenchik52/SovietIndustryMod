package com.sovietindustry.blocks;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.api.ITractionPort;
import com.sovietindustry.tileentities.TileEntityLepDummy;
import com.sovietindustry.tileentities.TileEntityLepPylon;
import com.sovietindustry.tileentities.TileEntityTractionSubstation;
import com.sovietindustry.tileentities.TractionLayout;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

/** Traction substation: 110 kV in, contact network feeders out. One block places the whole yard. */
public class BlockTractionSubstation extends BlockContainer {
    public BlockTractionSubstation() {
        super(Material.iron);
        setHardness(8.0F);
        setResistance(40.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 2);
        setCreativeTab(SovietIndustryMod.tabSoviet);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityTractionSubstation();
    }

    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    public static float angleFor(float yaw) {
        return (Math.round(yaw / 90.0F) & 3) * 90.0F;
    }

    public static boolean canBuild(World w, int x, int y, int z, float angle) {
        if (y + TractionLayout.HEIGHT > 256) return false;
        for (int lx = TractionLayout.LX_MIN; lx <= TractionLayout.LX_MAX; lx++) {
            for (int lz = TractionLayout.LZ_MIN; lz <= TractionLayout.LZ_MAX; lz++) {
                int[] o = TractionLayout.toWorld(angle, lx, lz);
                if (!World.doesBlockHaveSolidTopSurface(w, x + o[0], y - 1, z + o[1])) return false;
                for (int dy = 0; dy < TractionLayout.HEIGHT; dy++) {
                    if (lx == 0 && lz == 0 && dy == 0) continue;
                    if (!TractionLayout.hasBlock(lx, dy, lz)) continue;
                    if (!w.getBlock(x + o[0], y + dy, z + o[1]).isReplaceable(w, x + o[0], y + dy, z + o[1])) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        if (world.isRemote) return;
        float angle = angleFor(placer.rotationYaw);

        if (!canBuild(world, x, y, z, angle)) {
            world.setBlockToAir(x, y, z);
            if (placer instanceof EntityPlayer) {
                EntityPlayer p = (EntityPlayer) placer;
                p.addChatMessage(new ChatComponentText(EnumChatFormatting.RED
                    + "Not enough space: the traction substation needs a flat 14x7 area"));
                if (!p.capabilities.isCreativeMode) {
                    ItemStack back = new ItemStack(this);
                    if (!p.inventory.addItemStackToInventory(back)) {
                        world.spawnEntityInWorld(new EntityItem(world, x + 0.5D, y + 0.5D, z + 0.5D, back));
                    }
                }
            }
            return;
        }

        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityTractionSubstation) ((TileEntityTractionSubstation) te).setAngle(angle);

        for (int[] p : TractionLayout.PORTS) {
            int[] o = TractionLayout.toWorld(angle, p[0], p[1]);
            world.setBlock(x + o[0], y, z + o[1], ModBlocks.tractionPort, p[2], 3);
            TileEntity port = world.getTileEntity(x + o[0], y, z + o[1]);
            if (port instanceof ITractionPort) {
                ((ITractionPort) port).setMaster(x, y, z);
                ((TileEntityLepPylon) port).setAngle(angle);
            }
        }

        for (int lx = TractionLayout.LX_MIN; lx <= TractionLayout.LX_MAX; lx++) {
            for (int lz = TractionLayout.LZ_MIN; lz <= TractionLayout.LZ_MAX; lz++) {
                int[] o = TractionLayout.toWorld(angle, lx, lz);
                for (int dy = 0; dy < TractionLayout.HEIGHT; dy++) {
                    if (dy == 0 && (lx == 0 && lz == 0 || TractionLayout.isPort(lx, lz))) continue;
                    if (!TractionLayout.hasBlock(lx, dy, lz)) continue;
                    world.setBlock(x + o[0], y + dy, z + o[1], ModBlocks.lep110Dummy, 0, 3);
                    TileEntity d = world.getTileEntity(x + o[0], y + dy, z + o[1]);
                    if (d instanceof TileEntityLepDummy) ((TileEntityLepDummy) d).setMaster(x, y, z);
                }
            }
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!world.isRemote && te instanceof TileEntityTractionSubstation) {
            float angle = ((TileEntityTractionSubstation) te).angle;
            ((TileEntityTractionSubstation) te).disconnectAndSync();
            for (int lx = TractionLayout.LX_MIN; lx <= TractionLayout.LX_MAX; lx++) {
                for (int lz = TractionLayout.LZ_MIN; lz <= TractionLayout.LZ_MAX; lz++) {
                    int[] o = TractionLayout.toWorld(angle, lx, lz);
                    for (int dy = 0; dy < TractionLayout.HEIGHT; dy++) {
                        int bx = x + o[0], by = y + dy, bz = z + o[1];
                        TileEntity part = world.getTileEntity(bx, by, bz);
                        if (part instanceof ITractionPort && ownedBy(((ITractionPort) part).getMaster(), x, y, z)) {
                            ((TileEntityLepPylon) part).disconnectAndSync();
                            world.setBlockToAir(bx, by, bz);
                        } else if (part instanceof TileEntityLepDummy) {
                            TileEntityLepDummy d = (TileEntityLepDummy) part;
                            if (d.mx == x && d.my == y && d.mz == z) world.setBlockToAir(bx, by, bz);
                        }
                    }
                }
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    private static boolean ownedBy(int[] m, int x, int y, int z) {
        return m != null && m[0] == x && m[1] == y && m[2] == z;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("sovietindustry:pdn_slab");
    }
}
