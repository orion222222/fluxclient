package net.fluxus.util;

import net.minecraft.block.Block;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockRedstoneDiode;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.BlockWorkbench;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Finds a face to click for a block placement and performs the click. */
public final class Place {

	/** click this face of this block, at this point */
	public static final class Plan {
		public final BlockPos support;
		public final EnumFacing face;
		public final Vec3d hit;

		public Plan(BlockPos support, EnumFacing face) {
			this.support = support;
			this.face = face;
			this.hit = faceCenter(support, face);
		}
	}

	private Place() {
	}

	public static Vec3d faceCenter(BlockPos pos, EnumFacing f) {
		return new Vec3d((double) pos.getX() + 0.5D + (double) f.getFrontOffsetX() * 0.5D,
				(double) pos.getY() + 0.5D + (double) f.getFrontOffsetY() * 0.5D,
				(double) pos.getZ() + 0.5D + (double) f.getFrontOffsetZ() * 0.5D);
	}

	/** first hotbar slot holding this item, or -1 */
	public static int hotbar(Item item) {
		Minecraft mc = Minecraft.getMinecraft();
		for (int i = 0; i < 9; ++i) {
			if (mc.player.inventory.getStackInSlot(i).getItem() == item) {
				return i;
			}
		}
		return -1;
	}

	public static int hotbarBlock(Block block) {
		Minecraft mc = Minecraft.getMinecraft();
		for (int i = 0; i < 9; ++i) {
			ItemStack s = mc.player.inventory.getStackInSlot(i);
			if (s.getItem() instanceof ItemBlock && ((ItemBlock) s.getItem()).getBlock() == block) {
				return i;
			}
		}
		return -1;
	}

	/** right clicking this block opens or switches it instead of placing something against it */
	public static boolean reactsToClick(Block b) {
		return b.hasTileEntity() || b instanceof BlockWorkbench || b instanceof BlockAnvil || b instanceof BlockDoor
				|| b instanceof BlockTrapDoor || b instanceof BlockFenceGate || b instanceof BlockButton
				|| b instanceof BlockLever || b instanceof BlockRedstoneDiode;
	}

	/** how to put a full block at pos by clicking a neighbour's face the player can see, or null */
	public static Plan find(BlockPos pos, double reach) {
		Minecraft mc = Minecraft.getMinecraft();
		if (!mc.world.getBlockState(pos).getBlock().isReplaceable(mc.world, pos)
				|| !mc.world.checkNoEntityCollision(new AxisAlignedBB(pos))) {
			return null;
		}
		Vec3d eyes = mc.player.getPositionEyes(1.0F);
		EnumFacing[] sides = EnumFacing.values();
		for (int i = 0; i < sides.length; ++i) {
			BlockPos n = pos.offset(sides[i]);
			IBlockState s = mc.world.getBlockState(n);
			if (!s.getBlock().canCollideCheck(s, false) || s.getBlock().isReplaceable(mc.world, n)
					|| reactsToClick(s.getBlock())) {
				continue;
			}
			Plan p = new Plan(n, sides[i].getOpposite());
			if (visible(eyes, p) && eyes.squareDistanceTo(p.hit) <= reach * reach) {
				return p;
			}
		}
		return null;
	}

	/** the eyes are on the outer side of the face */
	private static boolean visible(Vec3d eyes, Plan p) {
		return (eyes.xCoord - p.hit.xCoord) * (double) p.face.getFrontOffsetX()
				+ (eyes.yCoord - p.hit.yCoord) * (double) p.face.getFrontOffsetY()
				+ (eyes.zCoord - p.hit.zCoord) * (double) p.face.getFrontOffsetZ() > 0.0D;
	}

	/** right click with a hotbar slot, the slot in the player's hand is restored afterwards */
	public static void click(Plan p, int slot) {
		Minecraft mc = Minecraft.getMinecraft();
		int old = mc.player.inventory.currentItem;
		mc.player.inventory.currentItem = slot;
		mc.playerController.processRightClickBlock(mc.player, mc.world, p.support, p.face, p.hit, EnumHand.MAIN_HAND);
		mc.player.swingArm(EnumHand.MAIN_HAND);
		mc.player.inventory.currentItem = old;
		mc.rightClickDelayTimer = 4;
	}

}
