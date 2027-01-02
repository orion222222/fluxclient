/*
 * Part of FluxusXP. The behaviour of these modules is adapted to Minecraft 26.2 from Wurst7,
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors, https://github.com/Wurst-Imperium/Wurst7
 * Licensed under the GNU General Public License, version 3: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.fluxus.hacks;

import java.util.ArrayList;
import java.util.List;

import net.fluxus.FluxusClient;
import net.fluxus.module.Category;
import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.ModeSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.util.Draw;
import net.fluxus.util.Explosions;
import net.fluxus.util.Holes;
import net.fluxus.util.MoveUtil;
import net.fluxus.util.Place;
import net.fluxus.util.Targeting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Crystal and bed fighting plus the block and item modules that go with it. */
public final class CrystalHacks {

	private CrystalHacks() {
	}

	static Vec3 topOf(BlockPos pos) {
		return new Vec3((double) pos.getX() + 0.5D, (double) pos.getY() + 1.0D, (double) pos.getZ() + 0.5D);
	}

	static Vec3 middleOf(BlockPos pos) {
		return new Vec3((double) pos.getX() + 0.5D, (double) pos.getY() + 0.5D, (double) pos.getZ() + 0.5D);
	}

	/** picks a block before the movement packet, looks at it during the packet and clicks it afterwards */
	abstract static class Placer extends Mod {
		private final BoolSetting rotate = new BoolSetting("Rotate", true)
				.describe("Looks at the clicked face server-side. Your own view does not move.");
		private final NumSetting delay = new NumSetting("Delay (ticks)", 0.0D, 0.0D, 10.0D, 1.0D);
		private Place.Plan plan;
		private int slot;
		private int cooldown;
		private boolean ready;

		Placer(String name, String description) {
			super(name, description, Category.COMBAT);
		}

		final void addCommon() {
			add(rotate);
			add(delay);
		}

		abstract int slot();

		abstract Place.Plan next();

		@Override
		public void onPreUpdate() {
			plan = null;
			if (cooldown > 0) {
				--cooldown;
				return;
			}
			if (mc.player.isDeadOrDying() || mc.gui.screen() instanceof AbstractContainerScreen || mc.player.isUsingItem()) {
				return;
			}
			slot = slot();
			if (slot >= 0) {
				plan = next();
			}
		}

		@Override
		public void onPreMotion() {
			ready = plan != null && (!rotate.get() || FluxusClient.faceServerSide(plan.hit));
		}

		@Override
		public void onPostMotion() {
			if (ready && plan != null && (!rotate.get() || FluxusClient.aimed())) {
				Place.click(plan, slot);
				cooldown = delay.getI();
			}
			ready = false;
			plan = null;
		}

		@Override
		public void onDisable() {
			plan = null;
			ready = false;
		}
	}

