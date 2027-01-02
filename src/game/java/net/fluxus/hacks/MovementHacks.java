/*
 * Part of FluxusXP. The behaviour of these modules is adapted to Minecraft 1.12.2 from Wurst7,
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors, https://github.com/Wurst-Imperium/Wurst7
 * Licensed under the GNU General Public License, version 3: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.fluxus.hacks;

import net.fluxus.FluxusClient;
import net.fluxus.gui.ClickGui;
import net.fluxus.module.Category;
import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.ModeSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.util.MoveUtil;
import net.lax1dude.eaglercraft.Keyboard;
import net.lax1dude.eaglercraft.Mouse;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.init.MobEffects;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.network.play.client.CPacketPlayer;
import net.minecraft.util.math.AxisAlignedBB;

public final class MovementHacks {

	private MovementHacks() {
	}

	static void releaseKey(KeyBinding key) {
		int code = key.getKeyCode();
		// mouse buttons are stored as button - 100
		KeyBinding.setKeyBindState(code, code < 0 ? code >= -100 && Mouse.isButtonDown(code + 100)
				: code > 0 && code < 256 && Keyboard.isKeyDown(code));
	}

	/** nothing solid in the box below the player, used to notice edges */
	static boolean edgeBelow(EntityPlayerSP p, double depth, double edge) {
		AxisAlignedBB bb = p.getEntityBoundingBox();
		AxisAlignedBB probe = new AxisAlignedBB(bb.minX + edge, bb.minY - depth, bb.minZ + edge, bb.maxX - edge, bb.maxY,
				bb.maxZ - edge);
		return p.world.getCollisionBoxes(p, probe).isEmpty();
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
				.describe("Stops you sinking below y = 1 so you do not fall out of the world."));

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
			EntityPlayerSP p = mc.player;
			p.capabilities.isFlying = false;
			double horizontal = h.get();
			if (boost.get() > 1.0D && mc.gameSettings.keyBindSprint.isKeyDown()) {
				horizontal *= boost.get();
			}
			double vertical = 0.0D;
			if (mc.gameSettings.keyBindJump.isKeyDown()) {
				vertical += v.get();
			}
			if (mc.gameSettings.keyBindSneak.isKeyDown()) {
				vertical -= v.get();
			}
			double[] d = MoveUtil.direction(p, horizontal);
			if (mode.is("Smooth")) {
				double k = smoothing.get();
				p.motionX += (d[0] - p.motionX) * k;
				p.motionY += (vertical - p.motionY) * k;
				p.motionZ += (d[1] - p.motionZ) * k;
			} else {
				p.motionX = d[0];
				p.motionY = vertical;
				p.motionZ = d[1];
			}
			if (voidGuard.get() && p.posY <= 1.0D && p.motionY < 0.0D) {
				p.motionY = 0.0D;
			}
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
			granted = mc.player != null && mc.player.capabilities.allowFlying;
		}

		@Override
		public void onNewPlayer() {
			granted = mc.player.capabilities.allowFlying;
		}

		@Override
		public void onDisable() {
			if (mc.player != null) {
				boolean may = granted || mc.player.capabilities.isCreativeMode || mc.player.isSpectator();
				mc.player.capabilities.isFlying = may && mc.player.capabilities.isFlying;
				mc.player.capabilities.allowFlying = may;
			}
		}

		@Override
		public void onPreUpdate() {
			if (!mc.player.capabilities.allowFlying) {
				granted = false;
				mc.player.capabilities.allowFlying = true;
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
			if (mc.gameSettings.keyBindJump.isKeyDown()) {
				mc.player.jump();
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
			return pause.get() && mc.player.isSneaking() ? vanilla : vanilla * move.getF();
		}

		@Override
		public void onPreUpdate() {
			EntityPlayerSP p = mc.player;
			if (pause.get() && p.isSneaking() || p.onGround || p.isInWater() || p.isInLava() || p.isOnLadder()
					|| p.motionY >= 0.0D) {
				return;
			}
			if (min.get() > 0.0D) {
				AxisAlignedBB below = p.getEntityBoundingBox().addCoord(0.0D, -min.get(), 0.0D);
				if (!p.world.getCollisionBoxes(p, below).isEmpty() || p.world.containsAnyLiquid(below)) {
					return;
				}
			}
			p.motionY = Math.max(p.motionY, -fall.get());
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
			EntityPlayerSP p = mc.player;
			if (p.isSneaking() || !MoveUtil.isMoving(p)) {
				return;
			}
			if (p.movementInput.field_192832_b > 0.0F && !p.isCollidedHorizontally) {
				p.setSprinting(true);
			}
			if (!p.onGround) {
				return;
			}
			// tiny hop with a speed boost, capped
			p.motionX *= 1.8D;
			p.motionY += 0.1D;
			p.motionZ *= 1.8D;
			double speed = Math.sqrt(p.motionX * p.motionX + p.motionZ * p.motionZ);
			double max = 0.66D;
			if (speed > max) {
				p.motionX = p.motionX / speed * max;
				p.motionZ = p.motionZ / speed * max;
			}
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
			EntityPlayerSP p = mc.player;
			if (!p.onGround || p.isSneaking()) {
				return;
			}
			boolean moving = MoveUtil.isMoving(p);
			if (when.is("Always") || moving && (when.is("Walking") || p.isSprinting())) {
				p.jump();
			}
		}

		@Override
		public String getSuffix() {
			return when.get();
		}
	}

	public static final class AutoSprint extends Mod {
		public final BoolSetting hungry = add(new BoolSetting("Hungry sprint", false));

		public AutoSprint() {
			super("AutoSprint", "Makes you sprint whenever you walk forward", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			EntityPlayerSP p = mc.player;
			if (p.isCollidedHorizontally || p.isSneaking() || p.isInWater() && !p.capabilities.isFlying
					|| p.movementInput.field_192832_b < 0.8F) {
				return;
			}
			if (!hungry.get() && p.getFoodStats().getFoodLevel() <= 6 && !p.capabilities.allowFlying) {
				return;
			}
			p.setSprinting(true);
		}
	}

	public static final class Step extends Mod {
		private final NumSetting height = add(new NumSetting("Height", 1.0D, 1.0D, 10.0D, 1.0D)
				.describe("How many blocks you can step up."));

		public Step() {
			super("Step", "Lets you step up full blocks", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			mc.player.stepHeight = height.getF();
		}

		@Override
		public void onDisable() {
			if (mc.player != null) {
				mc.player.stepHeight = 0.6F;
			}
		}

		@Override
		public String getSuffix() {
			return height.display();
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
			EntityPlayerSP p = mc.player;
			if (p.capabilities.disableDamage || p.isElytraFlying() && !elytra.get()
					|| (double) p.fallDistance <= min.get()) {
				return;
			}
			p.connection.sendPacket(new CPacketPlayer(true));
		}
	}

	public static final class Jesus extends Mod {
		private int ticks = 10;

		public Jesus() {
			super("Jesus", "Lets you walk on water and lava", Category.MOVEMENT);
		}

		/** read by BlockLiquid: liquids are solid for the player unless he sneaks, swims or falls far */
		public boolean solid() {
			EntityPlayerSP p = mc.player;
			return isEnabled() && p != null && p.fallDistance <= 3.0F && !mc.gameSettings.keyBindSneak.isKeyDown()
					&& !p.isInWater() && !p.isInLava();
		}

		@Override
		public void onPreUpdate() {
			EntityPlayerSP p = mc.player;
			if (mc.gameSettings.keyBindSneak.isKeyDown()) {
				return;
			}
			if (p.isInWater() || p.isInLava()) {
				p.motionY = 0.11D;
				ticks = 0;
				return;
			}
			if (ticks == 0) {
				p.motionY = 0.30D;
			} else if (ticks == 1) {
				p.motionY = 0.0D;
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
			if (mc.player.isInWater() && !mc.player.isSneaking()) {
				mc.player.motionY += 0.04D;
			}
		}
	}

	public static final class Spider extends Mod {
		public Spider() {
			super("Spider", "Lets you climb up walls", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			if (mc.player.isCollidedHorizontally && mc.player.motionY < 0.2D) {
				mc.player.motionY = 0.2D;
			}
		}
	}

	public static final class FastLadder extends Mod {
		public FastLadder() {
			super("FastLadder", "Lets you climb ladders faster", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			if (mc.player.isOnLadder() && mc.player.isCollidedHorizontally && MoveUtil.isMoving(mc.player)) {
				mc.player.motionY = 0.2872D;
			}
		}
	}

	public static final class HighJump extends Mod {
		private final NumSetting height = add(new NumSetting("Height", 6.0D, 1.0D, 100.0D, 1.0D));

		public HighJump() {
			super("HighJump", "Lets you jump higher", Category.MOVEMENT);
		}

		/** start speed that reaches the chosen height with vanilla gravity and drag */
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
			EntityPlayerSP p = mc.player;
			if (!p.onGround || mc.gameSettings.keyBindJump.isKeyDown() || !sneak.get() && p.isSneaking()) {
				return;
			}
			if (edgeBelow(p, depth.get(), edge.get())) {
				p.jump();
			}
		}
	}

	public static final class NoSlowdown extends Mod {
		public NoSlowdown() {
			super("NoSlowdown", "Ignores slowdown from eating, blocking and soul sand", Category.MOVEMENT);
		}
	}

	public static final class NoWeb extends Mod {
		public NoWeb() {
			super("NoWeb", "Cobwebs no longer slow you down", Category.MOVEMENT);
		}
	}

	public static final class AutoWalk extends Mod {
		public AutoWalk() {
			super("AutoWalk", "Keeps walking forward for you", Category.MOVEMENT);
			sessionOnly = true;
		}

		@Override
		public void onTick() {
			KeyBinding.setKeyBindState(mc.gameSettings.keyBindForward.getKeyCode(), true);
		}

		@Override
		public void onDisable() {
			releaseKey(mc.gameSettings.keyBindForward);
		}
	}

	public static final class InvWalk extends Mod {
		private final BoolSetting clickGui = add(new BoolSetting("Allow ClickGUI", true));
		private final BoolSetting other = add(new BoolSetting("Allow other screens", true));
		private final BoolSetting sneak = add(new BoolSetting("Allow sneak key", true));
		private final BoolSetting jump = add(new BoolSetting("Allow jump key", true));

		public InvWalk() {
			super("InvWalk", "Lets you move while your inventory is open", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			if (!allowed()) {
				return;
			}
			releaseKey(mc.gameSettings.keyBindForward);
			releaseKey(mc.gameSettings.keyBindBack);
			releaseKey(mc.gameSettings.keyBindLeft);
			releaseKey(mc.gameSettings.keyBindRight);
			releaseKey(mc.gameSettings.keyBindSprint);
			if (sneak.get()) {
				releaseKey(mc.gameSettings.keyBindSneak);
			}
			if (jump.get()) {
				releaseKey(mc.gameSettings.keyBindJump);
			}
		}

		private boolean allowed() {
			if (mc.currentScreen instanceof ClickGui) {
				return clickGui.get() && !((ClickGui) mc.currentScreen).isTyping();
			}
			if (mc.currentScreen instanceof GuiContainerCreative) {
				return ((GuiContainerCreative) mc.currentScreen).getSelectedTabIndex() != CreativeTabs.SEARCH
						.getTabIndex();
			}
			if (mc.currentScreen instanceof net.minecraft.client.gui.recipebook.IRecipeShownListener
					&& ((net.minecraft.client.gui.recipebook.IRecipeShownListener) mc.currentScreen).func_194310_f()
							.isTyping()) {
				return false;
			}
			if (mc.currentScreen instanceof net.minecraft.client.gui.inventory.GuiInventory) {
				return true;
			}
			return other.get() && mc.currentScreen instanceof GuiContainer
					&& !(mc.currentScreen instanceof net.minecraft.client.gui.GuiRepair);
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
			EntityPlayerSP p = mc.player;
			if (p.isInWater() || p.isInLava() || p.isOnLadder() || p.isElytraFlying() || p.isSneaking()
					|| p.capabilities.isFlying) {
				return;
			}
			if (!MoveUtil.isMoving(p)) {
				if (!p.onGround) {
					p.motionX = p.motionZ = 0.0D;
				}
				return;
			}
			if (hop.get() && p.onGround) {
				p.jump();
			}
			double v = 0.2873D * speed.get();
			if (p.isPotionActive(MobEffects.SPEED)) {
				v *= 1.0D + 0.2D * (double) (p.getActivePotionEffect(MobEffects.SPEED).getAmplifier() + 1);
			}
			double[] d = MoveUtil.direction(p, v);
			p.motionX = d[0];
			p.motionZ = d[1];
		}

		@Override
		public String getSuffix() {
			return speed.display();
		}
	}

	public static final class AirJump extends Mod {
		private boolean held;

		public AirJump() {
			super("AirJump", "Lets you jump again in mid-air", Category.MOVEMENT);
		}

		@Override
		public void onPreUpdate() {
			boolean down = mc.gameSettings.keyBindJump.isKeyDown();
			if (down && !held && !mc.player.onGround && !mc.player.capabilities.isFlying
					&& !mc.player.isElytraFlying() && !mc.player.isInWater() && !mc.player.isInLava()) {
				mc.player.jump();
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
			mc.player.clearJumpDelay();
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
			EntityPlayerSP p = mc.player;
			if (wasOnGround && !p.onGround && p.motionY <= 0.0D && !p.isInWater() && !p.isInLava() && !p.isOnLadder()
					&& !p.isElytraFlying() && !p.capabilities.isFlying && !mc.gameSettings.keyBindJump.isKeyDown()
					&& !p.world.getCollisionBoxes(p, p.getEntityBoundingBox().addCoord(0.0D, -max.get(), 0.0D))
							.isEmpty()) {
				p.motionY = -speed.get();
			}
			wasOnGround = p.onGround;
		}
	}

	/** the pushing itself is skipped in Entity, EntityPlayer and EntityPlayerSP */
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
			EntityPlayerSP p = mc.player;
			if (!p.isElytraFlying()) {
				return;
			}
			double[] d = MoveUtil.direction(p, h.get());
			double up = -sink.get();
			if (mc.gameSettings.keyBindJump.isKeyDown()) {
				up = v.get();
			} else if (mc.gameSettings.keyBindSneak.isKeyDown()) {
				up = -v.get();
			}
			p.motionX = d[0];
			p.motionY = up;
			p.motionZ = d[1];
		}

		/** an open elytra normally bends the motion towards the view, here the keys decide */
		public boolean steering() {
			return isEnabled() && mc.player != null && mc.player.isElytraFlying();
		}
	}

	public static final class HoleSnap extends Mod {
		private final NumSetting range = add(new NumSetting("Range", 4.0D, 1.0D, 8.0D, 1.0D));
		private final NumSetting speed = add(new NumSetting("Speed", 0.28D, 0.1D, 0.6D, 0.02D)
				.describe("Blocks per tick. 0.28 is sprinting speed."));
		private net.minecraft.util.math.BlockPos goal;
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
			java.util.List<net.minecraft.util.math.BlockPos> holes = net.fluxus.util.Holes
					.around(new net.minecraft.util.math.BlockPos(mc.player), range.getI(), 3, 0);
			for (int i = 0; i < holes.size(); ++i) {
				double d = mc.player.getDistanceSqToCenter(holes.get(i));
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
			EntityPlayerSP p = mc.player;
			double dx = (double) goal.getX() + 0.5D - p.posX;
			double dz = (double) goal.getZ() + 0.5D - p.posZ;
			double dist = Math.sqrt(dx * dx + dz * dz);
			if (++ticks > 60 || dist < 0.1D && p.posY < (double) goal.getY() + 0.3D) {
				p.motionX = p.motionZ = 0.0D;
				setEnabled(false);
				return;
			}
			double v = Math.min(speed.get(), dist);
			p.motionX = dist < 0.001D ? 0.0D : dx / dist * v;
			p.motionZ = dist < 0.001D ? 0.0D : dz / dist * v;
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

		public void setWaypoint(double x, double z) {
			wx = x;
			wz = z;
			waypoint = true;
		}

		public void clearWaypoint() {
			waypoint = false;
		}

		public Goto() {
			super("Goto", "Walks to the nearest target using normal movement", Category.MOVEMENT);
			sessionOnly = true;
		}

		@Override
		public void onDisable() {
			waypoint = false;
			releaseKey(mc.gameSettings.keyBindForward);
			releaseKey(mc.gameSettings.keyBindJump);
		}

		@Override
		public void onNewPlayer() {
			// those coordinates belong to another world, or you died on the way
			if (waypoint) {
				setEnabled(false);
				FluxusClient.chat("goto stopped");
			}
		}

		private void walkTo(double tx, double tz) {
			double dx = tx - mc.player.posX;
			double dz = tz - mc.player.posZ;
			mc.player.rotationYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
			KeyBinding.setKeyBindState(mc.gameSettings.keyBindForward.getKeyCode(), true);
			KeyBinding.setKeyBindState(mc.gameSettings.keyBindJump.getKeyCode(),
					jump.get() && mc.player.isCollidedHorizontally && mc.player.onGround);
		}

		private void stopWalking() {
			releaseKey(mc.gameSettings.keyBindForward);
			releaseKey(mc.gameSettings.keyBindJump);
		}

		@Override
		public void onTick() {
			if (mc.currentScreen != null) {
				stopWalking();
				return;
			}
			// a fixed waypoint from the .goto command wins over chasing entities
			if (waypoint) {
				double dx = wx - mc.player.posX;
				double dz = wz - mc.player.posZ;
				if (dx * dx + dz * dz <= stop.get() * stop.get()) {
					// off, or it would go on to chase the nearest player
					setEnabled(false);
					net.fluxus.FluxusClient.chat("arrived");
					return;
				}
				walkTo(wx, wz);
				return;
			}
			net.minecraft.entity.Entity best = null;
			double bestDist = search.get();
			java.util.List<net.minecraft.entity.Entity> list = mc.world.loadedEntityList;
			for (int i = 0; i < list.size(); ++i) {
				net.minecraft.entity.Entity e = list.get(i);
				boolean ok = e instanceof net.minecraft.entity.player.EntityPlayer
						? players.get() && !net.fluxus.FluxusClient.isProtected(e)
						: (e instanceof net.minecraft.entity.monster.IMob ? mobs.get() : false);
				if (!ok || !net.fluxus.util.Targeting.isAttackable(mc.player, e)) {
					continue;
				}
				double d = (double) mc.player.getDistanceToEntity(e);
				if (d < bestDist) {
					bestDist = d;
					best = e;
				}
			}
			if (best == null || bestDist <= stop.get()) {
				stopWalking();
				return;
			}
			walkTo(best.posX, best.posZ);
		}

		@Override
		public String getSuffix() {
			return stop.display();
		}
	}

}
