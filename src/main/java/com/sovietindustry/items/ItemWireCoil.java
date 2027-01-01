package com.sovietindustry.items;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import com.hbm.blocks.BlockDummyable;
import com.hbm.tileentity.network.TileEntityPylonBase;
import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.blocks.ModBlocks;
import com.sovietindustry.api.ICatenary;
import com.sovietindustry.tileentities.TileEntityLepDummy;
import com.sovietindustry.tileentities.TileEntityLep110Angle;
import com.sovietindustry.tileentities.TileEntityLep110x2;
import com.sovietindustry.tileentities.TileEntityLep110x2Base;
import com.sovietindustry.tileentities.TileEntityLep330Angle;
import com.sovietindustry.tileentities.TileEntityLep330Base;
import com.sovietindustry.tileentities.TileEntityLep500Base;
import com.sovietindustry.tileentities.TileEntityLep750Angle;
import com.sovietindustry.tileentities.TileEntityLep750Base;
import com.sovietindustry.tileentities.TileEntityLep750Single;
import com.sovietindustry.tileentities.TileEntityLep750Base;
import com.sovietindustry.tileentities.TileEntityLep500Angle;
import com.sovietindustry.tileentities.TileEntityLep500Single;
import com.sovietindustry.tileentities.TileEntitySubstation500kV;
import com.sovietindustry.tileentities.TileEntitySubstation750kV;
import com.sovietindustry.tileentities.TileEntityPortal750;
import com.sovietindustry.tileentities.TileEntityLep750;
import com.sovietindustry.tileentities.TileEntitySubstation330kV;
import com.sovietindustry.tileentities.TileEntityLepPylon;
import com.sovietindustry.tileentities.TileEntitySubstation110kV;
import com.sovietindustry.tileentities.TileEntitySubstationPort110kV;

/** Wire coil used to connect pylons. */
public class ItemWireCoil extends Item {
    public ItemWireCoil() {
        setMaxStackSize(1);
        setUnlocalizedName("wireCoil");
        setTextureName(SovietIndustryMod.MODID + ":wire_coil");
        setCreativeTab(SovietIndustryMod.tabSoviet);
    }

    public static boolean isNtmWiring(ItemStack stack) {
        if (stack == null || stack.getItem() == null) return false;
        Class<?> c = stack.getItem().getClass();
        while (c != null && c != Item.class) {
            if (c.getName().equals("com.hbm.items.tool.ItemWiring")) return true;
            c = c.getSuperclass();
        }
        return false;
    }