	public static final class CrystalAura extends Mod {
		private final NumSetting cps = add(new NumSetting("CPS", 10.0D, 1.0D, 20.0D, 1.0D)
				.describe("Crystals placed and broken per second, counted separately."));
		private final NumSetting targetRange = add(new NumSetting("Target range", 10.0D, 1.0D, 16.0D, 0.5D)
				.describe("Only fights targets within this distance."));
		private final NumSetting reach = add(new NumSetting("Reach", 4.8D, 1.0D, 6.0D, 0.1D)
				.describe("How far away a crystal can be placed or broken."));
		private final NumSetting walls = add(new NumSetting("Wall range", 4.8D, 0.0D, 6.0D, 0.1D)
				.describe("Reach for crystals behind a wall. The 26.2 server itself has no check for walls."));
		private final NumSetting scan = add(new NumSetting("Scan radius", 3.0D, 1.0D, 6.0D, 1.0D)
				.describe("How many blocks around the target are checked for a place to put a crystal."));
		private final ModeSetting targetMode = add(
				new ModeSetting("Target mode", new String[] { "Closest", "Lowest health", "Most damage" }, 0)
						.describe("Most damage compares every target in range, the other two fight a single one."));
		private final ModeSetting placeMode = add(new ModeSetting("Place mode", new String[] { "Single", "MultiPlace" }, 0)
				.describe("Single waits until the last crystal is gone. MultiPlace keeps several crystals standing."));
		private final NumSetting minDamage = add(new NumSetting("Min damage", 5.0D, 1.0D, 20.0D, 0.5D)
				.describe("Won't place unless the blast deals at least this much after cover and armor."));
		private final NumSetting finish = add(new NumSetting("Finish below (hearts)", 4.0D, 0.0D, 10.0D, 0.5D)
				.describe("Ignores Min damage on a target with this little health left, so a small blast can finish it. 0 is off."));
		private final NumSetting maxSelf = add(new NumSetting("Max self damage", 8.0D, 1.0D, 20.0D, 0.5D)
				.describe("Won't place or detonate if the blast would deal more than this to you."));
		private final BoolSetting noSuicide = add(new BoolSetting("Anti suicide", true)
				.describe("Never sets off a crystal that would kill you, whatever the limit above says."));
		private final BoolSetting place = add(new BoolSetting("Place", true));
		private final BoolSetting breaking = add(new BoolSetting("Break", true));
		private final BoolSetting instant = add(new BoolSetting("Instant replace", true)
				.describe("Places again on the next tick instead of waiting for the server to remove the old crystal."));
		private final BoolSetting rotate = add(new BoolSetting("Rotation", true)
				.describe("Looks at the crystal server-side. Your own view does not move."));
		private final NumSetting turn = add(new NumSetting("Rotation speed", 180.0D, 10.0D, 180.0D, 10.0D)
				.describe("Degrees per tick. Nothing is clicked until the turn is finished."));
		private final ModeSetting equip = add(new ModeSetting("Auto switch", new String[] { "Silent", "Physical", "Off" }, 0)
				.describe("Silent holds the crystal only for the click. Physical switches your hand and stays there."));
		private final BoolSetting pauseEat = add(new BoolSetting("Pause while eating", true));
		private final BoolSetting pauseMine = add(new BoolSetting("Pause while mining", false));
		private final BoolSetting players = add(new BoolSetting("Players", true));
		private final BoolSetting hostile = add(new BoolSetting("Hostile mobs", false));
		private final BoolSetting skipInvisible = add(new BoolSetting("Ignore invisible", false));
		private final NumSetting ahead = add(new NumSetting("Extrapolation", 0.0D, 0.0D, 5.0D, 1.0D)
				.describe("Plans for where the target will be this many ticks from now."));
		private final BoolSetting show = add(new BoolSetting("Show placement", true));

		/** crystals that were just hit: they count as gone until the given tick */
		private final int[] goneId = new int[16];
		private final int[] goneUntil = new int[16];
		private int goneNext;
		private int ticks;
		private double placeBudget;
		private double breakBudget;
		private List<LivingEntity> targets = new ArrayList<LivingEntity>();
		private BlockPos placeAt;
		private EndCrystal breakAt;
		private double shownDamage;
		/** there was a spot, but the blast would hurt you too much */
		private boolean tooRisky;
		private boolean ready;
		private boolean hitting;

		public CrystalAura() {
			super("CrystalAura", "Places and detonates end crystals on targets", Category.COMBAT);
		}

		@Override
		public void onEnable() {
			placeBudget = breakBudget = 1.0D;
			for (int i = 0; i < goneUntil.length; ++i) {
				goneUntil[i] = 0;
			}
		}

		@Override
		public void onNewPlayer() {
			onEnable();
		}

		@Override
		public void onDisable() {
			placeAt = null;
			breakAt = null;
			ready = false;
			targets.clear();
		}

		private boolean paused() {
			LocalPlayer p = mc.player;
			return p.getHealth() <= 0.0F || mc.gui.screen() instanceof AbstractContainerScreen
					|| pauseEat.get() && p.isUsingItem() && p.getUseItem().has(DataComponents.FOOD)
					|| pauseMine.get() && mc.gameMode.isDestroying();
		}

