/*
 * Part of FluxusXP. The behaviour of these modules is adapted to Minecraft 1.12.2 from Wurst7,
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors, https://github.com/Wurst-Imperium/Wurst7
 * Licensed under the GNU General Public License, version 3: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.fluxus.hacks;

import net.fluxus.FluxusClient;
import net.fluxus.module.Category;
import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.ModeSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.util.Place;
import net.fluxus.util.RenderUtil;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.entity.EntityPlayerSP;
import net.fluxus.gui.Theme;
import net.fluxus.util.Targeting;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Enchantments;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

public final class BlockHacks {

	private BlockHacks() {
	}

	public static final class FastPlace extends Mod {
		public FastPlace() {
			super("FastPlace", "Places blocks without the usual delay", Category.PLAYER);
		}

		@Override
		public void onTick() {
			mc.rightClickDelayTimer = 0;
		}
	}

	public static final class FastBreak extends Mod {
		private final BoolSetting delayOnly = add(new BoolSetting("Only remove delay", false));

		public FastBreak() {
			super("FastBreak", "Breaks blocks faster", Category.PLAYER);
		}

		@Override
		public void onTick() {
			mc.playerController.blockHitDelay = 0;
		}

		/** a 1.12.2 server accepts a block as finished from 70% on, the rest is margin for the tick offset */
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
			if (!isEnabled() || mc.player.capabilities.isCreativeMode || FluxusClient.autoEat.isEating()
					|| FluxusClient.autoGapple.isEating()) {
				return;
			}
			IBlockState state = mc.world.getBlockState(pos);
			int held = mc.player.inventory.currentItem;
			ItemStack heldStack = mc.player.inventory.getStackInSlot(held);
			float best = worn(heldStack) ? 1.0F : speed(heldStack, state);
			int slot = -1;
			for (int i = 0; i < 9; ++i) {
				ItemStack s = mc.player.inventory.getStackInSlot(i);
				if (i == held || !swords.get() && s.getItem() instanceof ItemSword || worn(s)) {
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
				mc.player.inventory.currentItem = mine = slot;
			}
		}

		private boolean worn(ItemStack s) {
			return s.isItemStackDamageable() && s.getMaxDamage() - s.getItemDamage() <= repair.getI();
		}

		private static float speed(ItemStack s, IBlockState state) {
			float v = s.getStrVsBlock(state);
			if (v > 1.0F) {
				int eff = EnchantmentHelper.getEnchantmentLevel(Enchantments.EFFICIENCY, s);
				if (eff > 0) {
					v += (float) (eff * eff + 1);
				}
			}
			return v;
		}

		@Override
		public void onTick() {
			if (prev < 0 || mc.playerController.getIsHittingBlock() || mc.gameSettings.keyBindAttack.isKeyDown()) {
				return;
			}
			if (switchBack.get() && mc.player.inventory.currentItem == mine) {
				mc.player.inventory.currentItem = prev;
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
			if (mc.currentScreen != null || !mc.inGameHasFocus) {
				release();
				freshKey = false;
				return;
			}
			if (!freshKey) {
				KeyBinding.setKeyBindState(mc.gameSettings.keyBindAttack.getKeyCode(), false);
				freshKey = true;
				return;
			}
			RayTraceResult hit = mc.objectMouseOver;
			if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
				KeyBinding.setKeyBindState(mc.gameSettings.keyBindAttack.getKeyCode(), true);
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
				MovementHacks.releaseKey(mc.gameSettings.keyBindAttack);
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
		private EnumFacing side;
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
			if (current != null && mc.playerController != null) {
				mc.playerController.resetBlockRemoving();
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
			if (mc.gameSettings.keyBindAttack.isKeyDown()) {
				return;
			}
			Vec3d eyes = mc.player.getPositionEyes(1.0F);
			BlockPos base = new BlockPos(eyes);
			int r = (int) Math.ceil(range.get());
			double rangeSq = range.get() * range.get();
			boolean creative = mc.player.capabilities.isCreativeMode;
			int broken = 0;
			double best = Double.MAX_VALUE;
			for (int y = r; y >= -r; --y) {
				for (int x = -r; x <= r; ++x) {
					for (int z = -r; z <= r; ++z) {
						BlockPos pos = base.add(x, y, z);
						double d = eyes.squareDistanceTo(new Vec3d((double) pos.getX() + 0.5D,
								(double) pos.getY() + 0.5D, (double) pos.getZ() + 0.5D));
						if (d > rangeSq || !wanted(pos)) {
							continue;
						}
						if (creative) {
							if (broken++ < CREATIVE_LIMIT) {
								mc.playerController.clickBlock(pos, facing(eyes, pos));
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
					mc.player.swingArm(EnumHand.MAIN_HAND);
				}
				return;
			}
			if (current == null) {
				if (last != null) {
					mc.playerController.resetBlockRemoving();
				}
				return;
			}
			side = facing(eyes, current);
		}

		@Override
		public void onPreMotion() {
			if (current != null && !mc.player.capabilities.isCreativeMode
					&& !FluxusClient.faceServerSide(faceCenter(current, side))) {
				// another module aims this tick; the block keeps its progress
				waiting = true;
			}
		}

		@Override
		public void onPostMotion() {
			if (current != null && !waiting && !mc.player.capabilities.isCreativeMode && FluxusClient.aimed()
					&& mc.playerController.onPlayerDamageBlock(current, side)) {
				mc.player.swingArm(EnumHand.MAIN_HAND);
			}
		}

		private boolean wanted(BlockPos pos) {
			IBlockState s = mc.world.getBlockState(pos);
			if (!s.getBlock().canCollideCheck(s, false) || s.getBlockHardness(mc.world, pos) < 0.0F) {
				return false;
			}
			if (mode.is("Flat")) {
				return (double) pos.getY() >= mc.player.posY;
			}
			return !mode.is("Smash") || s.getPlayerRelativeBlockHardness(mc.player, mc.world, pos) >= 1.0F;
		}

		@Override
		public void onRender3D(float pt) {
			if (current == null || FluxusClient.freecamActive()) {
				return;
			}
			AxisAlignedBB bb = RenderUtil.toCamera(new AxisAlignedBB(current), pt);
			RenderUtil.begin3D(false);
			try {
				RenderUtil.fill(bb, 1.0F, 0.2F);
				RenderUtil.box(bb, 1.0F, 1.0F, 1.0F, 0.9F);
			} finally {
				RenderUtil.end3D(false);
			}
		}

		@Override
		public String getSuffix() {
			return mode.get();
		}
	}

	static EnumFacing facing(Vec3d eyes, BlockPos pos) {
		EnumFacing best = EnumFacing.UP;
		double bestDist = Double.MAX_VALUE;
		EnumFacing[] all = EnumFacing.values();
		for (int i = 0; i < all.length; ++i) {
			double d = eyes.squareDistanceTo(faceCenter(pos, all[i]));
			if (d < bestDist) {
				bestDist = d;
				best = all[i];
			}
		}
		return best;
	}

	static Vec3d faceCenter(BlockPos pos, EnumFacing f) {
		return new Vec3d((double) pos.getX() + 0.5D + (double) f.getFrontOffsetX() * 0.5D,
				(double) pos.getY() + 0.5D + (double) f.getFrontOffsetY() * 0.5D,
				(double) pos.getZ() + 0.5D + (double) f.getFrontOffsetZ() * 0.5D);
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
		private EnumFacing planFace;
		private Vec3d planHit;

		public ScaffoldWalk() {
			super("ScaffoldWalk", "Places blocks under your feet as you walk", Category.PLAYER);
		}

		@Override
		public void onEnable() {
			lockY = MathHelper.floor(mc.player.posY) - 1;
			cooldown = 0;
		}

		@Override
		public void onDisable() {
			planHit = null;
		}

		@Override
		public void onPreUpdate() {
			planHit = null;
			EntityPlayerSP p = mc.player;
			boolean jumping = mc.currentScreen == null && mc.gameSettings.keyBindJump.isKeyDown();
			if (tower.get() && jumping) {
				p.clearJumpDelay();
			}
			if (cooldown > 0) {
				--cooldown;
				return;
			}
			if (pauseSneak.get() && p.isSneaking()) {
				return;
			}
			slot = chooseSlot();
			if (slot < 0) {
				return;
			}
			int feet = MathHelper.floor(p.posY) - 1;
			if (jumping || p.onGround) {
				// the height of the last ground you stood on; jumping starts a new level
				lockY = feet;
			}
			int y = keepY.get() ? Math.min(lockY, feet) : feet;
			BlockPos c = new BlockPos(p.posX, (double) y, p.posZ);
			if (replaceable(c)) {
				plan(c);
			}
		}

		/** find a way to fill c, directly or through a neighbour that can be placed first */
		private void plan(BlockPos c) {
			if (support(c)) {
				return;
			}
			EnumFacing[] sides = EnumFacing.values();
			for (int i = 0; i < sides.length; ++i) {
				if (sides[i] != EnumFacing.UP && support(c.offset(sides[i]))) {
					return;
				}
			}
			for (int i = 0; i < sides.length; ++i) {
				for (int j = i + 1; j < sides.length; ++j) {
					if (sides[i].getOpposite() != sides[j] && sides[i] != EnumFacing.UP && sides[j] != EnumFacing.UP
							&& support(c.offset(sides[i]).offset(sides[j]))) {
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
			Vec3d eyes = mc.player.getPositionEyes(1.0F);
			EnumFacing[] sides = EnumFacing.values();
			for (int i = 0; i < sides.length; ++i) {
				BlockPos n = pos.offset(sides[i]);
				EnumFacing face = sides[i].getOpposite();
				// the clicked side has to face the player
				if (eyes.squareDistanceTo(mid(pos)) >= eyes.squareDistanceTo(mid(n))) {
					continue;
				}
				IBlockState s = mc.world.getBlockState(n);
				if (!s.getBlock().canCollideCheck(s, false) || s.getMaterial().isReplaceable()
						|| Place.reactsToClick(s.getBlock())) {
					continue;
				}
				Vec3d hit = faceCenter(n, face);
				if (eyes.squareDistanceTo(hit) > 18.0625D) {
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
			int old = mc.player.inventory.currentItem;
			mc.player.inventory.currentItem = slot;
			mc.playerController.processRightClickBlock(mc.player, mc.world, planSupport, planFace, planHit,
					EnumHand.MAIN_HAND);
			if (swing.get()) {
				mc.player.swingArm(EnumHand.MAIN_HAND);
			}
			mc.player.inventory.currentItem = old;
			mc.rightClickDelayTimer = 4;
			cooldown = delay.getI();
			planHit = null;
		}

		private boolean usable(ItemStack s) {
			if (s.func_190926_b() || !(s.getItem() instanceof ItemBlock)) {
				return false;
			}
			Block b = ((ItemBlock) s.getItem()).getBlock();
			return b.getDefaultState().isFullCube() && !b.hasTileEntity() && !(b instanceof BlockFalling);
		}

		private int chooseSlot() {
			int best = -1;
			int bestCount = 0;
			for (int i = 0; i < 9; ++i) {
				ItemStack s = mc.player.inventory.getStackInSlot(i);
				if (!usable(s)) {
					continue;
				}
				if (pick.is("First slot")) {
					return i;
				}
				if (s.func_190916_E() > bestCount) {
					best = i;
					bestCount = s.func_190916_E();
				}
			}
			return best;
		}

		private int blockCount() {
			int n = 0;
			for (int i = 0; i < 9; ++i) {
				ItemStack s = mc.player.inventory.getStackInSlot(i);
				if (usable(s)) {
					n += s.func_190916_E();
				}
			}
			return n;
		}

		@Override
		public void onRender2D(int width, int height) {
			if (!counter.get() || mc.currentScreen != null) {
				return;
			}
			int n = blockCount();
			String text = n == 0 ? "No blocks" : n + " blocks";
			int w = mc.fontRendererObj.getStringWidth(text);
			mc.fontRendererObj.drawStringWithShadow(text, (float) (width / 2 - w / 2), (float) (height / 2 + 14),
					n == 0 ? Theme.TEXT_DIM : Theme.TEXT);
		}

		@Override
		public String getSuffix() {
			return keepY.get() ? "Keep height" : null;
		}

		private boolean replaceable(BlockPos pos) {
			return mc.world.getBlockState(pos).getMaterial().isReplaceable();
		}

		private static Vec3d mid(BlockPos p) {
			return new Vec3d((double) p.getX() + 0.5D, (double) p.getY() + 0.5D, (double) p.getZ() + 0.5D);
		}
	}

}
