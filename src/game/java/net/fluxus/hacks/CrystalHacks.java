/*
 * Part of FluxusXP, licensed under the GNU General Public License, version 3:
 * https://www.gnu.org/licenses/gpl-3.0.txt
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
import net.fluxus.util.Explosions;
import net.fluxus.util.Holes;
import net.fluxus.util.Place;
import net.fluxus.util.RenderUtil;
import net.fluxus.util.Targeting;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Crystal and bed fighting plus the block and item modules that go with it. */
public final class CrystalHacks {

	private CrystalHacks() {
	}

	static Vec3d topOf(BlockPos pos) {
		return new Vec3d((double) pos.getX() + 0.5D, (double) pos.getY() + 1.0D, (double) pos.getZ() + 0.5D);
	}

	static Vec3d middleOf(BlockPos pos) {
		return new Vec3d((double) pos.getX() + 0.5D, (double) pos.getY() + 0.5D, (double) pos.getZ() + 0.5D);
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
			if (mc.player.getHealth() <= 0.0F || mc.currentScreen instanceof GuiContainer || mc.player.isHandActive()) {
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
		private final NumSetting walls = add(new NumSetting("Wall range", 3.0D, 0.0D, 6.0D, 0.1D)
				.describe("Reach for crystals behind a wall. 1.12.2 servers ignore hits through walls from 3 blocks on."));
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
		private List<EntityLivingBase> targets = new ArrayList<EntityLivingBase>();
		private BlockPos placeAt;
		private EntityEnderCrystal breakAt;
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
			EntityPlayerSP p = mc.player;
			return p.getHealth() <= 0.0F || mc.currentScreen instanceof GuiContainer
					|| pauseEat.get() && p.isHandActive() && p.getActiveItemStack().getItem() instanceof ItemFood
					|| pauseMine.get() && mc.playerController.getIsHittingBlock();
		}

		private void pickTargets() {
			targets = Targeting.enemies(targetRange.get(), players.get(), hostile.get(), !skipInvisible.get());
			if (targetMode.is("Most damage") || targets.size() < 2) {
				return;
			}
			EntityLivingBase best = null;
			double bestScore = Double.MAX_VALUE;
			for (int i = 0; i < targets.size(); ++i) {
				EntityLivingBase e = targets.get(i);
				double score = targetMode.is("Closest") ? mc.player.getDistanceSqToEntity(e)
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
		private double damageAt(Vec3d c, double atLeast) {
			double best = 0.0D;
			for (int i = 0; i < targets.size(); ++i) {
				EntityLivingBase e = targets.get(i);
				double dx = (e.posX - e.lastTickPosX) * ahead.get();
				double dz = (e.posZ - e.lastTickPosZ) * ahead.get();
				// cheap bound first, the real thing casts dozens of rays; 1.5 is the hard difficulty factor
				if (Explosions.raw(c, Explosions.CRYSTAL, e, dx, dz) * 1.5D < atLeast) {
					continue;
				}
				best = Math.max(best, Explosions.damage(c, Explosions.CRYSTAL, e, dx, dz));
			}
			return best;
		}

		private boolean safe(Vec3d c) {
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
			Vec3d eyes = mc.player.getPositionEyes(1.0F);
			if (breaking.get()) {
				double best = needed() * 0.5D;
				List<Entity> list = mc.world.loadedEntityList;
				for (int i = 0; i < list.size(); ++i) {
					Entity e = list.get(i);
					if (!(e instanceof EntityEnderCrystal) || e.isDead || gone(e.getEntityId())) {
						continue;
					}
					Vec3d c = new Vec3d(e.posX, e.posY, e.posZ);
					if (eyes.distanceTo(c) > reach.get()) {
						continue;
					}
					double d = damageAt(c, best);
					if (d >= best && Targeting.reachable(e, walls.get()) && safe(c)) {
						best = d;
						breakAt = (EntityEnderCrystal) e;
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
				EntityLivingBase e = targets.get(i);
				if ((double) (e.getHealth() + e.getAbsorptionAmount()) <= finish.get() * 2.0D) {
					return Math.min(1.5D, minDamage.get());
				}
			}
			return minDamage.get();
		}

		/** could a crystal standing at c be hit afterwards? servers look at its eye height, 1.7 blocks up */
		private boolean breakable(Vec3d eyes, Vec3d c) {
			return mc.player.getDistanceSq(c.xCoord, c.yCoord, c.zCoord) < walls.get() * walls.get()
					|| mc.world.rayTraceBlocks(eyes, c.addVector(0.0D, 1.7D, 0.0D), false, true, false) == null;
		}

		private void findPlace(Vec3d eyes) {
			int r = scan.getI();
			double best = needed();
			for (int t = 0; t < targets.size(); ++t) {
				BlockPos base = new BlockPos(targets.get(t));
				for (int y = -r; y <= 1; ++y) {
					for (int x = -r; x <= r; ++x) {
						for (int z = -r; z <= r; ++z) {
							BlockPos pos = base.add(x, y, z);
							Block b = mc.world.getBlockState(pos).getBlock();
							if (b != Blocks.OBSIDIAN && b != Blocks.BEDROCK) {
								continue;
							}
							Vec3d c = topOf(pos);
							if (eyes.distanceTo(c) > reach.get() || !free(pos.up())) {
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

		/** 1.12.2 wants two empty blocks without any entity in them */
		private boolean free(BlockPos pos) {
			if (!mc.world.isAirBlock(pos) || !mc.world.isAirBlock(pos.up())) {
				return false;
			}
			List<Entity> in = mc.world.getEntitiesWithinAABBExcludingEntity((Entity) null,
					new AxisAlignedBB((double) pos.getX(), (double) pos.getY(), (double) pos.getZ(),
							(double) pos.getX() + 1.0D, (double) pos.getY() + 2.0D, (double) pos.getZ() + 1.0D));
			for (int i = 0; i < in.size(); ++i) {
				if (!in.get(i).isDead && !gone(in.get(i).getEntityId())) {
					return false;
				}
			}
			return true;
		}

		@Override
		public void onPreMotion() {
			ready = false;
			Vec3d look;
			if (breakAt != null && breakBudget >= 1.0D) {
				hitting = true;
				look = new Vec3d(breakAt.posX, breakAt.posY + 0.5D, breakAt.posZ);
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
				mc.playerController.attackEntity(mc.player, breakAt);
				mc.player.swingArm(EnumHand.MAIN_HAND);
				breakBudget -= 1.0D;
				if (instant.get()) {
					goneId[goneNext] = breakAt.getEntityId();
					goneUntil[goneNext] = ticks + 10;
					goneNext = (goneNext + 1) % goneId.length;
				}
				return;
			}
			EnumHand hand = EnumHand.OFF_HAND;
			int old = mc.player.inventory.currentItem;
			if (mc.player.getHeldItemOffhand().getItem() != Items.END_CRYSTAL) {
				hand = EnumHand.MAIN_HAND;
				int slot = mc.player.getHeldItemMainhand().getItem() == Items.END_CRYSTAL ? old
						: Place.hotbar(Items.END_CRYSTAL);
				if (slot < 0) {
					return;
				}
				mc.player.inventory.currentItem = slot;
			}
			mc.playerController.processRightClickBlock(mc.player, mc.world, placeAt, EnumFacing.UP, topOf(placeAt), hand);
			mc.player.swingArm(hand);
			placeBudget -= 1.0D;
			if (equip.is("Silent")) {
				mc.player.inventory.currentItem = old;
			}
		}

		private boolean hasCrystals() {
			if (mc.player.getHeldItemOffhand().getItem() == Items.END_CRYSTAL) {
				return true;
			}
			return equip.is("Off") ? mc.player.getHeldItemMainhand().getItem() == Items.END_CRYSTAL
					: Place.hotbar(Items.END_CRYSTAL) >= 0;
		}

		@Override
		public void onRender3D(float pt) {
			if (show.get() && placeAt != null && !FluxusClient.freecamActive()) {
				highlight(new AxisAlignedBB(placeAt), pt);
			}
		}

		@Override
		public String getSuffix() {
			return placeAt != null ? Double.toString((double) Math.round(shownDamage * 10.0D) / 10.0D)
					: (targets.isEmpty() ? null : (tooRisky && breakAt == null ? "too risky" : targets.get(0).getName()));
		}
	}

	static void highlight(AxisAlignedBB world, float pt) {
		AxisAlignedBB bb = RenderUtil.toCamera(world, pt);
		RenderUtil.begin3D(false);
		try {
			RenderUtil.fill(bb, 1.0F, 0.25F);
			RenderUtil.box(bb, 1.0F, 1.0F, 1.0F, 0.9F);
		} finally {
			RenderUtil.end3D(false);
		}
	}

	static boolean safeFrom(Vec3d c, float size, double limit, boolean keepAlive) {
		EntityPlayerSP p = net.minecraft.client.Minecraft.getMinecraft().player;
		double d = Explosions.damage(c, size, p, 0.0D, 0.0D);
		return d <= limit && (!keepAlive || d < (double) (p.getHealth() + p.getAbsorptionAmount()) - 0.5D)
				&& FluxusClient.blastAllowed(c, size);
	}

	public static final class Surround extends Placer {
		private static final EnumFacing[] RING = { EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH,
				EnumFacing.WEST };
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
			startY = lastY = mc.player.posY;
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
			EntityPlayerSP p = mc.player;
			if (Math.abs(p.posY - lastY) > 2.0D) {
				// put somewhere else by the server, as on joining: that isn't moving up
				startY = p.posY;
			}
			lastY = p.posY;
			if (leave.get() && p.posY > startY + 0.4D) {
				setEnabled(false);
				return;
			}
			startY = Math.min(startY, p.posY);
			if (center.get() && p.onGround && !net.fluxus.util.MoveUtil.isMoving(p)) {
				double dx = (double) MathHelper.floor(p.posX) + 0.5D - p.posX;
				double dz = (double) MathHelper.floor(p.posZ) + 0.5D - p.posZ;
				if (dx * dx + dz * dz > 0.01D) {
					p.motionX = Math.max(-0.2D, Math.min(0.2D, dx));
					p.motionZ = Math.max(-0.2D, Math.min(0.2D, dz));
				}
			}
			super.onPreUpdate();
		}

		@Override
		Place.Plan next() {
			if (!mc.player.onGround) {
				return null;
			}
			// half a block up so that standing on a chest or soul sand still gives the right layer
			BlockPos feet = new BlockPos(mc.player.posX, mc.player.posY + 0.5D, mc.player.posZ);
			boolean complete = true;
			for (int i = 0; i < RING.length; ++i) {
				BlockPos pos = feet.offset(RING[i]);
				if (!mc.world.getBlockState(pos).getBlock().isReplaceable(mc.world, pos)) {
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
			List<EntityLivingBase> enemies = null;
			if (nearEnemy.get()) {
				enemies = Targeting.enemies(reach.get() + enemyRange.get() + 1.0D, true, false, true);
				if (enemies.isEmpty()) {
					return null;
				}
			}
			BlockPos me = new BlockPos(mc.player);
			List<BlockPos> holes = Holes.around(me, MathHelper.ceil(reach.get()), 3, 1);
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

		private boolean close(BlockPos h, List<EntityLivingBase> enemies) {
			double max = enemyRange.get() * enemyRange.get();
			for (int i = 0; i < enemies.size(); ++i) {
				if (enemies.get(i).getDistanceSq((double) h.getX() + 0.5D, (double) h.getY(),
						(double) h.getZ() + 0.5D) <= max) {
					return true;
				}
			}
			return false;
		}
	}

	/** Beds only explode in the Nether and the End. */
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
			super("BedBomber", "Places and detonates beds on targets (Nether and End only)", Category.COMBAT);
		}

		@Override
		public void onDisable() {
			detonateAt = null;
			plan = null;
			ready = false;
		}

		private double damageAt(Vec3d c, List<EntityLivingBase> targets) {
			double best = 0.0D;
			for (int i = 0; i < targets.size(); ++i) {
				best = Math.max(best, Explosions.damage(c, Explosions.BED, targets.get(i), 0.0D, 0.0D));
			}
			return best;
		}

		/** which way the head of a bed points when this spot is clicked */
		private EnumFacing bedFacing(Vec3d hit) {
			float yaw = rotate.get() ? Targeting.rotationsTo(mc.player, hit)[0] : mc.player.rotationYaw;
			return EnumFacing.getHorizontal(MathHelper.floor((double) (yaw * 4.0F / 360.0F) + 0.5D) & 3);
		}

		private boolean floor(BlockPos pos) {
			IBlockState s = mc.world.getBlockState(pos);
			BlockPos up = pos.up();
			return s.isFullyOpaque() && !Place.reactsToClick(s.getBlock())
					&& mc.world.getBlockState(up).getBlock().isReplaceable(mc.world, up);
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
			if (mc.world.provider.canRespawnHere() || mc.player.getHealth() <= 0.0F || mc.player.isSneaking()
					|| mc.currentScreen instanceof GuiContainer) {
				return;
			}
			List<EntityLivingBase> targets = Targeting.enemies(targetRange.get(), true, hostile.get(), true);
			if (targets.isEmpty()) {
				return;
			}
			Vec3d eyes = mc.player.getPositionEyes(1.0F);
			BlockPos me = new BlockPos(eyes);
			int r = MathHelper.ceil(reach.get());
			int slot = place.get() ? Place.hotbar(Items.BED) : -1;
			double bestBed = 1.0D;
			double bestSpot = minDamage.get();
			for (int y = -r; y <= r; ++y) {
				for (int x = -r; x <= r; ++x) {
					for (int z = -r; z <= r; ++z) {
						BlockPos pos = me.add(x, y, z);
						if (eyes.distanceTo(middleOf(pos)) > reach.get()) {
							continue;
						}
						IBlockState s = mc.world.getBlockState(pos);
						if (s.getBlock() == Blocks.BED) {
							BlockPos head = s.getValue(BlockBed.PART) == BlockBed.EnumPartType.HEAD ? pos
									: pos.offset(s.getValue(BlockBed.FACING));
							// just above the mattress: the server removes the bed before the blast
							Vec3d c = middleOf(head).addVector(0.0D, 0.1D, 0.0D);
							double d = damageAt(c, targets);
							if (d >= bestBed && safeFrom(c, Explosions.BED, maxSelf.get(), true)) {
								bestBed = d;
								detonateAt = pos;
							}
						} else if (slot >= 0 && detonateAt == null && floor(pos)) {
							Place.Plan p = new Place.Plan(pos, EnumFacing.UP);
							if (eyes.yCoord <= p.hit.yCoord || eyes.distanceTo(p.hit) > reach.get()) {
								continue;
							}
							BlockPos head = pos.offset(bedFacing(p.hit));
							if (!floor(head)) {
								continue;
							}
							Vec3d c = middleOf(head.up());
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
			Vec3d look = detonateAt != null ? middleOf(detonateAt) : (plan != null ? plan.hit : null);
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
				mc.playerController.processRightClickBlock(mc.player, mc.world, detonateAt, EnumFacing.UP,
						middleOf(detonateAt), EnumHand.MAIN_HAND);
				mc.player.swingArm(EnumHand.MAIN_HAND);
				return;
			}
			int slot = Place.hotbar(Items.BED);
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
			if (mc.player.getHealth() > 0.0F && mc.currentScreen == null && !mc.player.capabilities.isCreativeMode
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
				oldSlot = mc.player.inventory.currentItem;
			}
			mc.player.inventory.currentItem = slot;
			KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(), true);
			if (!mc.player.isHandActive()) {
				mc.playerController.processRightClick(mc.player, mc.world, EnumHand.MAIN_HAND);
			}
		}

		private int apple() {
			int found = -1;
			for (int i = 0; i < 9; ++i) {
				ItemStack s = mc.player.inventory.getStackInSlot(i);
				if (s.getItem() == Items.GOLDEN_APPLE) {
					if (s.getMetadata() == 1 == enchanted.get()) {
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
			MovementHacks.releaseKey(mc.gameSettings.keyBindUseItem);
			if (mc.player != null) {
				mc.player.inventory.currentItem = oldSlot;
			}
			oldSlot = -1;
		}
	}

	public static final class AutoXP extends Mod {
		private final NumSetting below = add(new NumSetting("Repair below %", 70.0D, 5.0D, 100.0D, 5.0D)
				.describe("Starts when a worn piece with Mending is below this much durability."));
		private final NumSetting until = add(new NumSetting("Repair until %", 95.0D, 5.0D, 100.0D, 5.0D));
		private final NumSetting delay = add(new NumSetting("Delay (ticks)", 1.0D, 0.0D, 20.0D, 1.0D));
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
			for (int i = 0; i < 4; ++i) {
				ItemStack s = mc.player.inventory.armorItemInSlot(i);
				if (s.isItemStackDamageable() && EnchantmentHelper.getEnchantmentLevel(Enchantments.MENDING, s) > 0) {
					worst = Math.min(worst, 100.0D - 100.0D * (double) s.getItemDamage() / (double) s.getMaxDamage());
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
			if (repairing && cooldown <= 0 && mc.currentScreen == null && mc.player.getHealth() > 0.0F
					&& !mc.player.isHandActive() && Place.hotbar(Items.EXPERIENCE_BOTTLE) >= 0) {
				Vec3d l = mc.player.getLookVec();
				ready = FluxusClient.faceServerSide(new Vec3d(mc.player.posX + l.xCoord * 0.01D, mc.player.posY,
						mc.player.posZ + l.zCoord * 0.01D));
			}
		}

		@Override
		public void onPostMotion() {
			if (!ready || !FluxusClient.aimed()) {
				return;
			}
			ready = false;
			int old = mc.player.inventory.currentItem;
			mc.player.inventory.currentItem = Place.hotbar(Items.EXPERIENCE_BOTTLE);
			mc.playerController.processRightClick(mc.player, mc.world, EnumHand.MAIN_HAND);
			mc.player.inventory.currentItem = old;
			cooldown = delay.getI();
		}
	}

}
