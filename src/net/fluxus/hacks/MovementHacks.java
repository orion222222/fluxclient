/*
 * Part of FluxusXP. The behaviour of these modules is adapted to Minecraft 26.2 from Wurst7,
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors, https://github.com/Wurst-Imperium/Wurst7
 * Licensed under the GNU General Public License, version 3: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.fluxus.hacks;

import java.util.List;

import net.fluxus.FluxusClient;
import net.fluxus.gui.ClickGui;
import net.fluxus.module.Category;
import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.ModeSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.util.Holes;
import net.fluxus.util.MoveUtil;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MovementHacks {

	private MovementHacks() {
	}

	static boolean inFluid(LocalPlayer p) {
		return p.isInWater() || p.isInLava();
	}

	public static final class Flight extends Mod {
		private final NumSetting h = add(new NumSetting("Horizontal speed", 1.0D, 0.05D, 10.0D, 0.05D));
		private final NumSetting v = add(new NumSetting("Vertical speed", 1.0D, 0.05D, 3.95D, 0.05D)
				.describe("Blocks per tick going up (jump) or down (sneak)."));
		private final ModeSetting mode = add(new ModeSetting("Mode", new String[] { "Vanilla", "Smooth" }, 0)
				.describe("Vanilla changes speed at once. Smooth accelerates and glides to a stop."));
		private final NumSetting smoothing = add(new NumSetting("Smoothing", 0.35D, 0.05D, 1.0D, 0.05D)
				.describe("Smooth mode: the part of the gap to the target speed closed every tick."));
		private final NumSetting boost = add(new NumSetting("Sprint boost", 1.5D, 1.0D, 3.0D, 0.1D)
				.describe("Horizontal speed multiplier while the sprint key is held. 1 turns it off."));
		private final BoolSetting voidGuard = add(new BoolSetting("Void guard", true)
				.describe("Stops you sinking out of the bottom of the world."));

		public Flight() {
			super("Flight", "Lets you fly. Jump goes up, sneak goes down", Category.MOVEMENT);
		}

		@Override
		public void onEnable() {
			FluxusClient.disable("CreativeFlight");
			FluxusClient.disable("Jetpack");
		}

		@Override
		public void onPreUpdate() {
			LocalPlayer p = mc.player;
			p.getAbilities().flying = false;
			double horizontal = h.get();
			if (boost.get() > 1.0D && mc.options.keySprint.isDown()) {
				horizontal *= boost.get();
			}
			double vertical = 0.0D;
			if (mc.options.keyJump.isDown()) {
				vertical += v.get();
			}
			if (mc.options.keyShift.isDown()) {
				vertical -= v.get();
			}
			double[] d = MoveUtil.direction(p, horizontal);
			Vec3 now = p.getDeltaMovement();
			double k = mode.is("Smooth") ? smoothing.get() : 1.0D;
			double y = now.y + (vertical - now.y) * k;
			if (voidGuard.get() && p.getY() <= (double) mc.level.getMinY() + 1.0D && y < 0.0D) {
				y = 0.0D;
			}
			MoveUtil.set(p, now.x + (d[0] - now.x) * k, y, now.z + (d[1] - now.z) * k);
		}

		@Override
		public String getSuffix() {
			return h.display();
		}
	}

	public static final class CreativeFlight extends Mod {
		/** the server allows flying by itself, as with /fly */
		private boolean granted;

		public CreativeFlight() {
			super("CreativeFlight", "Lets you fly like in creative mode", Category.MOVEMENT);
		}

		@Override
		public void onEnable() {
			FluxusClient.disable("Flight");
			FluxusClient.disable("Jetpack");
			granted = mc.player.getAbilities().mayfly;
		}

		@Override
		public void onNewPlayer() {
			granted = mc.player.getAbilities().mayfly;
		}

		@Override
		public void onDisable() {
			if (mc.player != null) {
				Abilities a = mc.player.getAbilities();
				boolean may = granted || a.instabuild || mc.player.isSpectator();
				a.flying = may && a.flying;
				a.mayfly = may;
			}
		}

		@Override
		public void onPreUpdate() {
			Abilities a = mc.player.getAbilities();
			if (!a.mayfly) {
				granted = false;
				a.mayfly = true;
			}
		}
	}

	public static final class Jetpack extends Mod {
		public Jetpack() {
			super("Jetpack", "Hold jump to keep rising", Category.MOVEMENT);
		}

		@Override
		public void onEnable() {
			FluxusClient.disable("Flight");
			FluxusClient.disable("CreativeFlight");
		}

		@Override
		public void onPreUpdate() {
			if (mc.options.keyJump.isDown()) {
				mc.player.jumpFromGround();
			}
		}
	}

	public static final class Glide extends Mod {
		private final NumSetting fall = add(new NumSetting("Fall speed", 0.125D, 0.005D, 0.25D, 0.005D));
		private final NumSetting move = add(new NumSetting("Move speed", 1.2D, 1.0D, 5.0D, 0.05D));
		private final NumSetting min = add(new NumSetting("Min height", 0.0D, 0.0D, 2.0D, 0.05D));
		private final BoolSetting pause = add(new BoolSetting("Pause when sneaking", true));

		public Glide() {
			super("Glide", "Makes you glide down slowly when falling", Category.MOVEMENT);
		}

		/** air movement factor for the local player */
		public float airSpeed(float vanilla) {
			return pause.get() && mc.player.isShiftKeyDown() ? vanilla : vanilla * move.getF();
		}

		@Override
		public void onPreUpdate() {
			LocalPlayer p = mc.player;
			double y = p.getDeltaMovement().y;
			if (pause.get() && p.isShiftKeyDown() || p.onGround() || inFluid(p) || p.onClimbable() || p.isFallFlying()
					|| p.getAbilities().flying || y >= 0.0D) {
				return;
			}
			if (min.get() > 0.0D) {
				AABB below = p.getBoundingBox().expandTowards(0.0D, -min.get(), 0.0D);
				if (!mc.level.noCollision(p, below) || mc.level.containsAnyLiquid(below)) {
					return;
				}
			}
			MoveUtil.setY(p, Math.max(y, -fall.get()));
		}
	}

	public static final class SpeedHack extends Mod {
		public SpeedHack() {
			super("SpeedHack", "Makes you run about 2.5x faster than sprinting", Category.MOVEMENT);
		}

		@Override
		public void onEnable() {
			FluxusClient.disable("Strafe");
		}

		@Override
		public void onPreUpdate() {
			LocalPlayer p = mc.player;
			if (p.isShiftKeyDown() || !MoveUtil.isMoving(p)) {
				return;
			}
			if (p.input.hasForwardImpulse() && !p.horizontalCollision) {
				p.setSprinting(true);
			}
			if (!p.onGround()) {
				return;
			}
			// tiny hop with a speed boost, capped
			Vec3 v = p.getDeltaMovement();
			double x = v.x * 1.8D;
			double z = v.z * 1.8D;
			double speed = Math.sqrt(x * x + z * z);
			double k = speed > 0.66D ? 0.66D / speed : 1.0D;
			MoveUtil.set(p, x * k, v.y + 0.1D, z * k);
		}
	}

	public static final class BunnyHop extends Mod {
		private final ModeSetting when = add(
				new ModeSetting("Jump if", new String[] { "Sprinting", "Walking", "Always" }, 0));

		public BunnyHop() {
			super("BunnyHop", "Jumps automatically", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			LocalPlayer p = mc.player;
			if (!p.onGround() || p.isShiftKeyDown()) {
				return;
			}
			boolean moving = MoveUtil.isMoving(p);
			if (when.is("Always") || moving && (when.is("Walking") || p.isSprinting())) {
				p.jumpFromGround();
			}
		}

		@Override
		public String getSuffix() {
			return when.get();
		}
	}

	public static final class Strafe extends Mod {
		private final NumSetting speed = add(new NumSetting("Speed", 1.0D, 0.5D, 3.0D, 0.05D)
				.describe("1 is the normal sprinting speed, kept in the air and in every direction."));
		private final BoolSetting hop = add(new BoolSetting("Auto jump", true));

		public Strafe() {
			super("Strafe", "Full control over your direction in the air", Category.MOVEMENT);
		}

		@Override
		public void onEnable() {
			FluxusClient.disable("SpeedHack");
		}

		@Override
		public void onPreUpdate() {
			LocalPlayer p = mc.player;
			if (inFluid(p) || p.onClimbable() || p.isFallFlying() || p.isShiftKeyDown() || p.getAbilities().flying) {
				return;
			}
			if (!MoveUtil.isMoving(p)) {
				if (!p.onGround()) {
					MoveUtil.setFlat(p, 0.0D, 0.0D);
				}
				return;
			}
			if (hop.get() && p.onGround()) {
				p.jumpFromGround();
			}
			double v = 0.2873D * speed.get();
			if (p.hasEffect(MobEffects.SPEED)) {
				v *= 1.0D + 0.2D * (double) (p.getEffect(MobEffects.SPEED).getAmplifier() + 1);
			}
			double[] d = MoveUtil.direction(p, v);
			MoveUtil.setFlat(p, d[0], d[1]);
		}

		@Override
		public String getSuffix() {
			return speed.display();
		}
	}

	public static final class AutoSprint extends Mod {
		public AutoSprint() {
			super("AutoSprint", "Makes you sprint whenever you walk forward", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			LocalPlayer p = mc.player;
			if (p.horizontalCollision || p.isShiftKeyDown() || p.isInWater() && !p.getAbilities().flying
					|| !p.input.hasForwardImpulse() || p.isUsingItem() && !FluxusClient.noSlowdown()
					|| p.getFoodData().getFoodLevel() <= 6 && !p.getAbilities().mayfly) {
				return;
			}
			p.setSprinting(true);
		}
	}

	public static final class AutoWalk extends Mod {
		public AutoWalk() {
			super("AutoWalk", "Keeps walking forward for you", Category.MOVEMENT);
			sessionOnly = true;
		}

		@Override
		public void onTick() {
			MoveUtil.hold(mc.options.keyUp);
		}

		@Override
		public void onDisable() {
			MoveUtil.release(mc.options.keyUp);
		}
	}

	/** read by LocalPlayer.maxUpStep */
	public static final class Step extends Mod {
		private final NumSetting height = add(new NumSetting("Height", 1.0D, 1.0D, 10.0D, 1.0D)
				.describe("How many blocks you can step up."));

		public Step() {
			super("Step", "Lets you step up full blocks", Category.MOVEMENT);
		}

		public float height() {
			return height.getF();
		}

		@Override
		public String getSuffix() {
			return height.display();
		}
	}

	public static final class FastFall extends Mod {
		private final NumSetting speed = add(new NumSetting("Speed", 1.0D, 0.1D, 3.0D, 0.1D)
				.describe("Blocks per tick downwards when you walk off an edge."));
		private final NumSetting max = add(new NumSetting("Max height", 3.0D, 1.0D, 10.0D, 0.5D)
				.describe("Only when there is ground within this many blocks, so you don't dive off a cliff."));
		private boolean wasOnGround;

		public FastFall() {
			super("FastFall", "Drops you quickly into holes and off ledges", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			LocalPlayer p = mc.player;
			if (wasOnGround && !p.onGround() && p.getDeltaMovement().y <= 0.0D && !inFluid(p) && !p.onClimbable()
					&& !p.isFallFlying() && !p.getAbilities().flying && !mc.options.keyJump.isDown()
					&& !mc.level.noCollision(p, p.getBoundingBox().expandTowards(0.0D, -max.get(), 0.0D))) {
				MoveUtil.setY(p, -speed.get());
			}
			wasOnGround = p.onGround();
		}
	}

	/** the steering itself is switched off in LocalPlayer.travel */
	public static final class ElytraFly extends Mod {
		private final NumSetting h = add(new NumSetting("Horizontal speed", 1.5D, 0.1D, 5.0D, 0.05D));
		private final NumSetting v = add(new NumSetting("Vertical speed", 1.0D, 0.1D, 3.0D, 0.05D));
		private final NumSetting sink = add(new NumSetting("Glide down", 0.0D, 0.0D, 0.2D, 0.01D)
				.describe("Blocks per tick you lose while you neither climb nor dive."));

		public ElytraFly() {
			super("ElytraFly", "Steers an open elytra like creative flight", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			LocalPlayer p = mc.player;
			if (!p.isFallFlying()) {
				return;
			}
			double[] d = MoveUtil.direction(p, h.get());
			double up = -sink.get();
			if (mc.options.keyJump.isDown()) {
				up = v.get();
			} else if (mc.options.keyShift.isDown()) {
				up = -v.get();
			}
			MoveUtil.set(p, d[0], up, d[1]);
		}
	}

	public static final class AirJump extends Mod {
		private boolean held;

		public AirJump() {
			super("AirJump", "Lets you jump again in mid-air", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			boolean down = mc.options.keyJump.isDown();
			LocalPlayer p = mc.player;
			if (down && !held && !p.onGround() && !p.getAbilities().flying && !p.isFallFlying() && !inFluid(p)) {
				p.jumpFromGround();
			}
			held = down;
		}
	}

	public static final class NoJumpDelay extends Mod {
		public NoJumpDelay() {
			super("NoJumpDelay", "Removes the half second pause between held jumps", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			mc.player.fluxusClearJumpDelay();
		}
	}

	/** the pushing itself is skipped in LocalPlayer */
	public static final class AntiPush extends Mod {
		private final BoolSetting entities = add(new BoolSetting("Entities", true));
		private final BoolSetting blocks = add(new BoolSetting("Blocks", true));
		private final BoolSetting liquids = add(new BoolSetting("Water", true));

		public AntiPush() {
			super("AntiPush", "Stops entities, blocks and water from pushing you", Category.MOVEMENT);
		}

		public boolean blocks(int kind) {
			return kind == 0 ? entities.get() : (kind == 1 ? blocks.get() : liquids.get());
		}
	}

	public static final class NoFall extends Mod {
		private final BoolSetting elytra = add(new BoolSetting("Allow elytra", false));
		private final NumSetting min = add(new NumSetting("Min fall distance", 1.0D, 0.0D, 10.0D, 0.1D));

		public NoFall() {
			super("NoFall", "Protects you from fall damage", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			LocalPlayer p = mc.player;
			if (p.getAbilities().invulnerable || p.isFallFlying() && !elytra.get() || p.fallDistance <= min.get()) {
				return;
			}
			p.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, p.horizontalCollision));
		}
	}

	/** the water surface itself is made solid by LocalPlayer.canStandOnFluid */
	public static final class Jesus extends Mod {
		private int ticks = 10;

		public Jesus() {
			super("Jesus", "Lets you walk on water and lava", Category.MOVEMENT);
		}

		public boolean solid() {
			LocalPlayer p = mc.player;
			return p != null && p.fallDistance <= 3.0D && !mc.options.keyShift.isDown() && !inFluid(p);
		}

		@Override
		public void onPreUpdate() {
			LocalPlayer p = mc.player;
			if (mc.options.keyShift.isDown()) {
				return;
			}
			if (inFluid(p)) {
				MoveUtil.setY(p, 0.11D);
				ticks = 0;
				return;
			}
			if (ticks == 0) {
				MoveUtil.setY(p, 0.30D);
			} else if (ticks == 1) {
				MoveUtil.setY(p, 0.0D);
			}
			++ticks;
		}
	}

	public static final class Dolphin extends Mod {
		public Dolphin() {
			super("Dolphin", "Makes you bob up in water automatically", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			if (mc.player.isInWater() && !mc.player.isShiftKeyDown()) {
				MoveUtil.setY(mc.player, mc.player.getDeltaMovement().y + 0.04D);
			}
		}
	}

	public static final class Spider extends Mod {
		public Spider() {
			super("Spider", "Lets you climb up walls", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			if (mc.player.horizontalCollision && mc.player.getDeltaMovement().y < 0.2D) {
				MoveUtil.setY(mc.player, 0.2D);
			}
		}
	}

	public static final class FastLadder extends Mod {
		public FastLadder() {
			super("FastLadder", "Lets you climb ladders faster", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			if (mc.player.onClimbable() && mc.player.horizontalCollision && MoveUtil.isMoving(mc.player)) {
				MoveUtil.setY(mc.player, 0.2872D);
			}
		}
	}

	/** read by LocalPlayer.getJumpPower */
	public static final class HighJump extends Mod {
		private final NumSetting height = add(new NumSetting("Height", 6.0D, 1.0D, 100.0D, 1.0D));

		public HighJump() {
			super("HighJump", "Lets you jump higher", Category.MOVEMENT);
		}

		/** start speed that reaches the chosen height with the game's gravity and drag */
		public float jumpMotion() {
			double target = height.get();
			double lower = 0.0D;
			double upper = target;
			for (int i = 0; i < 32; ++i) {
				double motion = (lower + upper) / 2.0D;
				double reached = 0.0D;
				for (double v = motion; v >= 0.003D; v = (v - 0.08D) * 0.98D) {
					reached += v;
				}
				if (reached < target) {
					lower = motion;
				} else {
					upper = motion;
				}
			}
			return (float) upper + 1.0E-6F;
		}

		@Override
		public String getSuffix() {
			return height.display();
		}
	}

	public static final class SafeWalk extends Mod {
		public SafeWalk() {
			super("SafeWalk", "Stops you from walking off edges", Category.MOVEMENT);
		}

		@Override
		public void onEnable() {
			FluxusClient.disable("Parkour");
		}
	}

	public static final class Parkour extends Mod {
		private final NumSetting depth = add(new NumSetting("Min depth", 0.5D, 0.05D, 10.0D, 0.05D));
		private final NumSetting edge = add(new NumSetting("Edge distance", 0.001D, 0.001D, 0.25D, 0.001D));
		private final BoolSetting sneak = add(new BoolSetting("Jump while sneaking", false));

		public Parkour() {
			super("Parkour", "Jumps when you reach the edge of a block", Category.MOVEMENT);
		}

		@Override
		public void onEnable() {
			FluxusClient.disable("SafeWalk");
		}

		@Override
		public void onPreUpdate() {
			LocalPlayer p = mc.player;
			if (!p.onGround() || mc.options.keyJump.isDown() || !sneak.get() && p.isShiftKeyDown()) {
				return;
			}
			AABB b = p.getBoundingBox();
			double e = edge.get();
			AABB probe = new AABB(b.minX + e, b.minY - depth.get(), b.minZ + e, b.maxX - e, b.maxY, b.maxZ - e);
			if (mc.level.noCollision(p, probe)) {
				p.jumpFromGround();
			}
		}
	}

	public static final class NoSlowdown extends Mod {
		public NoSlowdown() {
			super("NoSlowdown", "Ignores slowdown from eating, blocking, soul sand and honey", Category.MOVEMENT);
		}
	}

	public static final class NoWeb extends Mod {
		public NoWeb() {
			super("NoWeb", "Cobwebs, berry bushes and powder snow no longer slow you down", Category.MOVEMENT);
		}
	}

	public static final class InvWalk extends Mod {
		private final BoolSetting clickGui = add(new BoolSetting("Allow ClickGUI", true));
		private final BoolSetting sneak = add(new BoolSetting("Allow sneak key", true));
		private final BoolSetting jump = add(new BoolSetting("Allow jump key", true));

		public InvWalk() {
			super("InvWalk", "Lets you move while your inventory or a chest is open", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			if (!allowed()) {
				return;
			}
			MoveUtil.release(mc.options.keyUp);
			MoveUtil.release(mc.options.keyDown);
			MoveUtil.release(mc.options.keyLeft);
			MoveUtil.release(mc.options.keyRight);
			if (!mc.options.toggleSprint().get()) {
				MoveUtil.release(mc.options.keySprint);
			}
			if (sneak.get() && !mc.options.toggleCrouch().get()) {
				MoveUtil.release(mc.options.keyShift);
			}
			if (jump.get()) {
				MoveUtil.release(mc.options.keyJump);
			}
		}

		private boolean allowed() {
			Screen s = mc.gui.screen();
			if (s instanceof ClickGui) {
				return clickGui.get() && !((ClickGui) s).isTyping();
			}
			// letters typed into a search or name box are not movement keys
			return s instanceof AbstractContainerScreen && !(s instanceof AnvilScreen)
					&& !(s.getFocused() instanceof EditBox);
		}
	}

	public static final class HoleSnap extends Mod {
		private final NumSetting range = add(new NumSetting("Range", 4.0D, 1.0D, 8.0D, 1.0D));
		private final NumSetting speed = add(new NumSetting("Speed", 0.28D, 0.1D, 0.6D, 0.02D)
				.describe("Blocks per tick. 0.28 is sprinting speed."));
		private BlockPos goal;
		private int ticks;

		public HoleSnap() {
			super("HoleSnap", "Walks you into the nearest safe hole, then turns off", Category.MOVEMENT);
			sessionOnly = true;
		}

		@Override
		public void onEnable() {
			goal = null;
			ticks = 0;
			double best = Double.MAX_VALUE;
			List<BlockPos> holes = Holes
					.around(mc.player.blockPosition(), range.getI(), 3, 0);
			for (int i = 0; i < holes.size(); ++i) {
				double d = mc.player.distanceToSqr(Vec3.atCenterOf(holes.get(i)));
				if (d < best) {
					best = d;
					goal = holes.get(i);
				}
			}
			if (goal == null) {
				FluxusClient.chat("no hole within " + range.display() + " blocks");
				setEnabled(false);
			}
		}

		@Override
		public void onNewPlayer() {
			setEnabled(false);
		}

		@Override
		public void onPreUpdate() {
			LocalPlayer p = mc.player;
			double dx = (double) goal.getX() + 0.5D - p.getX();
			double dz = (double) goal.getZ() + 0.5D - p.getZ();
			double dist = Math.sqrt(dx * dx + dz * dz);
			if (++ticks > 60 || dist < 0.1D && p.getY() < (double) goal.getY() + 0.3D) {
				MoveUtil.setFlat(p, 0.0D, 0.0D);
				setEnabled(false);
				return;
			}
			double v = Math.min(speed.get(), dist);
			MoveUtil.setFlat(p, dist < 0.001D ? 0.0D : dx / dist * v, dist < 0.001D ? 0.0D : dz / dist * v);
		}
	}

	public static final class Goto extends Mod {
		private final NumSetting search = add(new NumSetting("Search range", 64.0D, 8.0D, 256.0D, 8.0D));
		private final NumSetting stop = add(new NumSetting("Stop distance", 3.0D, 1.0D, 10.0D, 0.5D));
		private final BoolSetting players = add(new BoolSetting("Players", true));
		private final BoolSetting mobs = add(new BoolSetting("Hostile mobs", false));
		private final BoolSetting jump = add(new BoolSetting("Auto jump", true));
		private double wx;
		private double wz;
		private boolean waypoint;

		public Goto() {
			super("Goto", "Walks to the nearest target using normal movement", Category.MOVEMENT);
			sessionOnly = true;
		}

		public void setWaypoint(double x, double z) {
			wx = x;
			wz = z;
			waypoint = true;
		}

		public void clearWaypoint() {
			waypoint = false;
		}

		@Override
		public void onDisable() {
			waypoint = false;
			stopWalking();
		}

		@Override
		public void onNewPlayer() {
			// those coordinates belong to another world, or you died on the way
			if (waypoint) {
				setEnabled(false);
				FluxusClient.chat("goto stopped");
			}
		}

		private void walkTo(double x, double z) {
			LocalPlayer p = mc.player;
			p.setYRot((float) Math.toDegrees(Math.atan2(z - p.getZ(), x - p.getX())) - 90.0F);
			MoveUtil.hold(mc.options.keyUp);
			if (jump.get() && p.horizontalCollision && p.onGround()) {
				MoveUtil.hold(mc.options.keyJump);
			} else {
				MoveUtil.release(mc.options.keyJump);
			}
		}

		private void stopWalking() {
			MoveUtil.release(mc.options.keyUp);
			MoveUtil.release(mc.options.keyJump);
		}

		@Override
		public void onTick() {
			LocalPlayer p = mc.player;
			if (mc.gui.screen() != null) {
				stopWalking();
				return;
			}
			// a fixed waypoint from the .goto command wins over chasing entities
			if (waypoint) {
				double dx = wx - p.getX();
				double dz = wz - p.getZ();
				if (dx * dx + dz * dz <= stop.get() * stop.get()) {
					setEnabled(false);
					FluxusClient.chat("arrived");
					return;
				}
				walkTo(wx, wz);
				return;
			}
			Entity best = null;
			double bestDist = search.get();
			for (Entity e : mc.level.entitiesForRendering()) {
				boolean wanted = e instanceof Player ? players.get() && !FluxusClient.isFriend(e)
						: e instanceof Enemy && mobs.get();
				if (!wanted || e == p || !(e instanceof LivingEntity) || !e.isAlive() || e.isSpectator()) {
					continue;
				}
				double d = (double) p.distanceTo(e);
				if (d < bestDist) {
					bestDist = d;
					best = e;
				}
			}
			if (best == null || bestDist <= stop.get()) {
				stopWalking();
				return;
			}
			walkTo(best.getX(), best.getZ());
		}

		@Override
		public String getSuffix() {
			return stop.display();
		}
	}

}
