/*
 * Part of FluxusXP. The behaviour of these modules is adapted to Minecraft 1.12.2 from Wurst7,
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
import net.fluxus.setting.LayoutSetting;
import net.fluxus.setting.ModeSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.setting.Setting;
import net.fluxus.util.FreecamEntity;
import net.fluxus.util.MoveUtil;
import net.fluxus.util.Holes;
import net.fluxus.util.RenderUtil;
import net.fluxus.util.Targeting;
import net.minecraft.block.Block;
import net.lax1dude.eaglercraft.opengl.GlStateManager;
import net.lax1dude.eaglercraft.opengl.RealOpenGLEnums;
import net.lax1dude.eaglercraft.opengl.WorldRenderer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecartChest;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemEgg;
import net.minecraft.item.ItemEnderPearl;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemLingeringPotion;
import net.minecraft.item.ItemSnowball;
import net.minecraft.item.ItemSplashPotion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.tileentity.TileEntityEnderChest;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.tileentity.TileEntityShulkerBox;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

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
			if (mc.getRenderViewEntity() == null) {
				return;
			}
			pt = partialTicks;
			RenderUtil.begin3D(false);
			try {
				collect(partialTicks);
			} finally {
				RenderUtil.end3D(false);
			}
		}

		final void entity(Entity e, int look) {
			draw(RenderUtil.boxOf(e, pt), look);
		}

		final void draw(AxisAlignedBB bb, int look) {
			if (!style.is("Lines")) {
				if (look == WHITE) {
					RenderUtil.fill(bb, 1.0F, 0.22F);
				} else if (look == BLACK) {
					RenderUtil.fill(bb, 0.0F, 0.4F);
				}
				RenderUtil.box(bb, 1.0F, 1.0F, 1.0F, 0.95F);
			}
			if (!style.is("Boxes")) {
				Entity view = mc.getRenderViewEntity();
				Vec3d l = view.getLook(pt);
				Vec3d c = bb.getCenter();
				float g = look == BLACK ? 0.0F : 1.0F;
				RenderUtil.line(l.xCoord * 0.2D, (double) view.getEyeHeight() + l.yCoord * 0.2D, l.zCoord * 0.2D,
						c.xCoord, c.yCoord, c.zCoord, g, g, g, 0.8F);
			}
		}
	}

	public static final class PlayerESP extends Esp {
		public PlayerESP() {
			super("PlayerESP", "Highlights players through walls. Friends and teammates are only outlined");
		}

		@Override
		void collect(float pt) {
			List<EntityPlayer> list = mc.world.playerEntities;
			for (int i = 0; i < list.size(); ++i) {
				if (Targeting.isAttackable(mc.player, list.get(i))) {
					entity(list.get(i), FluxusClient.isProtected(list.get(i)) ? OUTLINE : WHITE);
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
			List<Entity> list = mc.world.loadedEntityList;
			for (int i = 0; i < list.size(); ++i) {
				Entity e = list.get(i);
				if (e instanceof EntityPlayer || !Targeting.isAttackable(mc.player, e)) {
					continue;
				}
				boolean bad = e instanceof IMob;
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
			List<Entity> list = mc.world.loadedEntityList;
			for (int i = 0; i < list.size(); ++i) {
				if (list.get(i) instanceof EntityItem) {
					entity(list.get(i), WHITE);
				}
			}
		}
	}

	public static final class ChestESP extends Esp {
		private final BoolSetting other = add(new BoolSetting("Other containers", false));

		public ChestESP() {
			super("ChestESP", "Highlights chests, ender chests and shulker boxes");
		}

		@Override
		void collect(float pt) {
			List<TileEntity> list = mc.world.loadedTileEntityList;
			for (int i = 0; i < list.size(); ++i) {
				TileEntity t = list.get(i);
				boolean chest = t instanceof TileEntityChest || t instanceof TileEntityShulkerBox;
				boolean ender = t instanceof TileEntityEnderChest;
				boolean misc = other.get() && (t instanceof TileEntityFurnace || t instanceof TileEntityHopper
						|| t instanceof TileEntityDispenser);
				if (chest || ender || misc) {
					double in = misc ? 0.0D : 0.0625D;
					AxisAlignedBB bb = new AxisAlignedBB(t.getPos());
					bb = new AxisAlignedBB(bb.minX + in, bb.minY, bb.minZ + in, bb.maxX - in, bb.maxY - in * 2.0D,
							bb.maxZ - in);
					draw(RenderUtil.toCamera(bb, pt), chest ? WHITE : (ender ? BLACK : OUTLINE));
				}
			}
			List<Entity> carts = mc.world.loadedEntityList;
			for (int i = 0; i < carts.size(); ++i) {
				if (carts.get(i) instanceof EntityMinecartChest) {
					entity(carts.get(i), WHITE);
				}
			}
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
			EntityPlayerSP p = mc.player;
			Item item = p.getHeldItemMainhand().getItem();
			double side = -1.0D;
			if (!throwable(item)) {
				item = p.getHeldItemOffhand().getItem();
				side = 1.0D;
				if (!throwable(item)) {
					return;
				}
			}
			boolean potion = item instanceof ItemSplashPotion || item instanceof ItemLingeringPotion;
			double power = potion ? 0.5D : 1.5D;
			double gravity = potion ? 0.05D : (item instanceof ItemFishingRod ? 0.04D : 0.03D);
			double drag = item instanceof ItemFishingRod ? 0.92D : 0.99D;
			if (item instanceof ItemBow) {
				float use = (float) p.getItemInUseMaxCount() / 20.0F;
				float f = (use * use + use * 2.0F) / 3.0F;
				// not drawing yet: show a full shot
				power = 3.0D * (double) (f > 1.0F || f <= 0.1F ? 1.0F : f);
				gravity = 0.05D;
			}
			double yaw = Math.toRadians((double) p.rotationYaw);
			double pitch = Math.toRadians((double) p.rotationPitch);
			double x = p.lastTickPosX + (p.posX - p.lastTickPosX) * (double) pt + Math.cos(yaw) * 0.16D * side;
			double y = p.lastTickPosY + (p.posY - p.lastTickPosY) * (double) pt + (double) p.getEyeHeight() - 0.1D;
			double z = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * (double) pt + Math.sin(yaw) * 0.16D * side;
			double up = potion ? Math.toRadians(-20.0D) : 0.0D;
			double mx = -Math.sin(yaw) * Math.cos(pitch);
			double my = -Math.sin(pitch + up);
			double mz = Math.cos(yaw) * Math.cos(pitch);
			double len = Math.sqrt(mx * mx + my * my + mz * mz);
			Vec3d motion = new Vec3d(mx / len * power, my / len * power, mz / len * power);

			List<Vec3d> path = new ArrayList<Vec3d>();
			Vec3d pos = new Vec3d(x, y, z);
			path.add(pos);
			boolean entityHit = false;
			boolean blockHit = false;
			for (int i = 0; i < 200 && !entityHit && !blockHit && pos.yCoord > 0.0D; ++i) {
				Vec3d next = pos.add(motion);
				RayTraceResult hit = mc.world.rayTraceBlocks(pos, next, item instanceof ItemFishingRod, true, false);
				if (hit != null) {
					next = hit.hitVec;
					blockHit = true;
				}
				List<Entity> near = mc.world.getEntitiesWithinAABBExcludingEntity(p,
						new AxisAlignedBB(pos.xCoord, pos.yCoord, pos.zCoord, next.xCoord, next.yCoord, next.zCoord)
								.expandXyz(1.0D));
				for (int j = 0; j < near.size() && !entityHit; ++j) {
					if (near.get(j).canBeCollidedWith()) {
						RayTraceResult r = near.get(j).getEntityBoundingBox().expandXyz(0.3D).calculateIntercept(pos,
								next);
						if (r != null) {
							next = r.hitVec;
							entityHit = true;
						}
					}
				}
				path.add(next);
				pos = next;
				motion = new Vec3d(motion.xCoord * drag, motion.yCoord * drag - gravity, motion.zCoord * drag);
			}

			AxisAlignedBB cam = RenderUtil.toCamera(new AxisAlignedBB(0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D), pt);
			RenderUtil.begin3D(false);
			try {
				for (int i = 1; i < path.size(); ++i) {
					Vec3d a = path.get(i - 1);
					Vec3d b = path.get(i);
					RenderUtil.line(a.xCoord + cam.minX, a.yCoord + cam.minY, a.zCoord + cam.minZ, b.xCoord + cam.minX,
							b.yCoord + cam.minY, b.zCoord + cam.minZ, 1.0F, 1.0F, 1.0F, 0.85F);
				}
				if (blockHit || entityHit) {
					AxisAlignedBB end = new AxisAlignedBB(pos.xCoord - 0.25D, pos.yCoord - 0.25D, pos.zCoord - 0.25D,
							pos.xCoord + 0.25D, pos.yCoord + 0.25D, pos.zCoord + 0.25D).offset(cam.minX, cam.minY,
									cam.minZ);
					RenderUtil.fill(end, 1.0F, entityHit ? 0.8F : 0.25F);
					RenderUtil.box(end, 1.0F, 1.0F, 1.0F, 0.95F);
				}
			} finally {
				RenderUtil.end3D(false);
			}
		}

		private static boolean throwable(Item i) {
			return i instanceof ItemBow || i instanceof ItemSnowball || i instanceof ItemEgg
					|| i instanceof ItemEnderPearl || i instanceof ItemSplashPotion || i instanceof ItemLingeringPotion
					|| i instanceof ItemFishingRod;
		}
	}

	public static final class NameTags extends Mod {
		public final NumSetting scale = add(new NumSetting("Scale", 1.0D, 0.05D, 5.0D, 0.05D));
		public final BoolSetting unlimited = add(new BoolSetting("Unlimited range", true));
		public final BoolSetting readable = add(new BoolSetting("Grow with distance", true));

		public NameTags() {
			super("NameTags", "Changes the scale and range of nametags", Category.RENDER);
		}
	}

	public static final class HealthTags extends Mod {
		public HealthTags() {
			super("HealthTags", "Shows the health of players in their nametags", Category.RENDER);
		}
	}

	public static final class Fullbright extends Mod {
		private final ModeSetting method = add(new ModeSetting("Method", new String[] { "Gamma", "Night Vision" }, 0));
		private boolean applied;

		public Fullbright() {
			super("Fullbright", "Lets you see in the dark", Category.RENDER);
		}

		public boolean gamma() {
			return isEnabled() && method.is("Gamma");
		}

		@Override
		public void onTick() {
			if (method.is("Gamma")) {
				clear();
				return;
			}
			PotionEffect now = mc.player.getActivePotionEffect(MobEffects.NIGHT_VISION);
			if (now == null || now.getDuration() < 4000) {
				mc.player.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, 12000, 0, false, false));
				applied = true;
			}
		}

		@Override
		public void onDisable() {
			clear();
		}

		private void clear() {
			if (applied && mc.player != null) {
				mc.player.removePotionEffect(MobEffects.NIGHT_VISION);
			}
			applied = false;
		}
	}

	public static final class Freecam extends Mod {
		private final NumSetting h = add(new NumSetting("Horizontal speed", 1.0D, 0.05D, 10.0D, 0.05D));
		private final NumSetting v = add(new NumSetting("Vertical speed", 1.0D, 0.05D, 5.0D, 0.05D));
		private final BoolSetting damage = add(new BoolSetting("Disable on damage", true));
		private FreecamEntity cam;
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

		/** false while the camera is still inside your own head */
		public boolean showsBody() {
			return cam != null && mc.player != null && cam.getDistanceSqToEntity(mc.player) > 1.5D;
		}

		public float bodyYaw() {
			return yaw;
		}

		public float bodyPitch() {
			return pitch;
		}

		@Override
		public void onEnable() {
			if (mc.player == null || mc.world == null) {
				setEnabled(false);
				return;
			}
			cam = new FreecamEntity(mc.world, mc.player);
			yaw = mc.player.rotationYaw;
			pitch = mc.player.rotationPitch;
			lastHealth = mc.player.getHealth();
			mc.setRenderViewEntity(cam);
		}

		@Override
		public void onDisable() {
			if (cam == null) {
				return;
			}
			boolean sameWorld = cam.world == mc.world;
			cam = null;
			if (mc.player != null) {
				mc.setRenderViewEntity(mc.player);
				if (sameWorld) {
					mc.player.rotationYaw = mc.player.prevRotationYaw = yaw;
					mc.player.rotationPitch = mc.player.prevRotationPitch = pitch;
				}
			}
		}

		@Override
		public void onTick() {
			if (cam == null || cam.world != mc.world || mc.player.isDead || mc.player.getHealth() <= 0.0F
					|| damage.get() && mc.player.getHealth() < lastHealth) {
				setEnabled(false);
				return;
			}
			lastHealth = mc.player.getHealth();
			cam.sync();
			if (mc.currentScreen != null) {
				return;
			}
			double[] d = MoveUtil.direction(mc.player, h.get());
			double up = 0.0D;
			double speed = Math.max(0.05D, Math.min(10.0D, h.get() * v.get()));
			if (mc.gameSettings.keyBindJump.isKeyDown()) {
				up += speed;
			}
			if (mc.gameSettings.keyBindSneak.isKeyDown()) {
				up -= speed;
			}
			cam.setPosition(cam.posX + d[0], cam.posY + up, cam.posZ + d[1]);
		}

		/** every frame: the mouse still turns the player, the camera copies it */
		public void followMouse() {
			if (cam != null && mc.player != null) {
				cam.rotationYaw = cam.prevRotationYaw = mc.player.rotationYaw;
				cam.rotationPitch = cam.prevRotationPitch = mc.player.rotationPitch;
				cam.rotationYawHead = cam.prevRotationYawHead = mc.player.rotationYaw;
			}
		}
	}

	/** hides ordinary terrain and keeps valuable blocks visible, see FluxusClient.xrayActive */
	public static final class XRay extends Mod {
		private static boolean[] visible;
		private final BoolSetting chests = add(new BoolSetting("Chests and spawners", true));
		private final BoolSetting liquids = add(new BoolSetting("Lava and water", true));

		public XRay() {
			super("X-Ray", "Lets you see ores through walls", Category.RENDER);
		}

		public static boolean isVisible(Block block) {
			if (visible == null) {
				FluxusClient.xray.build();
			}
			int id = Block.getIdFromBlock(block);
			return id >= 0 && id < visible.length && visible[id];
		}

		private void build() {
			boolean[] t = new boolean[4096];
			show(t, Blocks.COAL_ORE, Blocks.IRON_ORE, Blocks.GOLD_ORE, Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE,
					Blocks.LAPIS_ORE, Blocks.REDSTONE_ORE, Blocks.LIT_REDSTONE_ORE, Blocks.QUARTZ_ORE,
					Blocks.COAL_BLOCK, Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK, Blocks.DIAMOND_BLOCK,
					Blocks.EMERALD_BLOCK, Blocks.LAPIS_BLOCK, Blocks.REDSTONE_BLOCK, Blocks.TNT, Blocks.PORTAL,
					Blocks.END_PORTAL, Blocks.END_PORTAL_FRAME, Blocks.ANVIL, Blocks.BEACON, Blocks.BOOKSHELF,
					Blocks.ENCHANTING_TABLE, Blocks.BREWING_STAND);
			if (chests.get()) {
				show(t, Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.ENDER_CHEST, Blocks.MOB_SPAWNER, Blocks.FURNACE,
						Blocks.LIT_FURNACE, Blocks.HOPPER, Blocks.DISPENSER, Blocks.DROPPER, Blocks.CRAFTING_TABLE);
			}
			if (liquids.get()) {
				show(t, Blocks.LAVA, Blocks.FLOWING_LAVA, Blocks.WATER, Blocks.FLOWING_WATER);
			}
			visible = t;
		}

		private static void show(boolean[] t, Block... blocks) {
			for (int i = 0; i < blocks.length; ++i) {
				int id = Block.getIdFromBlock(blocks[i]);
				if (id > 0 && id < t.length) {
					t[id] = true;
				}
			}
		}

		@Override
		public void onEnable() {
			FluxusClient.xrayActive = true;
			reload();
		}

		@Override
		public void onDisable() {
			FluxusClient.xrayActive = false;
			reload();
		}

		@Override
		public void onSettingChanged(Setting s) {
			visible = null;
			if (isEnabled()) {
				reload();
			}
		}

		private void reload() {
			if (mc.renderGlobal != null && mc.world != null) {
				mc.renderGlobal.loadRenderers();
			}
		}
	}

	/** a module that is only a switch read by a hook in the game code */
	public static final class Switch extends Mod {
		public Switch(String name, String description) {
			super(name, description, Category.RENDER);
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


	/** Highlights 1x1 safe holes (a gap walled by obsidian or bedrock) for crystal PvP. */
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
				holes = Holes.around(new BlockPos(mc.player), range.getI(), 4, 2);
			}
		}

		@Override
		public void onRender3D(float pt) {
			RenderUtil.begin3D(false);
			try {
				for (int i = 0; i < holes.size(); ++i) {
					int kind = Holes.kind(holes.get(i));
					if (kind == Holes.BEDROCK ? !bedrock.get() : kind == Holes.NONE || !obsidian.get()) {
						continue;
					}
					AxisAlignedBB bb = RenderUtil.toCamera(new AxisAlignedBB(holes.get(i)), pt);
					RenderUtil.fill(bb, kind == Holes.BEDROCK ? 1.0F : 0.0F, 0.3F);
					RenderUtil.box(bb, 1.0F, 1.0F, 1.0F, 0.9F);
				}
			} finally {
				RenderUtil.end3D(false);
			}
		}
	}

	/** thin lines from the crosshair */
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
			Entity view = mc.getRenderViewEntity();
			Vec3d l = view.getLook(pt);
			List<Entity> list = mc.world.loadedEntityList;
			RenderUtil.begin3D(false);
			try {
				for (int i = 0; i < list.size(); ++i) {
					Entity e = list.get(i);
					boolean friend = FluxusClient.isProtected(e);
					boolean show = e instanceof EntityItem ? items.get()
							: Targeting.isAttackable(mc.player, e) && (e instanceof EntityPlayer ? players.get()
									: (e instanceof IMob ? hostile.get() : passive.get()));
					if (show) {
						Vec3d c = RenderUtil.boxOf(e, pt).getCenter();
						float g = friend ? 0.55F : 1.0F;
						RenderUtil.line(l.xCoord * 0.2D, (double) view.getEyeHeight() + l.yCoord * 0.2D,
								l.zCoord * 0.2D, c.xCoord, c.yCoord, c.zCoord, g, g, g, 0.8F);
					}
				}
			} finally {
				RenderUtil.end3D(false);
			}
		}
	}

	/** draws the models a second time on top of the finished world */
	public static final class Chams extends Mod {
		private final BoolSetting players = add(new BoolSetting("Players", true));
		private final BoolSetting mobs = add(new BoolSetting("Mobs", false));

		public Chams() {
			super("Chams", "Draws entities through walls", Category.RENDER);
		}

		@Override
		public void onRender3D(float pt) {
			if (mc.getRenderManager().renderViewEntity == null) {
				return; // the first frames in a world, the game draws no entities yet either
			}
			List<Entity> list = mc.world.loadedEntityList;
			boolean started = false;
			try {
				for (int i = 0; i < list.size(); ++i) {
					Entity e = list.get(i);
					if (!Targeting.isAttackable(mc.player, e) || !(e instanceof EntityPlayer ? players.get() : mobs.get())) {
						continue;
					}
					if (!started) {
						started = true;
						GlStateManager.clear(RealOpenGLEnums.GL_DEPTH_BUFFER_BIT);
						RenderHelper.enableStandardItemLighting();
						mc.entityRenderer.enableLightmap();
					}
					mc.getRenderManager().renderEntityStatic(e, pt, false);
				}
			} finally {
				if (started) {
					mc.entityRenderer.disableLightmap();
					RenderHelper.disableStandardItemLighting();
				}
			}
		}
	}

	public static final class BlockHighlight extends Mod {
		private final BoolSetting fill = add(new BoolSetting("Fill", true));

		public BlockHighlight() {
			super("BlockHighlight", "Clearly marks the block you look at", Category.RENDER);
		}

		@Override
		public void onRender3D(float pt) {
			RayTraceResult hit = mc.objectMouseOver;
			if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK || mc.world.isAirBlock(hit.getBlockPos())) {
				return;
			}
			AxisAlignedBB bb = RenderUtil.toCamera(mc.world.getBlockState(hit.getBlockPos())
					.getSelectedBoundingBox(mc.world, hit.getBlockPos()).expandXyz(0.002D), pt);
			RenderUtil.begin3D(false);
			try {
				if (fill.get()) {
					RenderUtil.fill(bb, 1.0F, 0.2F);
				}
				RenderUtil.box(bb, 1.0F, 1.0F, 1.0F, 1.0F);
			} finally {
				RenderUtil.end3D(false);
			}
		}
	}

	static final class FakeBody extends EntityOtherPlayerMP {
		FakeBody(net.minecraft.world.World world, com.mojang.authlib.GameProfile profile) {
			super(world, profile);
		}
	}

	/** A copy of you that only exists on this client, to try combat modules and ESP on. */
	public static final class FakePlayer extends Mod {
		private static final int ID = -7331;
		private EntityOtherPlayerMP fake;

		public FakePlayer() {
			super("FakePlayer", "Leaves a client-side copy of you to test on", Category.RENDER);
			sessionOnly = true;
		}

		@Override
		public void onEnable() {
			fake = new FakeBody(mc.world, mc.player.getGameProfile());
			fake.copyLocationAndAnglesFrom(mc.player);
			fake.rotationYawHead = mc.player.rotationYawHead;
			fake.renderYawOffset = mc.player.renderYawOffset;
			fake.inventory.copyInventory(mc.player.inventory);
			fake.setHealth(mc.player.getMaxHealth());
			mc.world.addEntityToWorld(ID, fake);
		}

		@Override
		public void onTick() {
			if (fake == null || fake.world != mc.world) {
				fake = null;
				setEnabled(false);
			}
		}

		@Override
		public void onDisable() {
			if (fake != null && mc.world != null && fake.world == mc.world) {
				mc.world.removeEntityFromWorld(ID);
			}
			fake = null;
		}
	}

	/** the pitch is swapped in RenderLivingBase */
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
			mc.gameSettings.smoothCamera = true;
		}

		@Override
		public void onDisable() {
			mc.gameSettings.smoothCamera = false;
		}
	}

	/** applied in ItemRenderer */
	public static final class ViewModel extends Mod {
		private final NumSetting x = add(new NumSetting("X", 0.0D, -1.0D, 1.0D, 0.05D));
		private final NumSetting y = add(new NumSetting("Y", 0.0D, -1.0D, 1.0D, 0.05D));
		private final NumSetting z = add(new NumSetting("Z", 0.0D, -1.0D, 1.0D, 0.05D));
		private final NumSetting scale = add(new NumSetting("Item scale", 1.0D, 0.1D, 2.0D, 0.05D));

		public ViewModel() {
			super("ViewModel", "Moves and scales the items in your hands", Category.RENDER);
		}

		public void move(boolean right) {
			GlStateManager.translate(right ? x.getF() : -x.getF(), y.getF(), z.getF());
		}

		public void scale() {
			GlStateManager.scale(scale.getF(), scale.getF(), scale.getF());
		}
	}

	/** The logo on a black sky. Called from RenderGlobal instead of the normal sky. */
	public static final class Skybox extends Mod {
		private static final ResourceLocation TEXTURE = new ResourceLocation("eagler:fluxus/logo.png");
		/** half the edge length; small enough for every render distance, drawn first and without depth */
		private static final double HALF = 30.0D;
		private final NumSetting size = add(new NumSetting("Logo size", 0.4D, 0.1D, 1.0D, 0.05D)
				.describe("1 fills each side of the sky completely."));
		private final NumSetting height = add(new NumSetting("Logo height", 0.4D, 0.0D, 1.0D, 0.05D)
				.describe("0 is centred on the horizon, where the ground hides the lower half."));
		private final NumSetting light = add(new NumSetting("Brightness", 0.8D, 0.1D, 1.0D, 0.05D));
		private final NumSetting turn = add(new NumSetting("Turn speed", 0.0D, -10.0D, 10.0D, 0.5D)
				.describe("Degrees per second the sky turns around you."));
		private final BoolSetting above = add(new BoolSetting("Logo above and below", false));
		public final BoolSetting noClouds = add(new BoolSetting("Hide clouds", true));

		public Skybox() {
			super("Skybox", "Replaces the sky with the FluxusXP logo on black", Category.RENDER);
			// decoration: not in the module list and left alone by "All off"
			hidden = true;
			setEnabled(true);
		}

		public void draw(float pt) {
			GlStateManager.disableFog();
			GlStateManager.disableAlpha();
			GlStateManager.disableCull();
			GlStateManager.depthMask(false);
			GlStateManager.disableDepth();
			RenderHelper.disableStandardItemLighting();
			GlStateManager.pushMatrix();
			if (turn.get() != 0.0D) {
				double deg = (double) (System.currentTimeMillis() % 3600000L) / 1000.0D * turn.get();
				GlStateManager.rotate((float) (deg % 360.0D), 0.0F, 1.0F, 0.0F);
			}
			GlStateManager.disableTexture2D();
			GlStateManager.disableBlend();
			GlStateManager.color(0.0F, 0.0F, 0.0F, 1.0F);
			for (int i = 0; i < 6; ++i) {
				side(i, HALF, 0.0D, false);
			}
			GlStateManager.enableTexture2D();
			GlStateManager.enableBlend();
			GlStateManager.tryBlendFuncSeparate(RealOpenGLEnums.GL_SRC_ALPHA, RealOpenGLEnums.GL_ONE_MINUS_SRC_ALPHA,
					RealOpenGLEnums.GL_ONE, RealOpenGLEnums.GL_ZERO);
			float l = light.getF();
			GlStateManager.color(l, l, l, 1.0F);
			mc.getTextureManager().bindTexture(TEXTURE);
			RenderUtil.smoothTexture();
			for (int i = 0; i < (above.get() ? 6 : 4); ++i) {
				side(i, HALF * size.get(), i < 4 ? HALF * height.get() : 0.0D, true);
			}
			GlStateManager.popMatrix();
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
			GlStateManager.disableBlend();
			GlStateManager.enableDepth();
			GlStateManager.depthMask(true);
			GlStateManager.enableCull();
			GlStateManager.enableAlpha();
			GlStateManager.enableFog();
		}

		/** sides 0 to 3 go around, 4 is above, 5 below */
		private static void side(int i, double r, double up, boolean texture) {
			GlStateManager.pushMatrix();
			if (i < 4) {
				GlStateManager.rotate(90.0F * (float) i, 0.0F, 1.0F, 0.0F);
			} else {
				GlStateManager.rotate(i == 4 ? 90.0F : -90.0F, 1.0F, 0.0F, 0.0F);
			}
			Tessellator tessellator = Tessellator.getInstance();
			WorldRenderer w = tessellator.getBuffer();
			if (texture) {
				w.begin(7, DefaultVertexFormats.POSITION_TEX);
				w.pos(-r, up + r, -HALF).tex(0.0D, 0.0D).endVertex();
				w.pos(-r, up - r, -HALF).tex(0.0D, 1.0D).endVertex();
				w.pos(r, up - r, -HALF).tex(1.0D, 1.0D).endVertex();
				w.pos(r, up + r, -HALF).tex(1.0D, 0.0D).endVertex();
			} else {
				w.begin(7, DefaultVertexFormats.POSITION);
				w.pos(-r, up + r, -HALF).endVertex();
				w.pos(-r, up - r, -HALF).endVertex();
				w.pos(r, up - r, -HALF).endVertex();
				w.pos(r, up + r, -HALF).endVertex();
			}
			tessellator.draw();
			GlStateManager.popMatrix();
		}
	}

	/** Read by AbstractClientPlayer. Only visible on this client; the one others get is set up in EaglerProfile. */
	public static final class Cape extends Mod {
		public static final ResourceLocation TEXTURE = new ResourceLocation("eagler:fluxus/cape.png");
		private final BoolSetting friends = add(new BoolSetting("Friends too", false)
				.describe("Shows the cape on players from your friends list as well."));

		public Cape() {
			super("Cape", "Gives you the FluxusXP cape in full resolution", Category.RENDER);
			// decoration: not in the module list and left alone by "All off"
			hidden = true;
			setEnabled(true);
		}

		public boolean wears(Entity e) {
			return e == mc.player || e instanceof FakeBody || friends.get() && FluxusClient.isFriend(e);
		}
	}

}