		private void pickTargets() {
			targets = Targeting.enemies(targetRange.get(), players.get(), hostile.get(), !skipInvisible.get());
			if (targetMode.is("Most damage") || targets.size() < 2) {
				return;
			}
			LivingEntity best = null;
			double bestScore = Double.MAX_VALUE;
			for (int i = 0; i < targets.size(); ++i) {
				LivingEntity e = targets.get(i);
				double score = targetMode.is("Closest") ? mc.player.distanceToSqr(e)
						: (double) (e.getHealth() + e.getAbsorptionAmount());
				if (score < bestScore) {
					bestScore = score;
					best = e;
				}
			}
			targets.clear();
			targets.add(best);
		}

		/** the most any target takes from a blast at c, 0 if that can't beat atLeast */
		private double damageAt(Vec3 c, double atLeast) {
			double best = 0.0D;
			for (int i = 0; i < targets.size(); ++i) {
				LivingEntity e = targets.get(i);
				double dx = (e.getX() - e.xo) * ahead.get();
				double dz = (e.getZ() - e.zo) * ahead.get();
				// cheap bound first, the real thing casts dozens of rays; 1.5 is the hard difficulty factor
				if (Explosions.raw(c, Explosions.CRYSTAL, e, dx, dz) * 1.5D < atLeast) {
					continue;
				}
				best = Math.max(best, Explosions.damage(c, Explosions.CRYSTAL, e, dx, dz));
			}
			return best;
		}

		private boolean safe(Vec3 c) {
			return safeFrom(c, Explosions.CRYSTAL, maxSelf.get(), noSuicide.get());
		}

		private boolean gone(int id) {
			for (int i = 0; i < goneId.length; ++i) {
				if (goneId[i] == id && goneUntil[i] > ticks) {
					return true;
				}
			}
			return false;
		}

		@Override
		public void onPreUpdate() {
			++ticks;
			double rate = cps.get() / 20.0D;
			placeBudget = Math.min(1.0D, placeBudget + rate);
			breakBudget = Math.min(1.0D, breakBudget + rate);
			placeAt = null;
			breakAt = null;
			tooRisky = false;
			targets.clear();
			if (paused()) {
				return;
			}
			pickTargets();
			if (targets.isEmpty()) {
				return;
			}
			Vec3 eyes = mc.player.getEyePosition();
			if (breaking.get()) {
				double best = needed() * 0.5D;
				for (Entity e : mc.level.entitiesForRendering()) {
					if (!(e instanceof EndCrystal) || e.isRemoved() || gone(e.getId())) {
						continue;
					}
					Vec3 c = new Vec3(e.getX(), e.getY(), e.getZ());
					if (eyes.distanceTo(c) > reach.get()) {
						continue;
					}
					double d = damageAt(c, best);
					if (d >= best && Targeting.reachable(e, walls.get()) && safe(c)) {
						best = d;
						breakAt = (EndCrystal) e;
					}
				}
			}
			if (place.get() && (breakAt == null || placeMode.is("MultiPlace")) && hasCrystals()) {
				findPlace(eyes);
			}
		}

		/** the least damage worth a crystal right now */
		private double needed() {
			for (int i = 0; i < targets.size(); ++i) {
				LivingEntity e = targets.get(i);
				if ((double) (e.getHealth() + e.getAbsorptionAmount()) <= finish.get() * 2.0D) {
					return Math.min(1.5D, minDamage.get());
				}
			}
			return minDamage.get();
		}

