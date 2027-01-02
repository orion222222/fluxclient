/*
 * Part of FluxusXP. The behaviour of these modules is adapted to Minecraft 1.12.2 from Wurst7,
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors, https://github.com/Wurst-Imperium/Wurst7
 * Licensed under the GNU General Public License, version 3: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.fluxus.hacks;

import java.util.List;

import net.fluxus.FluxusClient;
import net.fluxus.module.Category;
import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.util.MoveUtil;
import net.lax1dude.eaglercraft.EaglercraftRandom;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockWorkbench;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.gui.inventory.GuiShulkerBox;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;

/** Item handling and everything that fits nowhere else. */
public final class ItemHacks {

	private ItemHacks() {
	}

	public static final class AutoEat extends Mod {
		private final NumSetting target = add(new NumSetting("Target hunger", 10.0D, 0.0D, 10.0D, 0.5D));
		private final NumSetting min = add(new NumSetting("Min hunger", 6.5D, 0.0D, 10.0D, 0.5D));
		private final NumSetting injured = add(new NumSetting("Injured hunger", 10.0D, 0.0D, 10.0D, 0.5D));
		private final NumSetting injury = add(new NumSetting("Injury threshold", 1.5D, 0.5D, 10.0D, 0.5D));
		private final BoolSetting walking = add(new BoolSetting("Eat while walking", false));
		private final BoolSetting risky = add(new BoolSetting("Allow harmful food", false));
		private int oldSlot = -1;

		public AutoEat() {
			super("AutoEat", "Eats food from your hotbar when you are hungry", Category.PLAYER);
		}

		public boolean isEating() {
			return oldSlot >= 0;
		}

		@Override
		public void onDisable() {
			stop();
		}

		@Override
		public void onTick() {
			if (!shouldEat()) {
				stop();
				return;
			}
			int food = mc.player.getFoodStats().getFoodLevel();
			boolean hurt = (double) mc.player.getHealth() < (double) mc.player.getMaxHealth() - injury.get() * 2.0D;
			if (hurt && food < (int) (injured.get() * 2.0D) || food < (int) (min.get() * 2.0D)) {
				eat(-1);
			} else if (food < (int) (target.get() * 2.0D)) {
				eat((int) (target.get() * 2.0D) - food);
			} else {
				stop();
			}
		}

		private void eat(int maxPoints) {
			int slot = -1;
			float best = -1.0F;
			for (int i = 0; i < 9; ++i) {
				ItemStack s = mc.player.inventory.getStackInSlot(i);
				// golden apples are left for AutoGapple
				if (!(s.getItem() instanceof ItemFood) || s.getItem() == Items.GOLDEN_APPLE
						|| !risky.get() && harmful(s)) {
					continue;
				}
				ItemFood f = (ItemFood) s.getItem();
				if (maxPoints >= 0 && f.getHealAmount(s) > maxPoints) {
					continue;
				}
				float sat = (float) f.getHealAmount(s) * f.getSaturationModifier(s);
				if (sat > best) {
					best = sat;
					slot = i;
				}
			}
			if (slot < 0) {
				stop();
				return;
			}
			if (oldSlot < 0) {
				oldSlot = mc.player.inventory.currentItem;
			}
			mc.player.inventory.currentItem = slot;
			KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(), true);
			if (!mc.player.isHandActive()) {
				mc.playerController.processRightClick(mc.player, mc.world, EnumHand.MAIN_HAND);
			}
		}

		private static boolean harmful(ItemStack s) {
			return s.getItem() == Items.ROTTEN_FLESH || s.getItem() == Items.SPIDER_EYE
					|| s.getItem() == Items.POISONOUS_POTATO || s.getItem() == Items.CHICKEN
					|| s.getItem() == Items.CHORUS_FRUIT
					|| s.getItem() == Items.FISH && s.getMetadata() == 3;
		}