    public static TileEntityPylonBase resolve(World world, int x, int y, int z) {
        int clickX = x, clickY = y, clickZ = z;
        Block b = world.getBlock(x, y, z);
        if (b == ModBlocks.lep110Dummy) {
            TileEntity d = world.getTileEntity(x, y, z);
            if (d instanceof TileEntityLepDummy && ((TileEntityLepDummy) d).valid) {
                TileEntityLepDummy dd = (TileEntityLepDummy) d;
                x = dd.mx;
                y = dd.my;
                z = dd.mz;
            } else {
                return null;
            }
        }
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof com.sovietindustry.tileentities.TileEntityTransitionPole) {
            // the upper part of a transition pole belongs to its feeder crossarm
            com.sovietindustry.tileentities.TileEntityTransitionPole pole =
                (com.sovietindustry.tileentities.TileEntityTransitionPole) te;
            if (clickY - y >= pole.mastHeight) return pole.getTop();
            return pole;
        }
        if (te instanceof com.sovietindustry.tileentities.TileEntityTractionSubstation) {
            return ((com.sovietindustry.tileentities.TileEntityTractionSubstation) te)
                .getWireTarget(clickX - x, clickZ - z);
        }
        if (te instanceof TileEntitySubstation110kV) {
            return ((TileEntitySubstation110kV) te).getWireTarget(clickX - x, clickZ - z);
        }
        if (te instanceof TileEntityPylonBase) {
            return (TileEntityPylonBase) te;
        }
        Block blk = world.getBlock(x, y, z);
        if (blk instanceof BlockDummyable) {
            int[] core = ((BlockDummyable) blk).findCore(world, x, y, z);
            if (core != null) {
                TileEntity ct = world.getTileEntity(core[0], core[1], core[2]);
                if (ct instanceof TileEntityPylonBase) return (TileEntityPylonBase) ct;
            }
        }
        return null;
    }

    private static TileEntityPylonBase toCrossarm(TileEntityPylonBase t, TileEntityPylonBase other) {
        if (t instanceof com.sovietindustry.tileentities.TileEntityTransitionPole && other instanceof ICatenary
            && (((ICatenary) other).getMessengerPos() == null
                || ((ICatenary) other).getFeederPos() != null && catenaryFull(other, t))) {
            TileEntityPylonBase top = ((com.sovietindustry.tileentities.TileEntityTransitionPole) t).getTop();
            if (top != null) return top;
        }
        return t;
    }

    private static void msg(EntityPlayer p, EnumChatFormatting color, String text) {
        p.addChatMessage(new ChatComponentText(color + text));
    }

    private static void clear(ItemStack stack) {
        if (stack.getTagCompound() != null) {
            stack.getTagCompound().removeTag("sx");
            stack.getTagCompound().removeTag("sy");
            stack.getTagCompound().removeTag("sz");
        }
    }

    private static boolean linked(TileEntityPylonBase a, TileEntityPylonBase b) {
        for (Object o : a.getConnected()) {
            int[] p = (int[]) o;
            if (p[0] == b.xCoord && p[1] == b.yCoord && p[2] == b.zCoord) return true;
        }
        return false;
    }

    private static String sixWireCheck(TileEntityPylonBase first, TileEntityPylonBase second) {
        boolean a = first instanceof TileEntityLep110x2Base;
        boolean b = second instanceof TileEntityLep110x2Base;
        boolean inA = first instanceof com.sovietindustry.tileentities.TileEntityTractionInput;
        boolean inB = second instanceof com.sovietindustry.tileentities.TileEntityTractionInput;
        if (inA || inB) {
            TileEntityPylonBase input = inA ? first : second;
            TileEntityPylonBase tower = inA ? second : first;
            boolean six = tower instanceof com.sovietindustry.tileentities.TileEntityLep110x2Angle;
            if (!six && !(tower instanceof TileEntityLep110Angle)) {
                return "A traction substation input connects only to a 110 kV angle tower (3 or 6 wires)";
            }
            if (!((TileEntityLepPylon) input).getLinks().isEmpty()) {
                return "This substation input already has a line";
            }
            if (six && !((TileEntityLep110x2Base) tower).canAcceptLink(input)) {
                return "No free 3-wire circuit left on this 6-wire tower";
            }
            return null;
        }
        if (!a && !b) return null;
        if (a && b) {
            if (!((TileEntityLep110x2Base) first).canAcceptLink(second)
                || !((TileEntityLep110x2Base) second).canAcceptLink(first)) {
                return "No free contacts left on a 6-wire tower (max two wires per contact)";
            }
            return null;
        }
        TileEntityLep110x2Base six = (TileEntityLep110x2Base) (a ? first : second);
        TileEntityPylonBase other = a ? second : first;
        if (six instanceof TileEntityLep110x2) {
            return "An intermediate 6-wire tower connects only to other 6-wire towers";
        }
        if (!(other instanceof TileEntityLep110Angle) && !(other instanceof TileEntitySubstationPort110kV)) {
            return "A 6-wire angle tower can only connect to 3-wire angle towers or a substation 110 kV port";
        }
        if (!six.canAcceptLink(other)) {
            return "No free 3-wire circuit left on this 6-wire tower";
        }
        return null;
    }

    private static boolean is330(TileEntityPylonBase t) {
        return t instanceof TileEntityLep330Base || t instanceof TileEntitySubstation330kV;
    }

    private static boolean is500(TileEntityPylonBase t) {
        return t instanceof TileEntityLep500Base || t instanceof TileEntitySubstation500kV;
    }

    private static boolean is750(TileEntityPylonBase t) {
        return t instanceof TileEntityLep750Base || t instanceof TileEntitySubstation750kV || t instanceof TileEntityPortal750;
    }

    private static String substation330Check(TileEntityPylonBase first, TileEntityPylonBase second) {
        boolean a = first instanceof TileEntitySubstation330kV;
        boolean b = second instanceof TileEntitySubstation330kV;
        if (!a && !b) return null;
        TileEntitySubstation330kV sub = (TileEntitySubstation330kV) (a ? first : second);
        TileEntityPylonBase other = a ? second : first;
        if (!(other instanceof TileEntityLep330Angle)) {
            return "The 330 kV substation accepts a wire only from a 330 kV angle tower (U330-3)";
        }
        if (!sub.getLinks().isEmpty()) {
            return "The 330 kV substation input is already connected";
        }
        return null;
    }

    private static String substation750Check(TileEntityPylonBase first, TileEntityPylonBase second) {
        boolean a = first instanceof TileEntitySubstation750kV;
        boolean b = second instanceof TileEntitySubstation750kV;
        if (!a && !b) return null;
        TileEntitySubstation750kV sub = (TileEntitySubstation750kV) (a ? first : second);
        TileEntityPylonBase other = a ? second : first;
        if (!(other instanceof TileEntityLep750Angle) && !(other instanceof TileEntityPortal750)) {
            return "The 750 kV substation accepts a wire only from a 750 kV angle tower or a 750 kV portal";
        }
        if (!sub.getLinks().isEmpty()) {
            return "The 750 kV substation input is already connected";
        }
        return null;
    }

    private static String portal750Check(TileEntityPortal750 portal, TileEntityPylonBase other) {
        boolean ok = other instanceof TileEntityLep750Angle || other instanceof TileEntityLep750
            || other instanceof TileEntitySubstation750kV || other instanceof TileEntityPortal750;
        if (!ok) {
            return "A 750 kV portal connects to 750 kV angle or intermediate towers, the 750 kV substation and other portals";
        }
        if (portal.isFull()) {
            return "This portal already holds " + TileEntityPortal750.MAX_LINKS + " wires";
        }
        return null;
    }

    private static String substation500Check(TileEntityPylonBase first, TileEntityPylonBase second) {
        boolean a = first instanceof TileEntitySubstation500kV;
        boolean b = second instanceof TileEntitySubstation500kV;
        if (!a && !b) return null;
        TileEntitySubstation500kV sub = (TileEntitySubstation500kV) (a ? first : second);
        TileEntityPylonBase other = a ? second : first;
        if (!(other instanceof TileEntityLep500Angle)) {
            return "The 500 kV substation accepts a wire only from a 500 kV angle tower";
        }
        if (!sub.getLinks().isEmpty()) {
            return "The 500 kV substation input is already connected";
        }
        return null;
    }

    private static String spanCheck(TileEntityPylonBase first, TileEntityPylonBase second) {
        double limit = Double.MAX_VALUE;
        if (first instanceof TileEntityLepPylon) limit = Math.min(limit, ((TileEntityLepPylon) first).getMaxWireLength());
        if (second instanceof TileEntityLepPylon) limit = Math.min(limit, ((TileEntityLepPylon) second).getMaxWireLength());
        if (limit == Double.MAX_VALUE) return null;
        double dx = first.xCoord - second.xCoord;
        double dy = first.yCoord - second.yCoord;
        // a hanger's block is at wire height, a mast's block is on the ground
        if (first instanceof com.sovietindustry.tileentities.TileEntityHeadspanHanger
            || second instanceof com.sovietindustry.tileentities.TileEntityHeadspanHanger) dy = 0.0D;
        double dz = first.zCoord - second.zCoord;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist > limit) {
            return "Span too long: " + (int) Math.ceil(dist) + " blocks, maximum for this pair is " + (int) limit;
        }
        return null;
    }

    private static boolean catenaryMatch(TileEntityPylonBase a, TileEntityPylonBase b) {
        if (!(a instanceof ICatenary) && !(b instanceof ICatenary)) return true;
        if (!(a instanceof ICatenary) || !(b instanceof ICatenary)) return false;
        ICatenary p = (ICatenary) a, q = (ICatenary) b;
        return p.getMessengerPos() != null && q.getMessengerPos() != null
            || p.getFeederPos() != null && q.getFeederPos() != null;
    }

    private static boolean hasTap(TileEntityPylonBase t) {
        for (Object o : t.getConnected()) {
            int[] p = (int[]) o;
            TileEntity te = t.getWorldObj().getTileEntity(p[0], p[1], p[2]);
            if (te instanceof com.sovietindustry.tileentities.TileEntityTransitionTop) return true;
        }
        return false;
    }

    /** Two spans per line: the contact line and the feeder are counted separately. */
    private static boolean catenaryFull(TileEntityPylonBase t, TileEntityPylonBase other) {
        ICatenary me = (ICatenary) t, add = (ICatenary) other;
        boolean top = t instanceof com.sovietindustry.tileentities.TileEntityTransitionTop;
        // one extra feeder from a transition pole is allowed besides the two spans of the line
        if (!top && other instanceof com.sovietindustry.tileentities.TileEntityTransitionTop) return hasTap(t);
        int contact = 0, feeder = 0;
        for (Object o : t.getConnected()) {
            int[] p = (int[]) o;
            TileEntity te = t.getWorldObj().getTileEntity(p[0], p[1], p[2]);
            if (!(te instanceof ICatenary)) continue;
            if (!top && te instanceof com.sovietindustry.tileentities.TileEntityTransitionTop) continue;
            if (((ICatenary) te).getMessengerPos() != null) contact++;
            if (((ICatenary) te).getFeederPos() != null) feeder++;
        }
        int max = TileEntityLepPylon.MAX_LINE_CONNECTIONS;
        int maxFeeder = top
            ? com.sovietindustry.tileentities.TileEntityTransitionTop.MAX_FEEDERS : max;
        return me.getMessengerPos() != null && add.getMessengerPos() != null && contact >= max
            || me.getFeederPos() != null && add.getFeederPos() != null && feeder >= maxFeeder;
    }

    private static boolean full(TileEntityPylonBase t, TileEntityPylonBase other) {
        if (t instanceof ICatenary && other instanceof ICatenary) return catenaryFull(t, other);
        if (t instanceof TileEntityPortal750) return false;
        if (t instanceof TileEntityLep750Single) {
            return ((TileEntityLep750Single) t).getLinks().size() >= TileEntityLepPylon.MAX_LINE_CONNECTIONS;
        }
        if (t instanceof TileEntityLep500Single) {
            return ((TileEntityLep500Single) t).getLinks().size() >= TileEntityLepPylon.MAX_LINE_CONNECTIONS;
        }
        if (t instanceof TileEntityLep500Base) {
            TileEntityLep500Base b = (TileEntityLep500Base) t;
            if (other instanceof TileEntityLep500Single) {
                int side = b.sideOf(other.xCoord, other.zCoord);
                if (b.singlesOnSide(side) >= 3) return true;
                int units = b.normalLinkCount() + b.sidesUsedBySingles() + (b.singlesOnSide(side) == 0 ? 1 : 0);
                return units > TileEntityLepPylon.MAX_LINE_CONNECTIONS;
            }
            return b.normalLinkCount() + b.sidesUsedBySingles() >= TileEntityLepPylon.MAX_LINE_CONNECTIONS;
        }
        if (t instanceof TileEntityLep750Base) {
            TileEntityLep750Base b = (TileEntityLep750Base) t;
            if (other instanceof TileEntityLep750Single) {
                int side = b.sideOf(other.xCoord, other.zCoord);
                if (b.singlesOnSide(side) >= 3) return true;
                int units = b.normalLinkCount() + b.sidesUsedBySingles() + (b.singlesOnSide(side) == 0 ? 1 : 0);
                return units > TileEntityLepPylon.MAX_LINE_CONNECTIONS;
            }
            return b.normalLinkCount() + b.sidesUsedBySingles() >= TileEntityLepPylon.MAX_LINE_CONNECTIONS;
        }
        return full(t);
    }

    private static boolean full(TileEntityPylonBase t) {
        if (t instanceof TileEntityLep110x2Base) return false;
        return t instanceof TileEntityLepPylon
            && ((TileEntityLepPylon) t).getLinks().size() >= TileEntityLepPylon.MAX_LINE_CONNECTIONS;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
                             int side, float hx, float hy, float hz) {
        if (world.isRemote) return true;

        TileEntityPylonBase pylon = resolve(world, x, y, z);
        if (pylon == null) pylon = com.sovietindustry.tileentities.TileEntityHeadspanHanger.aimed(world, player);
        // a headspan hanger is out of reach: a click on the ground or rail under it selects it
        if (pylon == null) pylon = com.sovietindustry.tileentities.TileEntityHeadspanHanger.above(world, x, y, z);

        if (player.isSneaking()) {
            if (pylon instanceof TileEntityLepPylon) {
                ((TileEntityLepPylon) pylon).disconnectAndSync();
                msg(player, EnumChatFormatting.YELLOW, "All wires on this pylon have been cut");
            } else if (pylon != null) {
                pylon.disconnectAll();
                msg(player, EnumChatFormatting.YELLOW, "All wires on this pylon have been cut");
            }
            clear(stack);
            return true;
        }

        if (pylon == null) {
            msg(player, EnumChatFormatting.RED, "Not a power pylon");
            return true;
        }

        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }

        if (!tag.hasKey("sx")) {
            tag.setInteger("sx", pylon.xCoord);
            tag.setInteger("sy", pylon.yCoord);
            tag.setInteger("sz", pylon.zCoord);
            msg(player, EnumChatFormatting.GREEN, "Wire start: " + pylon.xCoord + " " + pylon.yCoord + " " + pylon.zCoord);
            return true;
        }

        int sx = tag.getInteger("sx"), sy = tag.getInteger("sy"), sz = tag.getInteger("sz");
        clear(stack);

        TileEntity ft = world.blockExists(sx, sy, sz) ? world.getTileEntity(sx, sy, sz) : null;
        if (!(ft instanceof TileEntityPylonBase)) {
            msg(player, EnumChatFormatting.RED, "Start pylon is missing or unloaded");
            return true;
        }
        TileEntityPylonBase first = (TileEntityPylonBase) ft;
        TileEntityPylonBase second = pylon;

        // the mast of a transition pole carries only the contact line: a feeder support goes to its top
        first = toCrossarm(first, second);
        second = toCrossarm(second, first);

        if (first == second) {
            msg(player, EnumChatFormatting.RED, "Cannot connect a pylon to itself");
            return true;
        }
        if (first instanceof TileEntityLepPylon && second instanceof TileEntityLepPylon
            && is330(first) != is330(second)) {
            msg(player, EnumChatFormatting.RED, "Voltage mismatch: 330 kV towers connect only to 330 kV towers");
            return true;
        }
        if (first instanceof TileEntityLepPylon && second instanceof TileEntityLepPylon
            && is750(first) != is750(second)) {
            msg(player, EnumChatFormatting.RED, "Voltage mismatch: 750 kV towers connect only to 750 kV towers");
            return true;
        }
        if (first instanceof TileEntityLepPylon && second instanceof TileEntityLepPylon
            && is500(first) != is500(second)) {
            msg(player, EnumChatFormatting.RED, "Voltage mismatch: 500 kV towers connect only to 500 kV towers");
            return true;
        }
        if (!catenaryMatch(first, second)) {
            msg(player, EnumChatFormatting.RED, "These supports have no common wire: use masts with insulators (contact line) or side arms (feeder)");
            return true;
        }
        if (first.getConnectionType() != second.getConnectionType()) {
            msg(player, EnumChatFormatting.RED, "Pylon types do not match (phase count mismatch)");
            return true;
        }
        String spanErr = spanCheck(first, second);
        if (spanErr != null) {
            msg(player, EnumChatFormatting.RED, spanErr);
            return true;
        }
        if (TileEntityPylonBase.canConnect(first, second) != 0) {
            msg(player, EnumChatFormatting.RED, "Distance between pylons is too far");
            return true;
        }
        if (linked(first, second)) {
            msg(player, EnumChatFormatting.RED, "These pylons are already connected");
            return true;
        }
        String subErr = substation330Check(first, second);
        if (subErr != null) {
            msg(player, EnumChatFormatting.RED, subErr);
            return true;
        }
        String sub750Err = substation750Check(first, second);
        if (sub750Err != null) {
            msg(player, EnumChatFormatting.RED, sub750Err);
            return true;
        }
        if (first instanceof TileEntityPortal750 || second instanceof TileEntityPortal750) {
            boolean fp = first instanceof TileEntityPortal750;
            String portalErr = portal750Check((TileEntityPortal750) (fp ? first : second), fp ? second : first);
            if (portalErr == null && fp && second instanceof TileEntityPortal750) {
                portalErr = portal750Check((TileEntityPortal750) second, first);
            }
            if (portalErr != null) {
                msg(player, EnumChatFormatting.RED, portalErr);
                return true;
            }
        }
        String sub500Err = substation500Check(first, second);
        if (sub500Err != null) {
            msg(player, EnumChatFormatting.RED, sub500Err);
            return true;
        }
        String sixErr = sixWireCheck(first, second);
        if (sixErr != null) {
            msg(player, EnumChatFormatting.RED, sixErr);
            return true;
        }
        if (full(first, second) || full(second, first)) {
            msg(player, EnumChatFormatting.RED, "Pylon already has two connections (input and output)");
            return true;
        }

        first.addConnection(second.xCoord, second.yCoord, second.zCoord);
        second.addConnection(first.xCoord, first.yCoord, first.zCoord);
        world.markBlockForUpdate(first.xCoord, first.yCoord, first.zCoord);
        world.markBlockForUpdate(second.xCoord, second.yCoord, second.zCoord);

        msg(player, EnumChatFormatting.GREEN, "Pylons connected");
        return true;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        // a headspan hanger aimed at from afar
        com.sovietindustry.tileentities.TileEntityHeadspanHanger hanger =
            com.sovietindustry.tileentities.TileEntityHeadspanHanger.aimed(world, player);
        if (hanger != null) {
            onItemUse(stack, player, world, hanger.xCoord, hanger.yCoord, hanger.zCoord, 1, 0.5F, 0.5F, 0.5F);
            return stack;
        }
        if (!world.isRemote && stack.getTagCompound() != null && stack.getTagCompound().hasKey("sx")) {
            clear(stack);
            msg(player, EnumChatFormatting.GRAY, "Wire start selection cancelled");
        }
        return stack;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean adv) {
        list.add("RMB on pylon: set start, then end of wire");
        list.add("Shift+RMB on pylon: cut all wires");
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasKey("sx")) {
            list.add("Start: " + tag.getInteger("sx") + " " + tag.getInteger("sy") + " " + tag.getInteger("sz"));
        }
    }
}