		/** could a crystal standing at c be hit afterwards? through walls only as far as Wall range says */
		private boolean breakable(Vec3 eyes, Vec3 c) {
			return eyes.distanceTo(c) < walls.get() || mc.level.clip(new ClipContext(eyes, c.add(0.0D, 1.0D, 0.0D),
					ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS;
		}

		private void findPlace(Vec3 eyes) {
			int r = scan.getI();
			double best = needed();
			for (int t = 0; t < targets.size(); ++t) {
				BlockPos base = targets.get(t).blockPosition();
				for (int y = -r; y <= 1; ++y) {
					for (int x = -r; x <= r; ++x) {
						for (int z = -r; z <= r; ++z) {
							BlockPos pos = base.offset(x, y, z);
							Block b = mc.level.getBlockState(pos).getBlock();
							if (b != Blocks.OBSIDIAN && b != Blocks.BEDROCK) {
								continue;
							}
							Vec3 c = topOf(pos);
							if (eyes.distanceTo(c) > reach.get() || !free(pos.above())) {
								continue;
							}
							double d = damageAt(c, best);
							if (d < best || !breakable(eyes, c)) {
								continue;
							}
							if (!safe(c)) {
								tooRisky = true;
							} else {
								best = d;
								placeAt = pos;
								shownDamage = d;
							}
						}
					}
				}
			}
		}

		/** the game wants an empty block and two blocks of height without any entity in them */
		private boolean free(BlockPos pos) {
			if (!mc.level.isEmptyBlock(pos)) {
				return false;
			}
			List<Entity> in = mc.level.getEntities((Entity) null,
					new AABB((double) pos.getX(), (double) pos.getY(), (double) pos.getZ(),
							(double) pos.getX() + 1.0D, (double) pos.getY() + 2.0D, (double) pos.getZ() + 1.0D));
			for (int i = 0; i < in.size(); ++i) {
				if (!in.get(i).isRemoved() && !gone(in.get(i).getId())) {
					return false;
				}
			}
			return true;
		}

		@Override
		public void onPreMotion() {
			ready = false;
			Vec3 look;
			if (breakAt != null && breakBudget >= 1.0D) {
				hitting = true;
				look = new Vec3(breakAt.getX(), breakAt.getY() + 0.5D, breakAt.getZ());
			} else if (placeAt != null && placeBudget >= 1.0D) {
				hitting = false;
				look = topOf(placeAt);
			} else {
				return;
			}
			ready = !rotate.get() || FluxusClient.faceServerSide(look, turn.getF());
		}

		@Override
		public void onPostMotion() {
			if (!ready || rotate.get() && !FluxusClient.aimed()) {
				return;
			}
			ready = false;
			if (hitting) {
				mc.gameMode.attack(mc.player, breakAt);
				mc.player.swing(InteractionHand.MAIN_HAND);
				breakBudget -= 1.0D;
				if (instant.get()) {
					goneId[goneNext] = breakAt.getId();
					goneUntil[goneNext] = ticks + 10;
					goneNext = (goneNext + 1) % goneId.length;
				}
				return;
			}
			InteractionHand hand = InteractionHand.OFF_HAND;
			int old = mc.player.getInventory().getSelectedSlot();
			if (mc.player.getOffhandItem().getItem() != Items.END_CRYSTAL) {
				hand = InteractionHand.MAIN_HAND;
				int slot = mc.player.getMainHandItem().getItem() == Items.END_CRYSTAL ? old
						: Place.hotbar(Items.END_CRYSTAL);
				if (slot < 0) {
					return;
				}
				mc.player.getInventory().setSelectedSlot(slot);
			}
			Place.use(placeAt, Direction.UP, topOf(placeAt), hand);
			mc.player.swing(hand);
			placeBudget -= 1.0D;
			if (equip.is("Silent")) {
				mc.player.getInventory().setSelectedSlot(old);
			}
		}

		private boolean hasCrystals() {
			if (mc.player.getOffhandItem().getItem() == Items.END_CRYSTAL) {
				return true;
			}
			return equip.is("Off") ? mc.player.getMainHandItem().getItem() == Items.END_CRYSTAL
					: Place.hotbar(Items.END_CRYSTAL) >= 0;
		}

		@Override
		public void onRender3D(float pt) {
			if (show.get() && placeAt != null && !FluxusClient.freecamActive()) {
				highlight(new AABB(placeAt));
			}
		}

		@Override
		public String getSuffix() {
			return placeAt != null ? Double.toString((double) Math.round(shownDamage * 10.0D) / 10.0D)
					: (targets.isEmpty() ? null : (tooRisky && breakAt == null ? "too risky" : targets.get(0).getName().getString()));
		}
	}

	static void highlight(AABB world) {
		Draw.box(world, 0xE6FFFFFF, 0x40FFFFFF);
	}

	static boolean safeFrom(Vec3 c, float size, double limit, boolean keepAlive) {
		LocalPlayer p = Minecraft.getInstance().player;
		double d = Explosions.damage(c, size, p, 0.0D, 0.0D);
		return d <= limit && (!keepAlive || d < (double) (p.getHealth() + p.getAbsorptionAmount()) - 0.5D)
				&& FluxusClient.blastAllowed(c, size);
	}

	public static final class Surround extends Placer {
		private static final Direction[] RING = { Direction.NORTH, Direction.EAST, Direction.SOUTH,
				Direction.WEST };
		private final BoolSetting center = add(new BoolSetting("Center", true)
				.describe("Walks to the middle of the block first, otherwise your own body can be in the way."));
		private final BoolSetting keep = add(new BoolSetting("Keep replacing", true)
				.describe("Stays on and puts broken blocks back. Off: turns itself off once all four sides stand."));
		private final BoolSetting leave = add(new BoolSetting("Off when you move up", true)
				.describe("Turns itself off when you jump or step out."));
		private double startY;
		private double lastY;

		public Surround() {
			super("Surround", "Walls obsidian around your feet against crystals");
			addCommon();
		}

		@Override
		public void onEnable() {
			startY = lastY = mc.player.getY();
		}

		@Override
		public void onNewPlayer() {
			onEnable();
		}

		@Override
		int slot() {
			int s = Place.hotbarBlock(Blocks.OBSIDIAN);
			return s >= 0 ? s : Place.hotbarBlock(Blocks.ENDER_CHEST);
		}

		@Override
		public void onPreUpdate() {
			LocalPlayer p = mc.player;
			if (Math.abs(p.getY() - lastY) > 2.0D) {
				// put somewhere else by the server, as on joining: that isn't moving up
				startY = p.getY();
			}
			lastY = p.getY();
			if (leave.get() && p.getY() > startY + 0.4D) {
				setEnabled(false);
				return;
			}
			startY = Math.min(startY, p.getY());
			if (center.get() && p.onGround() && !MoveUtil.isMoving(p)) {
				double dx = (double) Mth.floor(p.getX()) + 0.5D - p.getX();
				double dz = (double) Mth.floor(p.getZ()) + 0.5D - p.getZ();
				if (dx * dx + dz * dz > 0.01D) {
					MoveUtil.setFlat(p, Math.max(-0.2D, Math.min(0.2D, dx)), Math.max(-0.2D, Math.min(0.2D, dz)));
				}
			}
			super.onPreUpdate();
		}

		@Override
		Place.Plan next() {
			if (!mc.player.onGround()) {
				return null;
			}
			// half a block up so that standing on a chest or soul sand still gives the right layer
			BlockPos feet = BlockPos.containing(mc.player.getX(), mc.player.getY() + 0.5D, mc.player.getZ());
			boolean complete = true;
			for (int i = 0; i < RING.length; ++i) {
				BlockPos pos = feet.relative(RING[i]);
				if (!mc.level.getBlockState(pos).canBeReplaced()) {
					continue;
				}
				complete = false;
				Place.Plan p = Place.find(pos, 5.0D);
				if (p != null) {
					return p;
				}
			}
			if (complete && !keep.get()) {
				setEnabled(false);
			}
			return null;
		}
	}

	public static final class HoleFiller extends Placer {
		private final NumSetting reach = add(new NumSetting("Reach", 4.5D, 1.0D, 6.0D, 0.1D));
		private final BoolSetting nearEnemy = add(new BoolSetting("Only near enemies", true)
				.describe("Only fills holes an enemy could drop into soon."));
		private final NumSetting enemyRange = add(new NumSetting("Enemy distance", 3.0D, 1.0D, 8.0D, 0.5D)
				.describe("How close an enemy has to be to the hole."));

		public HoleFiller() {
			super("HoleFiller", "Fills safe holes with obsidian before enemies get into them");
			addCommon();
		}

		@Override
		int slot() {
			return Place.hotbarBlock(Blocks.OBSIDIAN);
		}

		@Override
		Place.Plan next() {
			List<LivingEntity> enemies = null;
			if (nearEnemy.get()) {
				enemies = Targeting.enemies(reach.get() + enemyRange.get() + 1.0D, true, false, true);
				if (enemies.isEmpty()) {
					return null;
				}
			}
			BlockPos me = mc.player.blockPosition();
			List<BlockPos> holes = Holes.around(me, Mth.ceil(reach.get()), 3, 1);
			for (int i = 0; i < holes.size(); ++i) {
				BlockPos h = holes.get(i);
				if (h.equals(me) || enemies != null && !close(h, enemies)) {
					continue;
				}
				Place.Plan p = Place.find(h, reach.get());
				if (p != null) {
					return p;
				}
			}
			return null;
		}

		private boolean close(BlockPos h, List<LivingEntity> enemies) {
			double max = enemyRange.get() * enemyRange.get();
			for (int i = 0; i < enemies.size(); ++i) {
				if (enemies.get(i).distanceToSqr((double) h.getX() + 0.5D, (double) h.getY(),
						(double) h.getZ() + 0.5D) <= max) {
					return true;
				}
			}
			return false;
		}
	}

	/** Beds only explode where you can't sleep: in the Nether, the End and worlds with such a rule. */
	public static final class BedBomber extends Mod {
		private final NumSetting reach = add(new NumSetting("Reach", 4.5D, 1.0D, 6.0D, 0.1D));
		private final NumSetting targetRange = add(new NumSetting("Target range", 6.0D, 1.0D, 16.0D, 0.5D));
		private final NumSetting minDamage = add(new NumSetting("Min damage", 4.0D, 1.0D, 20.0D, 0.5D));
		private final NumSetting maxSelf = add(new NumSetting("Max self damage", 8.0D, 1.0D, 20.0D, 0.5D)
				.describe("Won't place or set off a bed that would deal more than this to you, or kill you."));
		private final BoolSetting place = add(new BoolSetting("Place", true));
		private final BoolSetting hostile = add(new BoolSetting("Hostile mobs", false));
		private final NumSetting delay = add(new NumSetting("Delay (ticks)", 4.0D, 1.0D, 20.0D, 1.0D));
		private final BoolSetting rotate = add(new BoolSetting("Rotate", true));
		private BlockPos detonateAt;
		private Place.Plan plan;
		private boolean ready;
		private int cooldown;

		public BedBomber() {
			super("BedBomber", "Places and detonates beds on targets where beds explode", Category.COMBAT);
		}

		@Override
		public void onDisable() {
			detonateAt = null;
			plan = null;
			ready = false;
		}

		private static int bedSlot() {
			for (int i = 0; i < 9; ++i) {
				if (Minecraft.getInstance().player.getInventory().getItem(i).is(ItemTags.BEDS)) {
					return i;
				}
			}
			return -1;
		}

		private double damageAt(Vec3 c, List<LivingEntity> targets) {
			double best = 0.0D;
			for (int i = 0; i < targets.size(); ++i) {
				best = Math.max(best, Explosions.damage(c, Explosions.BED, targets.get(i), 0.0D, 0.0D));
			}
			return best;
		}

		/** which way the head of a bed points when this spot is clicked */
		private Direction bedFacing(Vec3 hit) {
			float yaw = rotate.get() ? Targeting.rotationsTo(mc.player, hit)[0] : mc.player.getYRot();
			return Direction.fromYRot((double) yaw);
		}

		private boolean floor(BlockPos pos) {
			BlockState s = mc.level.getBlockState(pos);
			return s.isCollisionShapeFullBlock(mc.level, pos) && !Place.reactsToClick(s.getBlock())
					&& mc.level.getBlockState(pos.above()).canBeReplaced();
		}

		@Override
		public void onPreUpdate() {
			detonateAt = null;
			plan = null;
			if (cooldown > 0) {
				--cooldown;
				return;
			}
			// where you can sleep, a bed does not explode
			if (!mc.level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, mc.player.blockPosition()).explodes() || mc.player.isDeadOrDying() || mc.player.isShiftKeyDown()
					|| mc.gui.screen() instanceof AbstractContainerScreen) {
				return;
			}
			List<LivingEntity> targets = Targeting.enemies(targetRange.get(), true, hostile.get(), true);
			if (targets.isEmpty()) {
				return;
			}
			Vec3 eyes = mc.player.getEyePosition();
			BlockPos me = BlockPos.containing(eyes);
			int r = Mth.ceil(reach.get());
			int slot = place.get() ? bedSlot() : -1;
			double bestBed = 1.0D;
			double bestSpot = minDamage.get();
			for (int y = -r; y <= r; ++y) {
				for (int x = -r; x <= r; ++x) {
					for (int z = -r; z <= r; ++z) {
						BlockPos pos = me.offset(x, y, z);
						if (eyes.distanceTo(middleOf(pos)) > reach.get()) {
							continue;
						}
						BlockState s = mc.level.getBlockState(pos);
						if (s.getBlock() instanceof BedBlock) {
							BlockPos head = s.getValue(BedBlock.PART) == BedPart.HEAD ? pos
									: pos.relative(s.getValue(BedBlock.FACING));
							Vec3 c = middleOf(head);
							double d = damageAt(c, targets);
							if (d >= bestBed && safeFrom(c, Explosions.BED, maxSelf.get(), true)) {
								bestBed = d;
								detonateAt = pos;
							}
						} else if (slot >= 0 && detonateAt == null && floor(pos)) {
							Place.Plan p = new Place.Plan(pos, Direction.UP);
							if (eyes.y <= p.hit.y || eyes.distanceTo(p.hit) > reach.get()) {
								continue;
							}
							BlockPos head = pos.relative(bedFacing(p.hit));
							if (!floor(head)) {
								continue;
							}
							Vec3 c = middleOf(head.above());
							double d = damageAt(c, targets);
							if (d >= bestSpot && safeFrom(c, Explosions.BED, maxSelf.get(), true)) {
								bestSpot = d;
								plan = p;
							}
						}
					}
				}
			}
		}

		@Override
		public void onPreMotion() {
			Vec3 look = detonateAt != null ? middleOf(detonateAt) : (plan != null ? plan.hit : null);
			ready = look != null && (!rotate.get() || FluxusClient.faceServerSide(look));
		}

		@Override
		public void onPostMotion() {
			if (!ready || rotate.get() && !FluxusClient.aimed()) {
				return;
			}
			ready = false;
			cooldown = delay.getI();
			if (detonateAt != null) {
				Place.use(detonateAt, Direction.UP, middleOf(detonateAt), InteractionHand.MAIN_HAND);
				mc.player.swing(InteractionHand.MAIN_HAND);
				return;
			}
			int slot = bedSlot();
			if (slot >= 0) {
				Place.click(plan, slot);
			}
		}
	}

