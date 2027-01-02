/*
 * Part of FluxusXP. The behaviour of these modules is adapted to Minecraft 26.2 from Wurst7,
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors, https://github.com/Wurst-Imperium/Wurst7
 * Licensed under the GNU General Public License, version 3: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.fluxus.hacks;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;

import net.fluxus.FluxusClient;
import net.fluxus.module.Category;
import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.LayoutSetting;
import net.fluxus.setting.ModeSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.util.Draw;
import net.fluxus.util.Holes;
import net.fluxus.util.MoveUtil;
import net.fluxus.util.Targeting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.ClientAsset;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class RenderHacks {

	private RenderHacks() {
	}

	/** Boxes and lines to a set of things. White fill, black fill or outline only tells the groups apart. */
	abstract static class Esp extends Mod {
		static final int WHITE = 0;
		static final int BLACK = 1;
		static final int OUTLINE = 2;

		private final ModeSetting style = add(
				new ModeSetting("Style", new String[] { "Boxes", "Lines", "Lines and boxes" }, 0));
		private float pt;

		Esp(String name, String description) {
			super(name, description, Category.RENDER);
		}

		abstract void collect(float partialTicks);

		@Override
		public final void onRender3D(float partialTicks) {
			pt = partialTicks;
			collect(partialTicks);
		}

		final void entity(Entity e, int look) {
			draw(Draw.boxOf(e, pt), look);
		}

		final void draw(AABB bb, int look) {
			if (!style.is("Lines")) {
				Draw.box(bb, 0xF2FFFFFF, look == WHITE ? 0x38FFFFFF : (look == BLACK ? 0x66000000 : 0));
			}
			if (!style.is("Boxes")) {
				Draw.line(FluxusClient.crosshair(), bb.getCenter(), look == BLACK ? 0xCC000000 : 0xCCFFFFFF);
			}
		}
	}

	public static final class PlayerESP extends Esp {
		public PlayerESP() {
			super("PlayerESP", "Highlights players through walls. Friends and teammates are only outlined");
		}

		@Override
		void collect(float pt) {
			for (Player p : mc.level.players()) {
				if (Targeting.isAttackable(mc.player, p)) {
					entity(p, FluxusClient.isProtected(p) ? OUTLINE : WHITE);
				}
			}
		}
	}

	public static final class MobESP extends Esp {
		private final BoolSetting hostile = add(new BoolSetting("Hostile mobs", true));
		private final BoolSetting passive = add(new BoolSetting("Passive mobs", true));

		public MobESP() {
			super("MobESP", "Highlights mobs through walls. Hostile ones are filled black");
		}

		@Override
		void collect(float pt) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof Player || !Targeting.isAttackable(mc.player, e)) {
					continue;
				}
				boolean bad = e instanceof Enemy;
				if (bad ? hostile.get() : passive.get()) {
					entity(e, bad ? BLACK : OUTLINE);
				}
			}
		}
	}

	public static final class ItemESP extends Esp {
		public ItemESP() {
			super("ItemESP", "Highlights dropped items");
		}

		@Override
		void collect(float pt) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof ItemEntity) {
					entity(e, WHITE);
				}
			}
		}
	}

	public static final class ChestESP extends Esp {
		private final BoolSetting other = add(new BoolSetting("Other containers", false));
		private final List<BlockPos> places = new ArrayList<BlockPos>();
		private final List<Integer> looks = new ArrayList<Integer>();
		private int timer;

		public ChestESP() {
			super("ChestESP", "Highlights chests, barrels, ender chests and shulker boxes");
		}

		@Override
		public void onEnable() {
			timer = 0;
		}

		/** the loaded chunks are only looked through twice a second */
		@Override
		public void onTick() {
			if (--timer > 0) {
				return;
			}
			timer = 10;
			places.clear();
			looks.clear();
			int range = mc.options.getEffectiveRenderDistance();
			int cx = mc.player.chunkPosition().x();
			int cz = mc.player.chunkPosition().z();
			for (int x = cx - range; x <= cx + range; ++x) {
				for (int z = cz - range; z <= cz + range; ++z) {
					if (!mc.level.hasChunk(x, z)) {
						continue;
					}
					LevelChunk chunk = mc.level.getChunk(x, z);
					for (BlockEntity t : chunk.getBlockEntities().values()) {
						boolean chest = t instanceof ChestBlockEntity || t instanceof ShulkerBoxBlockEntity
								|| t instanceof BarrelBlockEntity;
						boolean ender = t instanceof EnderChestBlockEntity;
						boolean misc = other.get() && (t instanceof AbstractFurnaceBlockEntity
								|| t instanceof HopperBlockEntity || t instanceof DispenserBlockEntity);
						if (chest || ender || misc) {
							places.add(t.getBlockPos());
							looks.add(chest ? WHITE : (ender ? BLACK : OUTLINE));
						}
					}
				}
			}
		}

		@Override
		void collect(float pt) {
			for (int i = 0; i < places.size(); ++i) {
				AABB bb = new AABB(places.get(i));
				draw(new AABB(bb.minX + 0.0625D, bb.minY, bb.minZ + 0.0625D, bb.maxX - 0.0625D, bb.maxY - 0.125D,
						bb.maxZ - 0.0625D), looks.get(i));
			}
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof MinecartChest) {
					entity(e, WHITE);
				}
			}
		}
	}

	/** Stands in for X-Ray: this version builds its chunks in a second program that modules can't reach. */
	public static final class OreESP extends Mod {
		private static final int MAX = 400;
		private final NumSetting range = add(new NumSetting("Range", 24.0D, 8.0D, 48.0D, 4.0D));
		private final BoolSetting diamond = add(new BoolSetting("Diamond", true));
		private final BoolSetting debris = add(new BoolSetting("Ancient debris", true));
		private final BoolSetting emerald = add(new BoolSetting("Emerald", true));
		private final BoolSetting gold = add(new BoolSetting("Gold", true));
		private final BoolSetting iron = add(new BoolSetting("Iron", false));
		private final BoolSetting copper = add(new BoolSetting("Copper", false));
		private final BoolSetting coal = add(new BoolSetting("Coal", false));
		private final BoolSetting redstone = add(new BoolSetting("Redstone", false));
		private final BoolSetting lapis = add(new BoolSetting("Lapis", false));
		private final BoolSetting quartz = add(new BoolSetting("Quartz", false));
		private final BoolSetting spawner = add(new BoolSetting("Spawners", true));
		private final Set<Block> wanted = new HashSet<Block>();
		private List<BlockPos> found = new ArrayList<BlockPos>();
		private List<BlockPos> next = new ArrayList<BlockPos>();
		private BlockPos center;
		private int layer;

		public OreESP() {
			super("OreESP", "Shows ores through walls", Category.RENDER);
		}

		@Override
		public void onEnable() {
			center = null;
			found.clear();
		}

		@Override
		public void onNewPlayer() {
			onEnable();
		}

		private void want(BoolSetting on, Block... blocks) {
			if (on.get()) {
				for (Block b : blocks) {
					wanted.add(b);
				}
			}
		}

		/** a few layers per tick, so a full look around takes about two seconds and never stops the game */
		@Override
		public void onTick() {
			int r = range.getI();
			if (center == null || layer > r) {
				if (center != null) {
					List<BlockPos> old = found;
					found = next;
					next = old;
				}
				next.clear();
				center = mc.player.blockPosition();
				layer = -r;
				wanted.clear();
				want(diamond, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE);
				want(debris, Blocks.ANCIENT_DEBRIS);
				want(emerald, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE);
				want(gold, Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE);
				want(iron, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE);
				want(copper, Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE);
				want(coal, Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE);
				want(redstone, Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE);
				want(lapis, Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE);
				want(quartz, Blocks.NETHER_QUARTZ_ORE);
				want(spawner, Blocks.SPAWNER, Blocks.TRIAL_SPAWNER);
			}
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int n = 0; n < 2 && layer <= r; ++n, ++layer) {
				int y = center.getY() + layer;
				if (mc.level.isOutsideBuildHeight(y)) {
					continue;
				}
				for (int x = -r; x <= r; ++x) {
					for (int z = -r; z <= r; ++z) {
						pos.set(center.getX() + x, y, center.getZ() + z);
						if (wanted.contains(mc.level.getBlockState(pos).getBlock()) && next.size() < MAX) {
							next.add(pos.immutable());
						}
					}
				}
			}
		}

		@Override
		public void onRender3D(float pt) {
			for (int i = 0; i < found.size(); ++i) {
				BlockPos p = found.get(i);
				Block b = mc.level.getBlockState(p).getBlock();
				if (wanted.contains(b)) {
					int color = color(b);
					Draw.box(new AABB(p).inflate(-0.02D), 0xFF000000 | color, 0x40000000 | color);
				}
			}
		}

		/** the one place with color: otherwise you couldn't tell the ores apart */
		private static int color(Block b) {
			if (b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE) {
				return 0x4DE8E0;
			}
			if (b == Blocks.EMERALD_ORE || b == Blocks.DEEPSLATE_EMERALD_ORE) {
				return 0x2FD968;
			}
			if (b == Blocks.GOLD_ORE || b == Blocks.DEEPSLATE_GOLD_ORE || b == Blocks.NETHER_GOLD_ORE) {
				return 0xF5CF3D;
			}
			if (b == Blocks.REDSTONE_ORE || b == Blocks.DEEPSLATE_REDSTONE_ORE) {
				return 0xE0302A;
			}
			if (b == Blocks.LAPIS_ORE || b == Blocks.DEEPSLATE_LAPIS_ORE) {
				return 0x3462D8;
			}
			if (b == Blocks.COPPER_ORE || b == Blocks.DEEPSLATE_COPPER_ORE) {
				return 0xE07B4F;
			}
			if (b == Blocks.ANCIENT_DEBRIS) {
				return 0xA0664F;
			}
			if (b == Blocks.COAL_ORE || b == Blocks.DEEPSLATE_COAL_ORE) {
				return 0x505050;
			}
			return 0xFFFFFF;
		}

		@Override
		public String getSuffix() {
			return Integer.toString(found.size());
		}
	}

	public static final class Trajectories extends Mod {
		public Trajectories() {
			super("Trajectories", "Shows where arrows and thrown items will land", Category.RENDER);
		}

		@Override
		public void onRender3D(float pt) {
			if (FluxusClient.freecamActive()) {
				// the view is the camera's, not the direction you would throw in
				return;
			}
			LocalPlayer p = mc.player;
			Item item = p.getMainHandItem().getItem();
			double side = -1.0D;
			if (!throwable(item)) {
				item = p.getOffhandItem().getItem();
				side = 1.0D;
				if (!throwable(item)) {
					return;
				}
			}
			boolean potion = item instanceof ThrowablePotionItem;
			boolean bottle = item instanceof ExperienceBottleItem;
			boolean rod = item instanceof FishingRodItem;
			double power = potion ? 0.5D : (bottle ? 0.7D : 1.5D);
			double gravity = potion ? 0.05D : (bottle ? 0.07D : 0.03D);
			double drag = rod ? 0.92D : 0.99D;
			if (item instanceof BowItem) {
				float f = BowItem.getPowerForTime(p.getTicksUsingItem());
				// not drawing yet: show a full shot
				power = 3.0D * (double) (f <= 0.1F ? 1.0F : f);
				gravity = 0.05D;
			} else if (item instanceof CrossbowItem) {
				power = 3.15D;
				gravity = 0.05D;
			} else if (item instanceof TridentItem) {
				power = 2.5D;
				gravity = 0.05D;
			}
			double yaw = Math.toRadians((double) p.getYRot());
			double pitch = Math.toRadians((double) p.getXRot());
			double up = potion || bottle ? Math.toRadians(-20.0D) : 0.0D;
			double mx = -Math.sin(yaw) * Math.cos(pitch);
			double my = -Math.sin(pitch + up);
			double mz = Math.cos(yaw) * Math.cos(pitch);
			Vec3 motion = new Vec3(mx, my, mz).normalize().scale(power);
			Vec3 pos = Draw.at(p, pt).add(Math.cos(yaw) * 0.16D * side, (double) p.getEyeHeight() - 0.1D,
					Math.sin(yaw) * 0.16D * side);
			boolean hitEntity = false;
			boolean hitBlock = false;
			for (int i = 0; i < 200 && !hitEntity && !hitBlock && pos.y > (double) mc.level.getMinY(); ++i) {
				Vec3 next = pos.add(motion);
				BlockHitResult hit = mc.level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER,
						rod ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE, p));
				if (hit.getType() != HitResult.Type.MISS) {
					next = hit.getLocation();
					hitBlock = true;
				}
				for (Entity e : mc.level.getEntities(p, new AABB(pos, next).inflate(1.0D))) {
					if (e.isPickable()) {
						Vec3 at = e.getBoundingBox().inflate(0.3D).clip(pos, next).orElse(null);
						if (at != null) {
							next = at;
							hitEntity = true;
							break;
						}
					}
				}
				Draw.line(pos, next, 0xD9FFFFFF);
				pos = next;
				motion = new Vec3(motion.x * drag, motion.y * drag - gravity, motion.z * drag);
			}
			if (hitBlock || hitEntity) {
				Draw.box(AABB.ofSize(pos, 0.5D, 0.5D, 0.5D), 0xF2FFFFFF, hitEntity ? 0xCCFFFFFF : 0x40FFFFFF);
			}
		}

		private static boolean throwable(Item i) {
			return i instanceof BowItem || i instanceof CrossbowItem || i instanceof TridentItem
					|| i instanceof SnowballItem || i instanceof EggItem || i instanceof EnderpearlItem
					|| i instanceof ThrowablePotionItem || i instanceof ExperienceBottleItem
					|| i instanceof FishingRodItem;
		}
	}

	/** its own text over the head; the game's nametag of the same player is left out meanwhile */
	public static final class NameTags extends Mod {
		private final NumSetting scale = add(new NumSetting("Scale", 1.0D, 0.25D, 5.0D, 0.05D));
		private final NumSetting range = add(new NumSetting("Range", 256.0D, 16.0D, 512.0D, 16.0D));
		private final BoolSetting grow = add(new BoolSetting("Grow with distance", true));
		private final BoolSetting health = add(new BoolSetting("Health", true));
		private final BoolSetting distance = add(new BoolSetting("Distance", true));

		public NameTags() {
			super("NameTags", "Shows names, health and distance of players through walls", Category.RENDER);
		}

		public boolean replaces(Entity e) {
			return e instanceof Player && e != mc.player && mc.player != null && mc.player.distanceTo(e) <= range.getF()
					&& !e.isInvisible();
		}

		@Override
		public void onRender3D(float pt) {
			for (Player p : mc.level.players()) {
				if (!replaces(p) || !Targeting.isAttackable(mc.player, p)) {
					continue;
				}
				Vec3 at = Draw.at(p, pt).add(0.0D, (double) p.getBbHeight() + 0.5D, 0.0D);
				double d = at.distanceTo(FluxusClient.cameraPos());
				String s = p.getName().getString();
				if (FluxusClient.isProtected(p)) {
					s = "+ " + s;
				}
				if (health.get()) {
					s += "  " + (int) Math.ceil((double) (p.getHealth() + p.getAbsorptionAmount()));
				}
				if (distance.get()) {
					s += "  " + (int) mc.player.distanceTo(p) + "m";
				}
				float size = 0.32F * scale.getF() * (grow.get() ? (float) Math.max(1.0D, d / 8.0D) : 1.0F);
				Draw.text(s, at, 0xFFFFFFFF, size);
			}
		}
	}

	public static final class HealthTags extends Mod {
		public HealthTags() {
			super("HealthTags", "Shows the health of players in their nametags", Category.RENDER);
		}

		public Component tag(Entity e, Component name) {
			return e instanceof Player && name != null ? name.copy().append(Component.literal(" \u00a7f"
					+ (int) Math.ceil((double) ((Player) e).getHealth()))) : name;
		}
	}

	public static final class Fullbright extends Mod {
		public Fullbright() {
			super("Fullbright", "Lets you see in the dark", Category.RENDER);
		}

		public boolean gamma() {
			return isEnabled();
		}
	}

	/** A camera you fly around with while your character stays where it is. */
	public static final class Freecam extends Mod {
		private final NumSetting h = add(new NumSetting("Horizontal speed", 1.0D, 0.05D, 10.0D, 0.05D));
		private final NumSetting v = add(new NumSetting("Vertical speed", 1.0D, 0.05D, 5.0D, 0.05D));
		private final BoolSetting damage = add(new BoolSetting("Disable on damage", true));
		private FakeBody cam;
		private float yaw;
		private float pitch;
		private float lastHealth;

		public Freecam() {
			super("Freecam", "Moves the camera without moving your character", Category.RENDER);
			sessionOnly = true;
		}

		public boolean active() {
			return cam != null;
		}

		@Override
		public void onEnable() {
			cam = new FakeBody(mc.level, mc.player.getGameProfile());
			cam.snapTo(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), mc.player.getXRot());
			cam.setOldPosAndRot();
			cam.noPhysics = true;
			yaw = mc.player.getYRot();
			pitch = mc.player.getXRot();
			lastHealth = mc.player.getHealth();
			mc.setCameraEntity(cam);
		}

		@Override
		public void onDisable() {
			if (cam == null) {
				return;
			}
			boolean sameWorld = cam.level() == mc.level;
			cam = null;
			if (mc.player != null) {
				mc.setCameraEntity(mc.player);
				if (sameWorld) {
					mc.player.setYRot(yaw);
					mc.player.setXRot(pitch);
					mc.player.yRotO = yaw;
					mc.player.xRotO = pitch;
				}
			}
		}

		@Override
		public void onTick() {
			if (cam == null || cam.level() != mc.level || mc.player.isDeadOrDying()
					|| damage.get() && mc.player.getHealth() < lastHealth) {
				setEnabled(false);
				return;
			}
			lastHealth = mc.player.getHealth();
			cam.setOldPosAndRot();
			if (mc.gui.screen() != null) {
				return;
			}
			double[] d = MoveUtil.direction(mc.player, h.get());
			double up = 0.0D;
			double speed = Math.max(0.05D, Math.min(10.0D, h.get() * v.get()));
			if (mc.options.keyJump.isDown()) {
				up += speed;
			}
			if (mc.options.keyShift.isDown()) {
				up -= speed;
			}
			cam.setPos(cam.getX() + d[0], cam.getY() + up, cam.getZ() + d[1]);
		}

		/** every frame: the mouse still turns the player, the camera copies it */
		public void followMouse() {
			if (cam != null && mc.player != null) {
				float y = mc.player.getYRot();
				float x = mc.player.getXRot();
				cam.setYRot(y);
				cam.setXRot(x);
				cam.yRotO = cam.yHeadRot = cam.yHeadRotO = y;
				cam.xRotO = x;
			}
		}
	}

	/** Switches for the on-screen display. The drawing itself lives in gui/Hud. */
	public static final class HudMod extends Mod {
		public final BoolSetting watermark = add(new BoolSetting("Watermark", true));
		public final BoolSetting fps = add(new BoolSetting("FPS", true));
		public final BoolSetting moduleList = add(new BoolSetting("Module list", true));
		public final BoolSetting coords = add(new BoolSetting("Coordinates", true));
		public final BoolSetting stats = add(new BoolSetting("Stats", false)
				.describe("Ping, clicks per second and speed."));
		public final BoolSetting keys = add(new BoolSetting("Keystrokes", false));
		public final BoolSetting armor = add(new BoolSetting("Armor", false)
				.describe("Your armor with the durability left in percent."));
		public final BoolSetting supplies = add(new BoolSetting("Supplies", false)
				.describe("How many totems, golden apples, crystals and experience bottles you carry."));
		public final BoolSetting effects = add(new BoolSetting("Effects", false)
				.describe("Potion effects with the time left."));
		// places: 0 left or top, 1 middle, 2 right or bottom, then the offset from there
		public final LayoutSetting watermarkAt = add(new LayoutSetting("Watermark", 0, 0, 4, 4));
		public final LayoutSetting moduleListAt = add(new LayoutSetting("Module list", 2, 0, 0, 4));
		public final LayoutSetting coordsAt = add(new LayoutSetting("Coordinates", 0, 2, 4, -4));
		public final LayoutSetting targetAt = add(new LayoutSetting("Target", 1, 1, 83, -1));
		public final LayoutSetting consoleAt = add(new LayoutSetting("Console", 0, 0, 2, 22));
		public final LayoutSetting statsAt = add(new LayoutSetting("Stats", 0, 2, 4, -18));
		public final LayoutSetting keysAt = add(new LayoutSetting("Keystrokes", 2, 1, -4, 0));
		public final LayoutSetting armorAt = add(new LayoutSetting("Armor", 2, 2, -4, -4));
		public final LayoutSetting suppliesAt = add(new LayoutSetting("Supplies", 2, 2, -4, -33));
		public final LayoutSetting effectsAt = add(new LayoutSetting("Effects", 2, 2, -4, -62));

		public HudMod() {
			super("HUD", "The overlay. Use Edit HUD at the bottom to move and resize its parts", Category.RENDER);
			hidden = true;
			setEnabled(true);
		}
	}

	/** Marks 1x1 holes walled with obsidian or bedrock. */
	public static final class HoleESP extends Mod {
		private final NumSetting range = add(new NumSetting("Range", 8.0D, 2.0D, 24.0D, 1.0D));
		private final BoolSetting bedrock = add(new BoolSetting("Bedrock holes", true));
		private final BoolSetting obsidian = add(new BoolSetting("Obsidian holes", true));
		private List<BlockPos> holes = new ArrayList<BlockPos>();
		private int timer;

		public HoleESP() {
			super("HoleESP", "Marks safe holes to stand in during crystal fights", Category.RENDER);
		}

		@Override
		public void onEnable() {
			timer = 0;
		}

		@Override
		public void onTick() {
			// thousands of blocks are looked at, so not on every frame
			if (--timer <= 0) {
				timer = 5;
				holes = Holes.around(mc.player.blockPosition(), range.getI(), 4, 2);
			}
		}

		@Override
		public void onRender3D(float pt) {
			for (int i = 0; i < holes.size(); ++i) {
				int kind = Holes.kind(holes.get(i));
				if (kind == Holes.BEDROCK ? !bedrock.get() : kind == Holes.NONE || !obsidian.get()) {
					continue;
				}
				Draw.box(new AABB(holes.get(i)), 0xE6FFFFFF, kind == Holes.BEDROCK ? 0x4DFFFFFF : 0x4D000000);
			}
		}
	}

	public static final class Tracers extends Mod {
		private final BoolSetting players = add(new BoolSetting("Players", true));
		private final BoolSetting hostile = add(new BoolSetting("Hostile mobs", false));
		private final BoolSetting passive = add(new BoolSetting("Passive mobs", false));
		private final BoolSetting items = add(new BoolSetting("Items", false));

		public Tracers() {
			super("Tracers", "Draws lines from the crosshair to entities", Category.RENDER);
		}

		@Override
		public void onRender3D(float pt) {
			for (Entity e : mc.level.entitiesForRendering()) {
				boolean show = e instanceof ItemEntity ? items.get()
						: Targeting.isAttackable(mc.player, e) && (e instanceof Player ? players.get()
								: (e instanceof Enemy ? hostile.get() : passive.get()));
				if (show) {
					Draw.line(FluxusClient.crosshair(), Draw.boxOf(e, pt).getCenter(),
							FluxusClient.isProtected(e) ? 0xCC8C8C8C : 0xCCFFFFFF);
				}
			}
		}
	}

	/** uses the game's own glowing outline, which is drawn through walls */
	public static final class Chams extends Mod {
		private final BoolSetting players = add(new BoolSetting("Players", true));
		private final BoolSetting mobs = add(new BoolSetting("Mobs", false));
		private final BoolSetting items = add(new BoolSetting("Items", false));

		public Chams() {
			super("Chams", "Shows the outline of entities through walls", Category.RENDER);
		}

		public boolean glows(Entity e) {
			return e instanceof ItemEntity ? items.get()
					: mc.player != null && Targeting.isAttackable(mc.player, e)
							&& (e instanceof Player ? players.get() : mobs.get());
		}
	}

	public static final class BlockHighlight extends Mod {
		private final BoolSetting fill = add(new BoolSetting("Fill", true));

		public BlockHighlight() {
			super("BlockHighlight", "Clearly marks the block you look at", Category.RENDER);
		}

		@Override
		public void onRender3D(float pt) {
			if (!(mc.hitResult instanceof BlockHitResult) || mc.hitResult.getType() != HitResult.Type.BLOCK) {
				return;
			}
			BlockPos pos = ((BlockHitResult) mc.hitResult).getBlockPos();
			BlockState s = mc.level.getBlockState(pos);
			if (s.isAir() || s.getShape(mc.level, pos).isEmpty()) {
				return;
			}
			Draw.box(s.getShape(mc.level, pos).bounds().move((double) pos.getX(), (double) pos.getY(), (double) pos.getZ()).inflate(0.002D),
					0xFFFFFFFF, fill.get() ? 0x33FFFFFF : 0);
		}
	}

	/** a player that only exists here: the Freecam camera and FakePlayer */
	static final class FakeBody extends RemotePlayer {
		FakeBody(ClientLevel level, GameProfile profile) {
			super(level, profile);
		}

		/** it wears your skin although it isn't in the tab list */
		@Override
		protected PlayerInfo getPlayerInfo() {
			Minecraft mc = Minecraft.getInstance();
			return mc.player == null || mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
		}
	}

	/** A copy of you that only exists on this client, to try combat modules and ESP on. */
	public static final class FakePlayer extends Mod {
		private static final int ID = -7331;
		private FakeBody fake;

		public FakePlayer() {
			super("FakePlayer", "Leaves a client-side copy of you to test on", Category.RENDER);
			sessionOnly = true;
		}

		@Override
		public void onEnable() {
			fake = new FakeBody(mc.level, mc.player.getGameProfile());
			fake.setId(ID);
			// the level takes every id and every UUID only once
			fake.setUUID(UUID.randomUUID());
			fake.snapTo(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), mc.player.getXRot());
			fake.yHeadRot = fake.yHeadRotO = mc.player.yHeadRot;
			fake.yBodyRot = fake.yBodyRotO = mc.player.yBodyRot;
			fake.setOldPosAndRot();
			for (int i = 0; i < mc.player.getInventory().getContainerSize(); ++i) {
				fake.getInventory().setItem(i, mc.player.getInventory().getItem(i).copy());
			}
			fake.setHealth(mc.player.getMaxHealth());
			mc.level.addEntity(fake);
		}

		@Override
		public void onTick() {
			if (fake == null || fake.level() != mc.level || fake.isRemoved()) {
				fake = null;
				setEnabled(false);
			}
		}

		@Override
		public void onDisable() {
			if (fake != null && mc.level != null && fake.level() == mc.level) {
				mc.level.removeEntity(ID, Entity.RemovalReason.DISCARDED);
			}
			fake = null;
		}
	}

	public static final class ViewModel extends Mod {
		private final NumSetting x = add(new NumSetting("X", 0.0D, -1.0D, 1.0D, 0.05D));
		private final NumSetting y = add(new NumSetting("Y", 0.0D, -1.0D, 1.0D, 0.05D));
		private final NumSetting z = add(new NumSetting("Z", 0.0D, -1.0D, 1.0D, 0.05D));
		private final NumSetting scale = add(new NumSetting("Item scale", 1.0D, 0.1D, 2.0D, 0.05D));

		public ViewModel() {
			super("ViewModel", "Moves and scales the items in your hands", Category.RENDER);
		}

		public void apply(PoseStack pose, boolean left) {
			pose.translate(left ? -x.getF() : x.getF(), y.getF(), z.getF());
			pose.scale(scale.getF(), scale.getF(), scale.getF());
		}
	}

	/** drawn in SkyRenderer.renderFluxusSky */
	public static final class Skybox extends Mod {
		private final NumSetting size = add(new NumSetting("Logo size", 0.3D, 0.1D, 1.0D, 0.05D));
		private final NumSetting height = add(new NumSetting("Logo height", 20.0D, 0.0D, 90.0D, 5.0D)
				.describe("Degrees above the horizon."));
		private final NumSetting light = add(new NumSetting("Brightness", 0.8D, 0.1D, 1.0D, 0.05D));
		private final NumSetting turn = add(new NumSetting("Turn speed", 0.0D, -10.0D, 10.0D, 0.5D)
				.describe("Degrees per second the sky turns around you."));
		private final BoolSetting noClouds = add(new BoolSetting("Hide clouds", true));

		public Skybox() {
			super("Skybox", "Replaces the sky with the FluxusXP logo on black", Category.RENDER);
			// decoration: not in the module list and left alone by "All off"
			hidden = true;
			setEnabled(true);
		}

		public boolean hidesClouds() {
			return isEnabled() && noClouds.get();
		}

		/** half the edge length at 100 blocks */
		public float size() {
			return 100.0F * size.getF();
		}

		public float height() {
			return height.getF();
		}

		public float light() {
			return light.getF();
		}

		public float turned() {
			return (float) ((double) (System.currentTimeMillis() % 3600000L) / 1000.0D * turn.get() % 360.0D);
		}
	}

	/** read by AbstractClientPlayer.getSkin */
	public static final class Cape extends Mod {
		private static final ClientAsset.Texture TEXTURE = new ClientAsset.ResourceTexture(
				Identifier.withDefaultNamespace("fluxus/cape"));
		private final BoolSetting friends = add(new BoolSetting("Friends too", false)
				.describe("Shows the cape on players from your friends list as well."));

		public Cape() {
			super("Cape", "Gives you the FluxusXP cape", Category.RENDER);
			// decoration: not in the module list and left alone by "All off"
			hidden = true;
			setEnabled(true);
		}

		public PlayerSkin dress(AbstractClientPlayer p, PlayerSkin skin) {
			boolean mine = p == mc.player || p instanceof FakeBody || friends.get() && FluxusClient.isFriend(p);
			return mine ? new PlayerSkin(skin.body(), TEXTURE, skin.elytra(), skin.model(), skin.secure()) : skin;
		}
	}

	/** nothing but on and off, the game asks for it by name */
	public static final class Switch extends Mod {
		public Switch(String name, String description) {
			super(name, description, Category.RENDER);
		}
	}

	/** read by LivingEntityRenderer */
	public static final class VisualRotations extends Mod {
		public VisualRotations() {
			super("VisualRotations", "Third person shows where the server sees you looking", Category.RENDER);
		}
	}

	public static final class SmoothCam extends Mod {
		public SmoothCam() {
			super("SmoothCam", "Cinematic camera without holding a key", Category.RENDER);
		}

		@Override
		public void onTick() {
			mc.options.smoothCamera = true;
		}

		@Override
		public void onDisable() {
			mc.options.smoothCamera = false;
		}
	}

}
