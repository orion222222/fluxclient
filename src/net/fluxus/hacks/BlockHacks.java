/*
 * Part of FluxusXP. The behaviour of these modules is adapted to Minecraft 26.2 from Wurst7,
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors, https://github.com/Wurst-Imperium/Wurst7
 * Licensed under the GNU General Public License, version 3: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.fluxus.hacks;

import net.fluxus.FluxusClient;
import net.fluxus.gui.Pen;
import net.fluxus.gui.Theme;
import net.fluxus.module.Category;
import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.ModeSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.util.Draw;
import net.fluxus.util.MoveUtil;
import net.fluxus.util.Place;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class BlockHacks {

	private BlockHacks() {
	}

	public static final class FastBreak extends Mod {
		private final BoolSetting delayOnly = add(new BoolSetting("Only remove delay", false));

		public FastBreak() {
			super("FastBreak", "Breaks blocks faster", Category.PLAYER);
		}

		@Override
		public void onTick() {
			mc.gameMode.destroyDelay = 0;
		}

		/** a 26.2 server accepts a block as finished from 70% on, the rest is margin for the tick offset */
		public float threshold() {
			return delayOnly.get() ? 1.0F : 0.78F;
		}
	}

	public static final class AutoTool extends Mod {
		private final BoolSetting swords = add(new BoolSetting("Use swords", false));
		private final NumSetting repair = add(new NumSetting("Repair mode (uses left)", 0.0D, 0.0D, 100.0D, 1.0D));
		private final BoolSetting switchBack = add(new BoolSetting("Switch back", false));
		private int prev = -1;
		private int mine = -1;

		public AutoTool() {
			super("AutoTool", "Switches to the fastest tool when you break a block", Category.PLAYER);
		}

		public void equip(BlockPos pos) {
			if (!isEnabled() || mc.player.getAbilities().instabuild || FluxusClient.autoEat.isEating()
					|| FluxusClient.autoGapple.isEating()) {
				return;
			}
			BlockState state = mc.level.getBlockState(pos);
			int held = mc.player.getInventory().getSelectedSlot();
			ItemStack heldStack = mc.player.getInventory().getItem(held);
			float best = worn(heldStack) ? 1.0F : speed(heldStack, state);
			int slot = -1;
			for (int i = 0; i < 9; ++i) {
				ItemStack s = mc.player.getInventory().getItem(i);
				if (i == held || !swords.get() && s.is(ItemTags.SWORDS) || worn(s)) {
					continue;
				}
				float v = speed(s, state);
				if (v > best) {
					best = v;
					slot = i;
				}
			}
			if (slot >= 0) {
				if (prev < 0) {
					prev = held;
				}
				mine = slot;
				mc.player.getInventory().setSelectedSlot(slot);
			}
		}

		private boolean worn(ItemStack s) {
			return s.isDamageableItem() && s.getMaxDamage() - s.getDamageValue() <= repair.getI();
		}

		private static float speed(ItemStack s, BlockState state) {
			float v = s.getDestroySpeed(state);
			if (v > 1.0F) {
				int eff = CombatHacks.level(s, Enchantments.EFFICIENCY);
				if (eff > 0) {
					v += (float) (eff * eff + 1);
				}
			}
			return v;
		}

		@Override
		public void onTick() {
			if (prev < 0 || mc.gameMode.isDestroying() || mc.options.keyAttack.isDown()) {
				return;
			}
			if (switchBack.get() && mc.player.getInventory().getSelectedSlot() == mine) {
				mc.player.getInventory().setSelectedSlot(prev);
			}
			prev = -1;
		}

		@Override
		public void onDisable() {
			prev = -1;
		}

		@Override
		public void onNewPlayer() {
			prev = -1;
		}
	}

	public static final class AutoMine extends Mod {
		private boolean holding;
		/** the game ignores the attack key after a menu until it has been up for one tick */
		private boolean freshKey;

		public AutoMine() {
			super("AutoMine", "Keeps mining whatever block you look at", Category.PLAYER);
			sessionOnly = true;
		}

		@Override
		public void onEnable() {
			freshKey = false;
			FluxusClient.disable("Nuker");
		}

		@Override
		public void onTick() {
			if (mc.gui.screen() != null || !mc.mouseHandler.isMouseGrabbed()) {
				release();
				freshKey = false;
				return;
			}
			if (!freshKey) {
				mc.options.keyAttack.setDown(false);
				freshKey = true;
				return;
			}
			if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK) {
				mc.options.keyAttack.setDown(true);
				holding = true;
			} else {
				release();
			}
		}

		@Override
		public void onDisable() {
			release();
		}

		private void release() {
			if (holding) {
				MoveUtil.release(mc.options.keyAttack);
				holding = false;
			}
		}
	}

	public static final class Nuker extends Mod {
		/** blocks per tick in creative mode */
		private static final int CREATIVE_LIMIT = 24;
		private final NumSetting range = add(new NumSetting("Range", 5.0D, 1.0D, 6.0D, 0.05D));
		private final ModeSetting mode = add(new ModeSetting("Mode", new String[] { "Normal", "Flat", "Smash" }, 0));
		private BlockPos current;
		private Direction side;
		private boolean waiting;

		public Nuker() {
			super("Nuker", "Breaks the blocks around you", Category.PLAYER);
			sessionOnly = true;
		}

		@Override
		public void onEnable() {
			FluxusClient.disable("AutoMine");
		}

		@Override
		public void onDisable() {
			if (current != null && mc.gameMode != null) {
				mc.gameMode.stopDestroyBlock();
			}
			current = null;
		}

		public boolean isBreaking() {
			return isEnabled() && current != null;
		}

		@Override
		public void onPreUpdate() {
			BlockPos last = current;
			current = null;
			waiting = false;
			if (mc.options.keyAttack.isDown()) {
				return;
			}
			Vec3 eyes = mc.player.getEyePosition();
			BlockPos base = BlockPos.containing(eyes);
			int r = (int) Math.ceil(range.get());
			double rangeSq = range.get() * range.get();
			boolean creative = mc.player.getAbilities().instabuild;
			int broken = 0;
			double best = Double.MAX_VALUE;
			for (int y = r; y >= -r; --y) {
				for (int x = -r; x <= r; ++x) {
					for (int z = -r; z <= r; ++z) {
						BlockPos pos = base.offset(x, y, z);
						double d = eyes.distanceToSqr(new Vec3((double) pos.getX() + 0.5D,
								(double) pos.getY() + 0.5D, (double) pos.getZ() + 0.5D));
						if (d > rangeSq || !wanted(pos)) {
							continue;
						}
						if (creative) {
							if (broken++ < CREATIVE_LIMIT) {
								mc.gameMode.startDestroyBlock(pos, facing(eyes, pos));
								current = pos;
							}
							continue;
						}
						// finish the block that was started first
						double score = pos.equals(last) ? -1.0D : d;
						if (score < best) {
							best = score;
							current = pos;
						}
					}
				}
			}
			if (creative) {
				if (broken > 0) {
					mc.player.swing(InteractionHand.MAIN_HAND);
				}
				return;
			}
			if (current == null) {
				if (last != null) {
					mc.gameMode.stopDestroyBlock();
				}
				return;
			}
			side = facing(eyes, current);
		}

		@Override
		public void onPreMotion() {
			if (current != null && !mc.player.getAbilities().instabuild
					&& !FluxusClient.faceServerSide(faceCenter(current, side))) {
				// another module aims this tick; the block keeps its progress
				waiting = true;
			}
		}

		@Override
		public void onPostMotion() {
			if (current != null && !waiting && !mc.player.getAbilities().instabuild && FluxusClient.aimed()
					&& mc.gameMode.continueDestroyBlock(current, side)) {
				mc.player.swing(InteractionHand.MAIN_HAND);
			}
		}

		private boolean wanted(BlockPos pos) {
			BlockState s = mc.level.getBlockState(pos);
			if (s.isAir() || s.getShape(mc.level, pos).isEmpty() || s.getDestroySpeed(mc.level, pos) < 0.0F) {
				return false;
			}
			if (mode.is("Flat")) {
				return (double) pos.getY() >= mc.player.getY();
			}
			return !mode.is("Smash") || s.getDestroyProgress(mc.player, mc.level, pos) >= 1.0F;
		}

		@Override
		public void onRender3D(float pt) {
			if (current == null || FluxusClient.freecamActive()) {
				return;
			}
			Draw.box(new AABB(current), 0xE6FFFFFF, 0x33FFFFFF);
		}

		@Override
		public String getSuffix() {
			return mode.get();
		}
	}

	static Direction facing(Vec3 eyes, BlockPos pos) {
		Direction best = Direction.UP;
		double bestDist = Double.MAX_VALUE;
		Direction[] all = Direction.values();
		for (int i = 0; i < all.length; ++i) {
			double d = eyes.distanceToSqr(faceCenter(pos, all[i]));
			if (d < bestDist) {
				bestDist = d;
				best = all[i];
			}
		}
		return best;
	}

	static Vec3 faceCenter(BlockPos pos, Direction f) {
		return new Vec3((double) pos.getX() + 0.5D + (double) f.getStepX() * 0.5D,
				(double) pos.getY() + 0.5D + (double) f.getStepY() * 0.5D,
				(double) pos.getZ() + 0.5D + (double) f.getStepZ() * 0.5D);
	}

	public static final class ScaffoldWalk extends Mod {
		private final BoolSetting tower = add(new BoolSetting("Tower", true)
				.describe("Hold jump to build straight up. Removes the jump delay so it keeps climbing."));
		private final BoolSetting keepY = add(new BoolSetting("Keep height", false)
				.describe("Builds at the height of the last ground you stood on, so a bridge stays level. Jumping starts a new level."));
		private final BoolSetting rotate = add(new BoolSetting("Rotate", true)
				.describe("Looks at the block face server-side for the placement. Your own view does not move."));
		private final ModeSetting pick = add(new ModeSetting("Block choice", new String[] { "Largest stack", "First slot" }, 0)
				.describe("Which hotbar block to use. Gravity blocks, chests and partial blocks are skipped."));
		private final NumSetting delay = add(new NumSetting("Delay (ticks)", 0.0D, 0.0D, 6.0D, 1.0D)
				.describe("Ticks to wait between two placements."));
		private final BoolSetting swing = add(new BoolSetting("Swing", true));
		private final BoolSetting pauseSneak = add(new BoolSetting("Pause while sneaking", false));
		private final BoolSetting counter = add(new BoolSetting("Block counter", true)
				.describe("Shows how many usable blocks the hotbar holds under the crosshair."));

		private int lockY;
		private int cooldown;
		private int slot = -1;
		private BlockPos planSupport;
		private Direction planFace;
		private Vec3 planHit;

		public ScaffoldWalk() {
			super("ScaffoldWalk", "Places blocks under your feet as you walk", Category.PLAYER);
		}

		@Override
		public void onEnable() {
			lockY = Mth.floor(mc.player.getY()) - 1;
			cooldown = 0;
		}

		@Override
		public void onDisable() {
			planHit = null;
		}

		@Override
		public void onPreUpdate() {
			planHit = null;
			LocalPlayer p = mc.player;
			boolean jumping = mc.gui.screen() == null && mc.options.keyJump.isDown();
			if (tower.get() && jumping) {
				p.fluxusClearJumpDelay();
			}
			if (cooldown > 0) {
				--cooldown;
				return;
			}
			if (pauseSneak.get() && p.isShiftKeyDown()) {
				return;
			}
			slot = chooseSlot();
			if (slot < 0) {
				return;
			}
			int feet = Mth.floor(p.getY()) - 1;
			if (jumping || p.onGround()) {
				// the height of the last ground you stood on; jumping starts a new level
				lockY = feet;
			}
			int y = keepY.get() ? Math.min(lockY, feet) : feet;
			BlockPos c = BlockPos.containing(p.getX(), (double) y, p.getZ());
			if (replaceable(c)) {
				plan(c);
			}
		}

		/** find a way to fill c, directly or through a neighbour that can be placed first */
		private void plan(BlockPos c) {
			if (support(c)) {
				return;
			}
			Direction[] sides = Direction.values();
			for (int i = 0; i < sides.length; ++i) {
				if (sides[i] != Direction.UP && support(c.relative(sides[i]))) {
					return;
				}
			}
			for (int i = 0; i < sides.length; ++i) {
				for (int j = i + 1; j < sides.length; ++j) {
					if (sides[i].getOpposite() != sides[j] && sides[i] != Direction.UP && sides[j] != Direction.UP
							&& support(c.relative(sides[i]).relative(sides[j]))) {
						return;
					}
				}
			}
		}

		/** remembers a placement at pos against a visible solid neighbour; false if there is none */
		private boolean support(BlockPos pos) {
			if (!replaceable(pos)) {
				return false;
			}
			Vec3 eyes = mc.player.getEyePosition();
			Direction[] sides = Direction.values();
			for (int i = 0; i < sides.length; ++i) {
				BlockPos n = pos.relative(sides[i]);
				Direction face = sides[i].getOpposite();
				// the clicked side has to face the player
				if (eyes.distanceToSqr(mid(pos)) >= eyes.distanceToSqr(mid(n))) {
					continue;
				}
				BlockState s = mc.level.getBlockState(n);
				if (s.isAir() || s.canBeReplaced() || s.getShape(mc.level, n).isEmpty()
						|| Place.reactsToClick(s.getBlock())) {
					continue;
				}
				Vec3 hit = faceCenter(n, face);
				if (eyes.distanceToSqr(hit) > 18.0625D) {
					continue;
				}
				planSupport = n;
				planFace = face;
				planHit = hit;
				return true;
			}
			return false;
		}

		@Override
		public void onPreMotion() {
			if (planHit != null && rotate.get() && !FluxusClient.faceServerSide(planHit)) {
				planHit = null;
			}
		}

		@Override
		public void onPostMotion() {
			if (planHit == null || slot < 0 || rotate.get() && !FluxusClient.aimed()) {
				return;
			}
			int old = mc.player.getInventory().getSelectedSlot();
			mc.player.getInventory().setSelectedSlot(slot);
			Place.use(planSupport, planFace, planHit, InteractionHand.MAIN_HAND);
			if (swing.get()) {
				mc.player.swing(InteractionHand.MAIN_HAND);
			}
			mc.player.getInventory().setSelectedSlot(old);
			mc.rightClickDelay = 4;
			cooldown = delay.getI();
			planHit = null;
		}

		private boolean usable(ItemStack s) {
			if (s.isEmpty() || !(s.getItem() instanceof BlockItem)) {
				return false;
			}
			Block b = ((BlockItem) s.getItem()).getBlock();
			return b.defaultBlockState().isCollisionShapeFullBlock(mc.level, BlockPos.ZERO) && !(b instanceof EntityBlock)
					&& !(b instanceof Fallable);
		}

		private int chooseSlot() {
			int best = -1;
			int bestCount = 0;
			for (int i = 0; i < 9; ++i) {
				ItemStack s = mc.player.getInventory().getItem(i);
				if (!usable(s)) {
					continue;
				}
				if (pick.is("First slot")) {
					return i;
				}
				if (s.getCount() > bestCount) {
					best = i;
					bestCount = s.getCount();
				}
			}
			return best;
		}

		private int blockCount() {
			int n = 0;
			for (int i = 0; i < 9; ++i) {
				ItemStack s = mc.player.getInventory().getItem(i);
				if (usable(s)) {
					n += s.getCount();
				}
			}
			return n;
		}

		@Override
		public void onRender2D(int width, int height) {
			if (!counter.get() || mc.gui.screen() != null) {
				return;
			}
			int n = blockCount();
			String text = n == 0 ? "No blocks" : n + " blocks";
			int w = Pen.get().getStringWidth(text);
			Pen.get().drawStringWithShadow(text, (float) (width / 2 - w / 2), (float) (height / 2 + 14),
					n == 0 ? Theme.TEXT_DIM : Theme.TEXT);
		}

		@Override
		public String getSuffix() {
			return keepY.get() ? "Keep height" : null;
		}

		private boolean replaceable(BlockPos pos) {
			return mc.level.getBlockState(pos).canBeReplaced();
		}

		private static Vec3 mid(BlockPos p) {
			return new Vec3((double) p.getX() + 0.5D, (double) p.getY() + 0.5D, (double) p.getZ() + 0.5D);
		}
	}

}