	public static final class AutoGapple extends Mod {
		private final NumSetting health = add(new NumSetting("Health", 7.0D, 1.0D, 10.0D, 0.5D)
				.describe("Starts eating below this many hearts. Absorption hearts count."));
		private final BoolSetting enchanted = add(new BoolSetting("Prefer enchanted", false));
		private int oldSlot = -1;

		public AutoGapple() {
			super("AutoGapple", "Eats a golden apple when your health gets low", Category.COMBAT);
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
			int slot = -1;
			if (mc.player.getHealth() > 0.0F && mc.gui.screen() == null && !mc.player.getAbilities().instabuild
					&& (double) (mc.player.getHealth() + mc.player.getAbsorptionAmount()) < health.get() * 2.0D) {
				slot = apple();
			}
			if (slot < 0) {
				stop();
				return;
			}
			if (oldSlot < 0) {
				// AutoEat hands back the slot it took first
				FluxusClient.autoEat.stop();
				oldSlot = mc.player.getInventory().getSelectedSlot();
			}
			mc.player.getInventory().setSelectedSlot(slot);
			MoveUtil.hold(mc.options.keyUse);
			if (!mc.player.isUsingItem()) {
				mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
			}
		}

		private int apple() {
			int found = -1;
			for (int i = 0; i < 9; ++i) {
				ItemStack s = mc.player.getInventory().getItem(i);
				boolean strong = s.getItem() == Items.ENCHANTED_GOLDEN_APPLE;
				if (strong || s.getItem() == Items.GOLDEN_APPLE) {
					if (strong == enchanted.get()) {
						return i;
					}
					found = i;
				}
			}
			return found;
		}

