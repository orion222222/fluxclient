/*
 * Part of FluxusXP. The behaviour of these modules is adapted to Minecraft 26.2 from Wurst7,
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors, https://github.com/Wurst-Imperium/Wurst7
 * Licensed under the GNU General Public License, version 3: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.fluxus.hacks;

import java.util.List;
import java.util.Random;

import net.fluxus.FluxusClient;
import net.fluxus.module.Category;
import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.util.MoveUtil;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class ItemHacks {

	private ItemHacks() {
	}

	public static final class FastPlace extends Mod {
		public FastPlace() {
			super("FastPlace", "Places blocks without the usual delay", Category.PLAYER);
		}

		@Override
		public void onTick() {
			mc.rightClickDelay = 0;
		}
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
			int food = mc.player.getFoodData().getFoodLevel();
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
				ItemStack s = mc.player.getInventory().getItem(i);
				FoodProperties f = s.get(DataComponents.FOOD);
				// golden apples are too good for plain hunger
				if (f == null || !s.has(DataComponents.CONSUMABLE) || s.getItem() == Items.GOLDEN_APPLE
						|| s.getItem() == Items.ENCHANTED_GOLDEN_APPLE || !risky.get() && harmful(s)) {
					continue;
				}
				if (maxPoints >= 0 && f.nutrition() > maxPoints) {
					continue;
				}
				if (f.saturation() > best) {
					best = f.saturation();
					slot = i;
				}
			}
			if (slot < 0) {
				stop();
				return;
			}
			if (oldSlot < 0) {
				oldSlot = mc.player.getInventory().getSelectedSlot();
			}
			mc.player.getInventory().setSelectedSlot(slot);
			MoveUtil.hold(mc.options.keyUse);
			if (!mc.player.isUsingItem()) {
				mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
			}
		}

		private static boolean harmful(ItemStack s) {
			return s.getItem() == Items.ROTTEN_FLESH || s.getItem() == Items.SPIDER_EYE
					|| s.getItem() == Items.POISONOUS_POTATO || s.getItem() == Items.CHICKEN
					|| s.getItem() == Items.CHORUS_FRUIT || s.getItem() == Items.PUFFERFISH
					|| s.getItem() == Items.SUSPICIOUS_STEW;
		}

		private boolean shouldEat() {
			if (FluxusClient.autoGapple.isEating() || mc.player.getAbilities().instabuild || !mc.player.canEat(false) || mc.gui.screen() != null
					|| mc.player.getHealth() <= 0.0F || !walking.get() && MoveUtil.isMoving(mc.player)) {
				return false;
			}
			// using the item would open or feed what you are looking at
			HitResult hit = mc.hitResult;
			if (hit instanceof EntityHitResult) {
				Entity e = ((EntityHitResult) hit).getEntity();
				return !(e instanceof AbstractVillager) && !(e instanceof TamableAnimal);
			}
			if (hit instanceof BlockHitResult && hit.getType() == HitResult.Type.BLOCK) {
				BlockPos pos = ((BlockHitResult) hit).getBlockPos();
				return mc.level.getBlockState(pos).getMenuProvider(mc.level, pos) == null;
			}
			return true;
		}

		void stop() {
			if (oldSlot < 0) {
				return;
			}
			// keeps the key down if you are really holding it
			MoveUtil.release(mc.options.keyUse);
			if (mc.player != null) {
				mc.player.getInventory().setSelectedSlot(oldSlot);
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
			if (!(mc.gui.screen() instanceof ContainerScreen) && !(mc.gui.screen() instanceof ShulkerBoxScreen)) {
				timer = 4;
				return;
			}
			if (timer > 0) {
				--timer;
				return;
			}
			if (realOnly.get() && !plain(mc.gui.screen().getTitle())) {
				return;
			}
			AbstractContainerMenu c = mc.player.containerMenu;
			int size = c.slots.size() - 36;
			for (int i = 0; i < size; ++i) {
				int slot = reverse.get() ? size - 1 - i : i;
				if (c.slots.get(slot).hasItem() && fits(c.slots.get(slot).getItem())) {
					FluxusClient.click(slot, 0, ContainerInput.QUICK_MOVE);
					timer = delay.getI();
					return;
				}
			}
		}

		/** a container's own name is a translation key, a server menu brings its own text */
		private static boolean plain(Component title) {
			return title.getContents() instanceof TranslatableContents
					&& ((TranslatableContents) title.getContents()).getKey().startsWith("container.");
		}

		private boolean fits(ItemStack s) {
			if (mc.player.getInventory().getFreeSlot() >= 0) {
				return true;
			}
			for (int i = 0; i < 36; ++i) {
				ItemStack o = mc.player.getInventory().getItem(i);
				if (o.isStackable() && ItemStack.isSameItemSameComponents(o, s)
						&& o.getCount() < o.getMaxStackSize()) {
					return true;
				}
			}
			return false;
		}
	}

	public static final class AutoFish extends Mod {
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

		private boolean fishing() {
			return mc.player != null && mc.player.fishing != null && !mc.player.fishing.isRemoved();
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
			if (mc.gui.screen() != null || FluxusClient.autoEat.isEating() || FluxusClient.autoGapple.isEating()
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
			if (!bite && mc.player.fishing.fluxusCaught()) {
				bite = true;
				reel = Math.min(reel, catchDelay.getI());
			}
			if (reel == 0) {
				use();
				reel = cast = retry.getI();
			}
		}

		private boolean holdRod() {
			if (mc.player.getMainHandItem().getItem() == Items.FISHING_ROD) {
				return true;
			}
			for (int i = 0; i < 9; ++i) {
				if (mc.player.getInventory().getItem(i).getItem() == Items.FISHING_ROD) {
					mc.player.getInventory().setSelectedSlot(i);
					return true;
				}
			}
			return false;
		}

		private void use() {
			mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
			mc.player.swing(InteractionHand.MAIN_HAND);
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
			if (mc.gui.screen() != null || !FluxusClient.ownInventory()
					|| !mc.player.containerMenu.getCarried().isEmpty()) {
				return;
			}
			for (int i = 0; i < 9; ++i) {
				ItemStack s = mc.player.getInventory().getItem(i);
				if (s.isEmpty() || !s.isStackable() || s.getCount() >= s.getMaxStackSize()
						|| s.getCount() > below.getI()) {
					continue;
				}
				for (int j = 9; j < 36; ++j) {
					ItemStack o = mc.player.getInventory().getItem(j);
					if (!o.isEmpty() && ItemStack.isSameItemSameComponents(o, s)) {
						// pick up, put down on the hotbar stack, return what did not fit
						FluxusClient.click(j, 0, ContainerInput.PICKUP);
						FluxusClient.click(36 + i, 0, ContainerInput.PICKUP);
						if (!mc.player.containerMenu.getCarried().isEmpty()) {
							FluxusClient.click(j, 0, ContainerInput.PICKUP);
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
			} else if (mc.gui.screen() instanceof DeathScreen) {
				mc.player.respawn();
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
		private final Random rand = new Random();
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
				startX = goalX = mc.player.getX();
				startZ = goalZ = mc.player.getZ();
			}
			timer = 0;
		}

		@Override
		public void onNewPlayer() {
			onEnable();
		}

		@Override
		public void onDisable() {
			MoveUtil.release(mc.options.keyUp);
			MoveUtil.release(mc.options.keyJump);
		}

		@Override
		public void onTick() {
			if (mc.player.getHealth() <= 0.0F) {
				setEnabled(false);
				return;
			}
			double ox = startX - mc.player.getX();
			double oz = startZ - mc.player.getZ();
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
			double dx = goalX - mc.player.getX();
			double dz = goalZ - mc.player.getZ();
			boolean walk = dx * dx + dz * dz > 0.5D;
			if (walk) {
				mc.player.setYRot((float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
			}
			mc.options.keyUp.setDown(walk);
			mc.options.keyJump.setDown(mc.player.isInWater());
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