		private boolean shouldEat() {
			if (FluxusClient.autoGapple.isEating() || mc.player.capabilities.isCreativeMode || !mc.player.canEat(false) || mc.currentScreen != null
					|| mc.player.getHealth() <= 0.0F || !walking.get() && MoveUtil.isMoving(mc.player)) {
				return false;
			}
			RayTraceResult hit = mc.objectMouseOver;
			if (hit == null) {
				return true;
			}
			if (hit.entityHit != null) {
				return !(hit.entityHit instanceof EntityVillager) && !(hit.entityHit instanceof EntityTameable);
			}
			if (hit.typeOfHit == RayTraceResult.Type.BLOCK) {
				net.minecraft.block.Block b = mc.world.getBlockState(hit.getBlockPos()).getBlock();
				return !(b instanceof BlockContainer) && !(b instanceof BlockWorkbench);
			}
			return true;
		}

		void stop() {
			if (oldSlot < 0) {
				return;
			}
			// keeps the key down if you are really holding it
			MovementHacks.releaseKey(mc.gameSettings.keyBindUseItem);
			if (mc.player != null) {
				mc.player.inventory.currentItem = oldSlot;
			}
			oldSlot = -1;
		}
	}

	public static final class AutoSteal extends Mod {
		private final NumSetting delay = add(new NumSetting("Delay (ticks)", 2.0D, 0.0D, 10.0D, 1.0D));
		private final BoolSetting reverse = add(new BoolSetting("Reverse order", false));
		private final BoolSetting realOnly = add(new BoolSetting("Skip server menus", true)
				.describe("Leaves windows with their own title alone: server selectors, shops and renamed chests."));
		private int timer;

		public AutoSteal() {
			super("AutoSteal", "Takes everything out of the chests and shulker boxes you open", Category.PLAYER);
		}

		@Override
		public void onTick() {
			if (!(mc.currentScreen instanceof GuiChest) && !(mc.currentScreen instanceof GuiShulkerBox)) {
				timer = 4;
				return;
			}
			if (timer > 0) {
				--timer;
				return;
			}
			if (realOnly.get() && mc.currentScreen instanceof GuiChest && !plain(((GuiChest) mc.currentScreen).title())) {
				return;
			}
			Container c = mc.player.openContainer;
			int size = c.inventorySlots.size() - 36;
			for (int i = 0; i < size; ++i) {
				int slot = reverse.get() ? size - 1 - i : i;
				if (c.inventorySlots.get(slot).getHasStack() && fits(c.inventorySlots.get(slot).getStack())) {
					FluxusClient.click(slot, 0, ClickType.QUICK_MOVE);
					timer = delay.getI();
					return;
				}
			}
		}

		private static final String[] TITLES = { "container.chest", "container.chestDouble", "container.enderchest",
				"container.minecart", "entity.MinecartChest.name" };

		private static boolean plain(String title) {
			for (int i = 0; i < TITLES.length; ++i) {
				if (title.equals(I18n.format(TITLES[i]))) {
					return true;
				}
			}
			return title.equals("Chest") || title.equals("Large Chest") || title.equals("Ender Chest");
		}

		private boolean fits(ItemStack s) {
			if (mc.player.inventory.getFirstEmptyStack() >= 0) {
				return true;
			}
			for (int i = 0; i < 36; ++i) {
				ItemStack o = mc.player.inventory.getStackInSlot(i);
				if (o.isStackable() && o.isItemEqual(s) && ItemStack.areItemStackTagsEqual(o, s)
						&& o.func_190916_E() < o.getMaxStackSize()) {
					return true;
				}
			}
			return false;
		}
	}

	public static final class AutoFish extends Mod {
		private final NumSetting range = add(new NumSetting("Valid range", 1.5D, 0.25D, 8.0D, 0.25D));
		private final NumSetting catchDelay = add(new NumSetting("Catch delay", 0.0D, 0.0D, 60.0D, 1.0D));
		private final NumSetting retry = add(new NumSetting("Retry delay", 15.0D, 0.0D, 100.0D, 1.0D));
		private final NumSetting patience = add(new NumSetting("Patience (s)", 60.0D, 10.0D, 120.0D, 1.0D));
		private int cast;
		private int reel;
		private boolean bite;

		public AutoFish() {
			super("AutoFish", "Casts and reels in your fishing rod for you", Category.PLAYER);
		}

		@Override
		public void onEnable() {
			cast = reel = 0;
			bite = false;
		}

		@Override
		public void onNewPlayer() {
			onEnable();
		}

		/** a splash sound next to our bobber means something is biting */
		public void onSplash(double x, double z) {
			if (isEnabled() && fishing()
					&& Math.max(Math.abs(x - mc.player.fishEntity.posX), Math.abs(z - mc.player.fishEntity.posZ)) <= range
							.get()) {
				bite = true;
			}
		}

		private boolean fishing() {
			return mc.player != null && mc.player.fishEntity != null && !mc.player.fishEntity.isDead;
		}

		@Override
		public void onTick() {
			if (cast > 0) {
				--cast;
			}
			if (reel > 0) {
				--reel;
			}
			// eating needs the hand
			if (mc.currentScreen != null || FluxusClient.autoEat.isEating() || FluxusClient.autoGapple.isEating()
					|| !holdRod()) {
				return;
			}
			if (!fishing()) {
				if (cast > 0) {
					return;
				}
				reel = 20 * patience.getI();
				bite = false;
				use();
				// the bobber needs a moment to come back from the server
				cast = Math.max(10, retry.getI());
				return;
			}
			if (bite || mc.player.fishEntity.caughtEntity != null) {
				reel = Math.min(reel, catchDelay.getI());
				bite = false;
			}
			if (reel == 0) {
				use();
				reel = cast = retry.getI();
			}
		}

		private boolean holdRod() {
			if (mc.player.getHeldItemMainhand().getItem() == Items.FISHING_ROD) {
				return true;
			}
			for (int i = 0; i < 9; ++i) {
				if (mc.player.inventory.getStackInSlot(i).getItem() == Items.FISHING_ROD) {
					mc.player.inventory.currentItem = i;
					return true;
				}
			}
			return false;
		}

		private void use() {
			mc.playerController.processRightClick(mc.player, mc.world, EnumHand.MAIN_HAND);
			mc.player.swingArm(EnumHand.MAIN_HAND);
		}
	}

	public static final class Replenish extends Mod {
		private final NumSetting below = add(new NumSetting("Refill below", 16.0D, 1.0D, 63.0D, 1.0D)
				.describe("Refills a hotbar stack once it has this many items or fewer."));
		private final NumSetting delay = add(new NumSetting("Delay (ticks)", 2.0D, 0.0D, 20.0D, 1.0D));
		private int timer;

		public Replenish() {
			super("Replenish", "Refills hotbar stacks from your inventory", Category.PLAYER);
		}

		@Override
		public void onTick() {
			if (timer > 0) {
				--timer;
				return;
			}
			if (mc.currentScreen != null || !FluxusClient.ownInventory()
					|| !mc.player.inventory.getItemStack().func_190926_b()) {
				return;
			}
			for (int i = 0; i < 9; ++i) {
				ItemStack s = mc.player.inventory.getStackInSlot(i);
				if (s.func_190926_b() || !s.isStackable() || s.func_190916_E() >= s.getMaxStackSize()
						|| s.func_190916_E() > below.getI()) {
					continue;
				}
				for (int j = 9; j < 36; ++j) {
					ItemStack o = mc.player.inventory.getStackInSlot(j);
					if (!o.func_190926_b() && o.isItemEqual(s) && ItemStack.areItemStackTagsEqual(o, s)) {
						// pick up, put down on the hotbar stack, return what did not fit
						FluxusClient.click(j, 0, ClickType.PICKUP);
						FluxusClient.click(36 + i, 0, ClickType.PICKUP);
						if (!mc.player.inventory.getItemStack().func_190926_b()) {
							FluxusClient.click(j, 0, ClickType.PICKUP);
						}
						timer = delay.getI();
						return;
					}
				}
			}
		}
	}

	public static final class AutoRespawn extends Mod {
		private int cooldown;

		public AutoRespawn() {
			super("AutoRespawn", "Respawns you as soon as you die", Category.MISC);
		}

		@Override
		public void onTick() {
			if (cooldown > 0) {
				--cooldown;
			} else if (mc.currentScreen instanceof GuiGameOver) {
				mc.player.respawnPlayer();
				cooldown = 10;
			}
		}
	}

	public static final class TimerHack extends Mod {
		private final NumSetting speed = add(new NumSetting("Speed", 2.0D, 0.1D, 20.0D, 0.1D)
				.describe("Game-speed multiplier. Above ~1.2 most anti-cheats flag it."));

		public TimerHack() {
			super("Timer", "Changes the speed of almost everything", Category.MISC);
			sessionOnly = true;
		}

		public float speed() {
			return speed.getF();
		}

		@Override
		public String getSuffix() {
			return speed.display() + "x";
		}
	}

	public static final class AntiAFK extends Mod {
		private final NumSetting range = add(new NumSetting("Range", 1.0D, 1.0D, 16.0D, 1.0D));
		private final NumSetting wait = add(new NumSetting("Wait time (s)", 2.5D, 0.5D, 60.0D, 0.5D));
		private final EaglercraftRandom rand = new EaglercraftRandom();
		private double startX;
		private double startZ;
		private double goalX;
		private double goalZ;
		private int timer;

		public AntiAFK() {
			super("AntiAFK", "Walks around randomly so you don't count as idle", Category.MISC);
			sessionOnly = true;
		}

		@Override
		public void onEnable() {
			if (mc.player != null) {
				startX = goalX = mc.player.posX;
				startZ = goalZ = mc.player.posZ;
			}
			timer = 0;
		}

		@Override
		public void onNewPlayer() {
			onEnable();
		}

		@Override
		public void onDisable() {
			MovementHacks.releaseKey(mc.gameSettings.keyBindForward);
			MovementHacks.releaseKey(mc.gameSettings.keyBindJump);
		}

		@Override
		public void onTick() {
			if (mc.player.getHealth() <= 0.0F) {
				setEnabled(false);
				return;
			}
			double ox = startX - mc.player.posX;
			double oz = startZ - mc.player.posZ;
			double far = 2.0D * range.get() + 8.0D;
			if (ox * ox + oz * oz > far * far) {
				// teleported: stay around the new place instead of walking back
				onEnable();
			}
			if (--timer <= 0) {
				int r = range.getI();
				goalX = startX + (double) (rand.nextInt(2 * r + 1) - r);
				goalZ = startZ + (double) (rand.nextInt(2 * r + 1) - r);
				timer = (int) (wait.get() * 20.0D);
			}
			double dx = goalX - mc.player.posX;
			double dz = goalZ - mc.player.posZ;
			boolean walk = dx * dx + dz * dz > 0.5D;
			if (walk) {
				mc.player.rotationYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
			}
			KeyBinding.setKeyBindState(mc.gameSettings.keyBindForward.getKeyCode(), walk);
			KeyBinding.setKeyBindState(mc.gameSettings.keyBindJump.getKeyCode(), mc.player.isInWater());
		}
	}

	public static final class Panic extends Mod {
		public Panic() {
			super("Panic", "Instantly turns off every enabled module", Category.MISC);
			sessionOnly = true;
		}

		@Override
		public void onEnable() {
			List<Mod> all = FluxusClient.modules;
			for (int i = 0; i < all.size(); ++i) {
				if (all.get(i) != this && !all.get(i).hidden && !all.get(i).keep) {
					all.get(i).setEnabled(false);
				}
			}
			setEnabled(false);
		}
	}


	public static final class Console extends Mod {
		public final NumSetting lines = add(new NumSetting("Lines", 8.0D, 3.0D, 20.0D, 1.0D));
		public final BoolSetting errorsOnly = add(new BoolSetting("Errors only", false));

		public Console() {
			super("Console", "Logs module toggles and errors on screen", Category.MISC);
		}
	}


	public static final class Rotations extends Mod {
		private final NumSetting speed = add(new NumSetting("Degrees per tick", 30.0D, 5.0D, 180.0D, 5.0D)
				.describe("How fast silent aim turns. Modules wait for the turn to finish before they hit, place or mine."));

		public Rotations() {
			super("Rotations", "Limits how fast silent rotations turn", Category.MISC);
		}

		public float step() {
			return speed.getF();
		}
	}

}