		private void stop() {
			if (oldSlot < 0) {
				return;
			}
			MoveUtil.release(mc.options.keyUse);
			if (mc.player != null) {
				mc.player.getInventory().setSelectedSlot(oldSlot);
			}
			oldSlot = -1;
		}
	}

	public static final class AutoXP extends Mod {
		private final NumSetting below = add(new NumSetting("Repair below %", 70.0D, 5.0D, 100.0D, 5.0D)
				.describe("Starts when a worn piece with Mending is below this much durability."));
		private final NumSetting until = add(new NumSetting("Repair until %", 95.0D, 5.0D, 100.0D, 5.0D));
		private final NumSetting delay = add(new NumSetting("Delay (ticks)", 1.0D, 0.0D, 20.0D, 1.0D));
		private static final EquipmentSlot[] ARMOR = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
				EquipmentSlot.FEET };
		private boolean repairing;
		private boolean ready;
		private int cooldown;

		public AutoXP() {
			super("AutoXP", "Throws experience bottles at your feet to mend your armor", Category.COMBAT);
		}

		@Override
		public void onDisable() {
			repairing = ready = false;
		}

		@Override
		public void onPreUpdate() {
			double worst = 100.0D;
			for (int i = 0; i < ARMOR.length; ++i) {
				ItemStack s = mc.player.getItemBySlot(ARMOR[i]);
				if (s.isDamageableItem() && CombatHacks.level(s, Enchantments.MENDING) > 0) {
					worst = Math.min(worst, 100.0D - 100.0D * (double) s.getDamageValue() / (double) s.getMaxDamage());
				}
			}
			repairing = worst < (repairing ? Math.max(until.get(), below.get()) : below.get());
			if (cooldown > 0) {
				--cooldown;
			}
		}

		@Override
		public void onPreMotion() {
			ready = false;
			if (repairing && cooldown <= 0 && mc.gui.screen() == null && mc.player.getHealth() > 0.0F
					&& !mc.player.isUsingItem() && Place.hotbar(Items.EXPERIENCE_BOTTLE) >= 0) {
				Vec3 l = mc.player.getLookAngle();
				ready = FluxusClient.faceServerSide(new Vec3(mc.player.getX() + l.x * 0.01D, mc.player.getY(),
						mc.player.getZ() + l.z * 0.01D));
			}
		}

		@Override
		public void onPostMotion() {
			if (!ready || !FluxusClient.aimed()) {
				return;
			}
			ready = false;
			int old = mc.player.getInventory().getSelectedSlot();
			mc.player.getInventory().setSelectedSlot(Place.hotbar(Items.EXPERIENCE_BOTTLE));
			mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
			mc.player.getInventory().setSelectedSlot(old);
			cooldown = delay.getI();
		}
	}

}
