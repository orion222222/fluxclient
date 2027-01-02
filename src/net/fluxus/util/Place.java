package net.fluxus.util;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Finds a face to click for a block placement and performs the click. */
public final class Place {

	/** click this face of this block, at this point */
	public static final class Plan {
		public final BlockPos support;
		public final Direction face;
		public final Vec3 hit;

		public Plan(BlockPos support, Direction face) {
			this.support = support;
			this.face = face;
			this.hit = faceCenter(support, face);
		}
	}

	private Place() {
	}

	public static Vec3 faceCenter(BlockPos pos, Direction f) {
		return new Vec3((double) pos.getX() + 0.5D + (double) f.getStepX() * 0.5D,
				(double) pos.getY() + 0.5D + (double) f.getStepY() * 0.5D,
				(double) pos.getZ() + 0.5D + (double) f.getStepZ() * 0.5D);
	}

	/** first hotbar slot holding this item, or -1 */
	public static int hotbar(Item item) {
		Minecraft mc = Minecraft.getInstance();
		for (int i = 0; i < 9; ++i) {
			if (mc.player.getInventory().getItem(i).getItem() == item) {
				return i;
			}
		}
		return -1;
	}

	public static int hotbarBlock(Block block) {
		Minecraft mc = Minecraft.getInstance();
		for (int i = 0; i < 9; ++i) {
			ItemStack s = mc.player.getInventory().getItem(i);
			if (s.getItem() instanceof BlockItem && ((BlockItem) s.getItem()).getBlock() == block) {
				return i;
			}
		}
		return -1;
	}

	/** right clicking this block opens or switches it instead of placing something against it */
	public static boolean reactsToClick(Block b) {
		return b instanceof EntityBlock || b instanceof CraftingTableBlock || b instanceof AnvilBlock
				|| b instanceof DoorBlock || b instanceof TrapDoorBlock || b instanceof FenceGateBlock
				|| b instanceof ButtonBlock || b instanceof LeverBlock || b instanceof DiodeBlock;
	}

	/** how to put a full block at pos by clicking a neighbour's face the player can see, or null */
	public static Plan find(BlockPos pos, double reach) {
		Minecraft mc = Minecraft.getInstance();
		if (!mc.level.getBlockState(pos).canBeReplaced() || occupied(pos)) {
			return null;
		}
		Vec3 eyes = mc.player.getEyePosition();
		Direction[] sides = Direction.values();
		for (int i = 0; i < sides.length; ++i) {
			BlockPos n = pos.relative(sides[i]);
			BlockState s = mc.level.getBlockState(n);
			if (s.isAir() || s.canBeReplaced() || s.getShape(mc.level, n).isEmpty() || reactsToClick(s.getBlock())) {
				continue;
			}
			Plan p = new Plan(n, sides[i].getOpposite());
			if (visible(eyes, p) && eyes.distanceToSqr(p.hit) <= reach * reach) {
				return p;
			}
		}
		return null;
	}

	/** something that blocks building stands there */
	static boolean occupied(BlockPos pos) {
		Minecraft mc = Minecraft.getInstance();
		for (Entity e : mc.level.getEntities(null, new AABB(pos))) {
			if (e.blocksBuilding && !e.isRemoved()) {
				return true;
			}
		}
		return false;
	}

	/** right click on a face of a block with what is in that hand */
	public static void use(BlockPos support, Direction face, Vec3 hit, InteractionHand hand) {
		Minecraft mc = Minecraft.getInstance();
		mc.gameMode.useItemOn(mc.player, hand, new BlockHitResult(hit, face, support, false));
	}

	/** the eyes are on the outer side of the face */
	private static boolean visible(Vec3 eyes, Plan p) {
		return (eyes.x - p.hit.x) * (double) p.face.getStepX()
				+ (eyes.y - p.hit.y) * (double) p.face.getStepY()
				+ (eyes.z - p.hit.z) * (double) p.face.getStepZ() > 0.0D;
	}

	/** right click with a hotbar slot, the slot in the player's hand is restored afterwards */
	public static void click(Plan p, int slot) {
		Minecraft mc = Minecraft.getInstance();
		int old = mc.player.getInventory().getSelectedSlot();
		mc.player.getInventory().setSelectedSlot(slot);
		use(p.support, p.face, p.hit, InteractionHand.MAIN_HAND);
		mc.player.swing(InteractionHand.MAIN_HAND);
		mc.player.getInventory().setSelectedSlot(old);
		mc.rightClickDelay = 4;
	}

}
