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
import net.fluxus.setting.ModeSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.util.AttackTimer;
import net.minecraft.init.MobEffects;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.fluxus.gui.Theme;
import net.fluxus.util.MoveUtil;
import net.fluxus.util.RenderUtil;
import net.fluxus.util.Targeting;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.network.play.client.CPacketPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

public final class CombatHacks {

	private static final String[] AURAS = { "Killaura", "MultiAura", "ClickAura", "TriggerBot", "AimAssist" };

	private CombatHacks() {
	}

	static void disableOtherAuras(Mod me) {
		for (int i = 0; i < AURAS.length; ++i) {
			if (!AURAS[i].equals(me.name)) {
				FluxusClient.disable(AURAS[i]);
			}
		}
	}

	static void attack(Mod m, Entity target) {
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
		mc.playerController.attackEntity(mc.player, Targeting.hitPart(target));
		mc.player.swingArm(EnumHand.MAIN_HAND);
	}

	public static final class Killaura extends Mod {
		private final Targeting targets = new Targeting(this, 5.0D, 10.0D, 360.0D, false, true);
		private final AttackTimer speed = new AttackTimer(this);
		private final ModeSetting targetMode = add(new ModeSetting("Target mode", new String[] { "Single", "Switch" }, 0)
				.describe("Single hits one target. Switch goes through every target in range, one hit each."));
		private final BoolSetting sticky = add(new BoolSetting("Sticky target", true)
				.describe("Keeps hitting the same target until it dies or leaves range, instead of re-picking every tick."));
		private final ModeSetting aim = add(new ModeSetting("Aim point", new String[] { "Center", "Eyes", "Nearest" }, 0)
				.describe("Where on the hitbox the silent rotation points. Nearest is the closest point to you."));
		private final NumSetting predict = add(new NumSetting("Predict ticks", 0.0D, 0.0D, 5.0D, 0.5D)
				.describe("Aims this many ticks ahead of a moving target."));
		private final ModeSetting crit = add(new ModeSetting("Crit timing", new String[] { "Off", "Falling only", "Auto jump" }, 0)
				.describe("Falling only waits until you are falling, so every hit is a vanilla critical. Auto jump also jumps for you."));
		private final BoolSetting weaponOnly = add(new BoolSetting("Weapon only", false)
				.describe("Only attacks while you hold a sword or an axe."));
		private final BoolSetting targetHud = add(new BoolSetting("Target HUD", true)
				.describe("Shows name, health and distance of the current target next to the crosshair."));
		private final BoolSetting indicator = add(new BoolSetting("Damage indicator", true)
				.describe("Shrinks a box inside the target as its health drops."));
		private Entity target;
		private Entity shown;
		private Entity locked;
		private boolean mayHit;
		private int switchIndex;

		public Killaura() {
			super("Killaura", "Automatically attacks entities around you", Category.COMBAT);
		}

		@Override
		public void onEnable() {
			disableOtherAuras(this);
			speed.reset();
			locked = null;
			switchIndex = 0;
		}

		@Override
		public void onDisable() {
			target = shown = locked = null;
		}

		@Override
		public void onPreUpdate() {
			target = shown = null;
			speed.update();
			if (targets.paused() || weaponOnly.get() && !holdingWeapon()) {
				locked = null;
				return;
			}
			Entity e = pick();
			shown = e;
			if (e == null) {
				return;
			}
			FluxusClient.autoSword.select(e);
			target = e;
			mayHit = critReady();
		}

		private boolean holdingWeapon() {
			net.minecraft.item.Item item = mc.player.getHeldItemMainhand().getItem();
			return item instanceof ItemSword || item instanceof ItemAxe;
		}

		private Entity pick() {
			if (targetMode.is("Switch")) {
				List<Entity> list = targets.all();
				if (list.isEmpty()) {
					return null;
				}
				switchIndex %= list.size();
				return list.get(switchIndex);
			}
			if (sticky.get() && locked != null && targets.all().contains(locked)) {
				return locked;
			}
			locked = targets.best();
			return locked;
		}

		/** true when the hit may go out now; with a crit timing set it waits for a falling player */
		private boolean critReady() {
			if (crit.is("Off")) {
				return true;
			}
			EntityPlayerSP p = mc.player;
			if (crit.is("Auto jump") && p.onGround && p.getCooledAttackStrength(10.0F) >= 1.0F && !p.isInWater() && !p.isInLava() && !p.isOnLadder()) {
				p.jump();
			}
			return canCrit(p);
		}

		@Override
		public void onPreMotion() {
			if (target == null) {
				return;
			}
			// the player has moved since onPreUpdate and may have landed by now
			mayHit = mayHit && speed.ready() && (crit.is("Off") || canCrit(mc.player));
			// a limited turn takes several ticks, so it has to start before the weapon is ready
			if (!mayHit && !FluxusClient.slowTurns() || !FluxusClient.faceServerSide(aimPoint(target))) {
				target = null;
			}
		}

		@Override
		public void onPostMotion() {
			if (target != null && mayHit && FluxusClient.aimed()) {
				if (!crit.is("Off") && mc.player.isSprinting()) {
					// a sprinting hit is never a critical in 1.12
					mc.player.stopSprintNow();
				}
				attack(this, target);
				speed.reset();
				if (targetMode.is("Switch")) {
					++switchIndex;
				}
				target = null;
			}
		}

		private Vec3d aimPoint(Entity e) {
			e = Targeting.hitPart(e);
			double lead = predict.get();
			double dx = (e.posX - e.lastTickPosX) * lead;
			double dz = (e.posZ - e.lastTickPosZ) * lead;
			Vec3d base;
			if (aim.is("Eyes")) {
				base = new Vec3d(e.posX, e.posY + (double) e.getEyeHeight(), e.posZ);
			} else if (aim.is("Nearest")) {
				AxisAlignedBB bb = e.getEntityBoundingBox();
				Vec3d eyes = mc.player.getPositionEyes(1.0F);
				base = new Vec3d(clamp(eyes.xCoord, bb.minX + 0.05D, bb.maxX - 0.05D),
						clamp(eyes.yCoord, bb.minY + 0.05D, bb.maxY - 0.05D),
						clamp(eyes.zCoord, bb.minZ + 0.05D, bb.maxZ - 0.05D));
			} else {
				base = Targeting.center(e);
			}
			return new Vec3d(base.xCoord + dx, base.yCoord, base.zCoord + dz);
		}

		private static double clamp(double v, double lo, double hi) {
			return Math.max(lo, Math.min(hi, v));
		}

		@Override
		public void onRender2D(int width, int height) {
			if (!targetHud.get() || shown == null || FluxusClient.freecamActive() || !(shown instanceof EntityLivingBase)) {
				return;
			}
			EntityLivingBase e = (EntityLivingBase) shown;
			FontRenderer fr = mc.fontRendererObj;
			float health = Math.max(0.0F, e.getHealth());
			float frac = Math.max(0.0F, Math.min(1.0F, health / e.getMaxHealth()));
			double dist = Math.sqrt(Targeting.distanceToHitboxSq(mc.player, e));
			String info = (int) Math.ceil((double) health) + " / " + (int) Math.ceil((double) e.getMaxHealth())
					+ "   " + ((double) (int) (dist * 10.0D)) / 10.0D + " m";
			int w = Math.max(110, Math.max(fr.getStringWidth(e.getName()), fr.getStringWidth(info)) + 14);
			int x = width / 2 + 28;
			int y = height / 2 - 18;
			Gui.drawRect(x, y, x + w, y + 34, Theme.HUD_BG);
			Gui.drawRect(x, y, x + 2, y + 34, Theme.WHITE);
			fr.drawStringWithShadow(e.getName(), (float) (x + 7), (float) (y + 4), Theme.TEXT);
			fr.drawString(info, x + 7, y + 15, Theme.TEXT_DIM);
			Gui.drawRect(x + 7, y + 27, x + w - 6, y + 29, Theme.LINE);
			Gui.drawRect(x + 7, y + 27, x + 7 + (int) ((float) (w - 13) * frac), y + 29, Theme.WHITE);
		}

		@Override
		public void onRender3D(float pt) {
			if (shown == null || !indicator.get() || FluxusClient.freecamActive() || !(shown instanceof EntityLivingBase)) {
				return;
			}
			EntityLivingBase e = (EntityLivingBase) shown;
			float health = Math.max(0.0F, Math.min(1.0F, e.getHealth() / e.getMaxHealth()));
			AxisAlignedBB bb = RenderUtil.boxOf(e, pt);
			double w = (bb.maxX - bb.minX) * (double) (1.0F - health) * 0.5D;
			double h = (bb.maxY - bb.minY) * (double) (1.0F - health) * 0.5D;
			bb = new AxisAlignedBB(bb.minX + w, bb.minY + h, bb.minZ + w, bb.maxX - w, bb.maxY - h, bb.maxZ - w);
			RenderUtil.begin3D(false);
			try {
				RenderUtil.fill(bb, 1.0F, 0.3F);
				RenderUtil.box(bb, 1.0F, 1.0F, 1.0F, 0.8F);
			} finally {
				RenderUtil.end3D(false);
			}
		}

		@Override
		public String getSuffix() {
			return targets.rangeText();
		}
	}

	public static final class MultiAura extends Mod {
		private final Targeting targets = new Targeting(this, 5.0D, 6.0D, 360.0D, false, false);
		private final AttackTimer speed = new AttackTimer(this);

		public MultiAura() {
			super("MultiAura", "Attacks every target in range at once", Category.COMBAT);
		}

		@Override
		public void onEnable() {
			disableOtherAuras(this);
			speed.reset();
		}

		@Override
		public void onPreUpdate() {
			speed.update();
		}

		@Override
		public void onPostMotion() {
			if (!speed.ready() || targets.paused()) {
				return;
			}
			List<Entity> list = targets.all();
			if (list.isEmpty()) {
				return;
			}
			FluxusClient.autoSword.select(list.get(0));
			EntityPlayerSP p = mc.player;
			for (int i = 0; i < list.size(); ++i) {
				float[] r = Targeting.rotationsTo(p, Targeting.center(list.get(i)));
				p.connection.sendPacket(new CPacketPlayer.Rotation(r[0], r[1], p.onGround));
				mc.playerController.attackEntity(p, Targeting.hitPart(list.get(i)));
			}
			// the client only reports a rotation that changed, so tell the server where we really look
			p.connection.sendPacket(new CPacketPlayer.Rotation(p.rotationYaw, p.rotationPitch, p.onGround));
			p.swingArm(EnumHand.MAIN_HAND);
			speed.reset();
		}
	}

	public static final class ClickAura extends Mod {
		private final Targeting targets = new Targeting(this, 5.0D, 10.0D, 360.0D, false, true);
		private final AttackTimer speed = new AttackTimer(this);
		private Entity target;

		public ClickAura() {
			super("ClickAura", "Attacks the closest target whenever you hold the attack button", Category.COMBAT);
		}

		@Override
		public void onEnable() {
			disableOtherAuras(this);
			speed.reset();
		}

		@Override
		public void onPreUpdate() {
			speed.update();
			target = null;
			if (mc.currentScreen != null || !mc.gameSettings.keyBindAttack.isKeyDown() || !speed.ready()
					|| targets.paused()) {
				return;
			}
			Entity e = targets.best();
			if (e == null) {
				return;
			}
			FluxusClient.autoSword.select(e);
			target = e;
		}

		@Override
		public void onPreMotion() {
			if (target != null && !FluxusClient.faceServerSide(Targeting.center(target))) {
				target = null;
			}
		}

		@Override
		public void onPostMotion() {
			if (target != null && FluxusClient.aimed()) {
				attack(this, target);
				speed.reset();
			}
			target = null;
		}
	}

	public static final class TriggerBot extends Mod {
		private final Targeting targets = new Targeting(this, 4.25D, 6.0D, 360.0D, false, false);
		private final AttackTimer speed = new AttackTimer(this);
		private final BoolSetting whileUsing = add(new BoolSetting("Attack while blocking", false));

		public TriggerBot() {
			super("TriggerBot", "Attacks the entity you are looking at", Category.COMBAT);
		}

		@Override
		public void onEnable() {
			disableOtherAuras(this);
			speed.reset();
		}

		@Override
		public void onPreUpdate() {
			speed.update();
			if (!speed.ready() || targets.paused() || !whileUsing.get() && mc.player.isHandActive()) {
				return;
			}
			RayTraceResult hit = mc.objectMouseOver;
			if (hit == null || hit.entityHit == null) {
				return;
			}
			Entity e = hit.entityHit;
			if (e instanceof MultiPartEntityPart && ((MultiPartEntityPart) e).entityDragonObj instanceof Entity) {
				e = (Entity) ((MultiPartEntityPart) e).entityDragonObj;
			}
			if (!targets.accepts(e) || !targets.inRange(e)) {
				return;
			}
			FluxusClient.autoSword.select(e);
			attack(this, e);
			speed.reset();
		}
	}

	public static final class AimAssist extends Mod {
		private final Targeting targets = new Targeting(this, 4.5D, 6.0D, 120.0D, true, false);
		private final NumSetting turn = add(new NumSetting("Rotation speed", 300.0D, 10.0D, 3600.0D, 10.0D));

		public AimAssist() {
			super("AimAssist", "Turns your view towards nearby targets", Category.COMBAT);
		}

		@Override
		public void onEnable() {
			disableOtherAuras(this);
		}

		@Override
		public void onPreUpdate() {
			if (mc.currentScreen != null || targets.paused()) {
				return;
			}
			Entity e = targets.best();
			if (e == null) {
				return;
			}
			FluxusClient.autoSword.select(e);
			float[] r = Targeting.rotationsTo(mc.player, Targeting.center(e));
			float dy = r[0] - mc.player.rotationYaw;
			float dp = r[1] - mc.player.rotationPitch;
			float dist = (float) Math.sqrt((double) (dy * dy + dp * dp));
			float max = turn.getF() / 20.0F;
			float k = dist > max ? max / dist : 1.0F;
			mc.player.rotationYaw += dy * k;
			mc.player.rotationPitch += dp * k;
		}
	}

	/** the conditions 1.12 needs for a critical hit, apart from the sprint state */
	static boolean canCrit(EntityPlayerSP p) {
		return p.fallDistance > 0.0F && !p.onGround && !p.isOnLadder() && !p.isInWater() && !p.isInLava()
				&& !p.isPotionActive(MobEffects.BLINDNESS) && !p.isRiding();
	}

	public static final class Criticals extends Mod {
		private final ModeSetting mode = add(
				new ModeSetting("Mode", new String[] { "Packet", "Mini Jump", "Full Jump" }, 0)
						.describe("Packet crits on the hit itself. The jump modes only crit on hits made while you are already in the air."));
		private final BoolSetting fullCharge = add(new BoolSetting("Only on full charge", true)
				.describe("Skips the critical when the weapon has not recharged, because that hit would not crit anyway."));
		private final BoolSetting stopSprint = add(new BoolSetting("Stop sprinting", true)
				.describe("A sprinting hit is never a critical in 1.12, so sprint is cancelled for the hit."));
		private final NumSetting delay = add(new NumSetting("Delay (ticks)", 0.0D, 0.0D, 10.0D, 1.0D)
				.describe("Minimum ticks between two critical tricks."));
		private int cooldown;

		public Criticals() {
			super("Criticals", "Turns every hit into a critical hit", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (cooldown > 0) {
				--cooldown;
			}
		}

		@Override
		public void onAttack(Entity target) {
			if (!(target instanceof EntityLivingBase) || !mc.player.onGround || mc.player.isInWater()
					|| mc.player.isInLava() || mc.player.isOnLadder() || cooldown > 0
					|| fullCharge.get() && mc.player.getCooledAttackStrength(0.5F) < 0.9F) {
				return;
			}
			cooldown = delay.getI();
			if (stopSprint.get() && mc.player.isSprinting()) {
				mc.player.stopSprintNow();
			}
			if (mode.is("Packet")) {
				fakeY(0.0625D, true);
				fakeY(0.0D, false);
				fakeY(1.1E-5D, false);
				fakeY(0.0D, false);
			} else if (mode.is("Mini Jump")) {
				mc.player.motionY = 0.1D;
				mc.player.fallDistance = 0.1F;
				mc.player.onGround = false;
			} else {
				mc.player.jump();
			}
		}

		private void fakeY(double off, boolean ground) {
			mc.player.connection.sendPacket(
					new CPacketPlayer.Position(mc.player.posX, mc.player.posY + off, mc.player.posZ, ground));
		}

		@Override
		public String getSuffix() {
			return mode.get();
		}
	}

	public static final class AntiKnockback extends Mod {
		private final NumSetting h = add(new NumSetting("Horizontal strength %", 100.0D, -100.0D, 200.0D, 5.0D));
		private final NumSetting v = add(new NumSetting("Vertical strength %", 100.0D, -100.0D, 200.0D, 5.0D));

		public AntiKnockback() {
			super("AntiKnockback", "Stops you from being pushed by hits and explosions", Category.COMBAT);
		}

		public double horizontal() {
			return 1.0D - h.get() / 100.0D;
		}

		public double vertical() {
			return 1.0D - v.get() / 100.0D;
		}
	}

	public static final class Reach extends Mod {
		private final NumSetting range = add(new NumSetting("Range", 6.0D, 3.0D, 10.0D, 0.1D)
				.describe("Attack and place distance. Most anti-cheats reject more than about 3.6."));

		public Reach() {
			super("Reach", "Lets you hit entities and blocks from further away", Category.COMBAT);
		}

		public double apply(double vanilla) {
			return Math.max(vanilla, range.get());
		}

		@Override
		public String getSuffix() {
			return range.display();
		}
	}

	public static final class Hitbox extends Mod {
		private final NumSetting expand = add(new NumSetting("Expand", 0.15D, 0.0D, 1.0D, 0.05D));

		public Hitbox() {
			super("Hitbox", "Makes other entities easier to aim at", Category.COMBAT);
		}

		public float expansion(Entity e) {
			return e instanceof EntityLivingBase && e != mc.player && !FluxusClient.isProtected(e) ? expand.getF() : 0.0F;
		}
	}

	public static final class AutoSword extends Mod {
		private final ModeSetting type = add(
				new ModeSetting("Preferred type", new String[] { "Any", "Sword", "Axe" }, 0));
		private final BoolSetting switchBack = add(new BoolSetting("Switch back", true));
		private final NumSetting release = add(new NumSetting("Release time", 10.0D, 1.0D, 200.0D, 1.0D));
		private int oldSlot = -1;
		private int mySlot = -1;
		/** food, a potion or a bow you scrolled to during a fight; your choice until you pick another slot */
		private int userSlot = -1;
		private int timer;

		public AutoSword() {
			super("AutoSword", "Switches to the best weapon in your hotbar when you attack", Category.COMBAT);
		}

		@Override
		public void onDisable() {
			restore();
		}

		@Override
		public void onNewPlayer() {
			oldSlot = userSlot = -1;
			timer = 0;
		}

		@Override
		public void onPreUpdate() {
			RayTraceResult hit = mc.objectMouseOver;
			if (hit != null && hit.entityHit != null && Targeting.isAttackable(mc.player, hit.entityHit)
					&& !FluxusClient.isProtected(hit.entityHit)) {
				select(hit.entityHit);
			}
			if (timer > 0) {
				--timer;
				return;
			}
			restore();
		}

		public void select(Entity target) {
			if (!isEnabled() || FluxusClient.autoEat.isEating() || FluxusClient.autoGapple.isEating()
					|| mc.player.isHandActive() && mc.player.getActiveHand() == EnumHand.MAIN_HAND) {
				// switching now would cancel the meal or the bow shot
				return;
			}
			int selected = mc.player.inventory.currentItem;
			if (oldSlot >= 0 && selected != mySlot
					&& mc.player.getHeldItemMainhand().getItemUseAction() != EnumAction.NONE) {
				userSlot = selected;
			}
			if (selected == userSlot && !mc.player.getHeldItemMainhand().func_190926_b()) {
				return;
			}
			userSlot = -1;
			int best = -1;
			double bestDps = 0.0D;
			// start with the held slot so that a tie doesn't cause a switch
			for (int i = 0; i < 9; ++i) {
				int slot = (selected + i) % 9;
				double d = dps(mc.player.inventory.getStackInSlot(slot), target);
				if (d > bestDps) {
					bestDps = d;
					best = slot;
				}
			}
			if (best < 0) {
				return;
			}
			if (oldSlot < 0) {
				oldSlot = selected;
			}
			mc.player.inventory.currentItem = mySlot = best;
			timer = release.getI();
		}

		private double dps(ItemStack s, Entity target) {
			if (!(s.getItem() instanceof ItemSword) && !(s.getItem() instanceof ItemTool)) {
				return 0.0D;
			}
			double damage = 1.0D + bonus(s, SharedMonsterAttributes.ATTACK_DAMAGE);
			if (target instanceof EntityLivingBase) {
				damage += (double) EnchantmentHelper.getModifierForCreature(s,
						((EntityLivingBase) target).getCreatureAttribute());
			}
			double d = damage * (4.0D + bonus(s, SharedMonsterAttributes.ATTACK_SPEED));
			if (type.is("Sword") && s.getItem() instanceof ItemSword || type.is("Axe") && s.getItem() instanceof ItemAxe) {
				d += 1000.0D;
			}
			return d;
		}

		private static double bonus(ItemStack s, IAttribute attribute) {
			double sum = 0.0D;
			for (AttributeModifier m : s.getAttributeModifiers(EntityEquipmentSlot.MAINHAND)
					.get(attribute.getAttributeUnlocalizedName())) {
				sum += m.getAmount();
			}
			return sum;
		}

		private void restore() {
			// not if you picked another slot yourself in the meantime
			if (oldSlot >= 0 && switchBack.get() && mc.player != null && mc.player.inventory.currentItem == mySlot) {
				mc.player.inventory.currentItem = oldSlot;
			}
			oldSlot = -1;
		}
	}

	public static final class AutoArmor extends Mod {
		private final BoolSetting enchants = add(new BoolSetting("Use enchantments", true));
		private final BoolSetting moving = add(new BoolSetting("Swap while moving", false));
		private final NumSetting delay = add(new NumSetting("Delay", 2.0D, 0.0D, 20.0D, 1.0D));
		private int timer;

		public AutoArmor() {
			super("AutoArmor", "Puts on the best armor you carry", Category.COMBAT);
		}

		@Override
		public void onPreUpdate() {
			if (timer > 0) {
				--timer;
				return;
			}
			if (!mc.player.inventory.getItemStack().func_190926_b() || !FluxusClient.ownInventory()
					|| !moving.get() && MoveUtil.isMoving(mc.player) || mc.player.isDead) {
				return;
			}
			// armor inventory: 0 boots, 1 leggings, 2 chestplate, 3 helmet
			for (int type = 0; type < 4; ++type) {
				ItemStack worn = mc.player.inventory.armorItemInSlot(type);
				// cursed armor can't be taken off
				if (!worn.func_190926_b() && (!(worn.getItem() instanceof ItemArmor)
						|| EnchantmentHelper.func_190938_b(worn) && !mc.player.capabilities.isCreativeMode)) {
					continue;
				}
				int best = -1;
				int bestValue = value(worn);
				for (int i = 0; i < 36; ++i) {
					ItemStack s = mc.player.inventory.getStackInSlot(i);
					if (s.getItem() instanceof ItemArmor
							&& ((ItemArmor) s.getItem()).armorType.getIndex() == type && value(s) > bestValue
							&& !EnchantmentHelper.func_190938_b(s)) {
						best = i;
						bestValue = value(s);
					}
				}
				if (best < 0 || !worn.func_190926_b() && mc.player.inventory.getFirstEmptyStack() < 0) {
					continue;
				}
				if (!worn.func_190926_b()) {
					FluxusClient.click(8 - type, 0, ClickType.QUICK_MOVE);
				}
				FluxusClient.click(best < 9 ? 36 + best : best, 0, ClickType.QUICK_MOVE);
				timer = delay.getI();
				return;
			}
		}

		private int value(ItemStack s) {
			if (!(s.getItem() instanceof ItemArmor)) {
				return 0;
			}
			ItemArmor a = (ItemArmor) s.getItem();
			int prot = enchants.get() ? EnchantmentHelper.getEnchantmentLevel(Enchantments.PROTECTION, s) : 0;
			return a.damageReduceAmount * 5 + prot * 3 + (int) a.toughness;
		}
	}

	public static final class AutoTotem extends Mod {
		private final NumSetting delay = add(new NumSetting("Delay", 0.0D, 0.0D, 20.0D, 1.0D));
		private final NumSetting health = add(new NumSetting("Health (0 = always)", 0.0D, 0.0D, 10.0D, 0.5D));
		private int putBack = -1;
		private int totems;
		private int timer;
		private boolean had;

		public AutoTotem() {
			super("AutoTotem", "Keeps a totem of undying in your off hand", Category.COMBAT);
		}

		@Override
		public void onEnable() {
			putBack = -1;
			had = false;
			timer = 0;
		}

		@Override
		public void onNewPlayer() {
			onEnable();
		}

		@Override
		public void onPreUpdate() {
			if (!FluxusClient.ownInventory()) {
				return;
			}
			if (putBack >= 0) {
				if (!mc.player.inventory.getItemStack().func_190926_b()) {
					FluxusClient.click(putBack, 0, ClickType.PICKUP);
				}
				putBack = -1;
			}
			boolean busy = !mc.player.inventory.getItemStack().func_190926_b();
			totems = 0;
			int slot = -1;
			for (int i = 0; i < 36; ++i) {
				if (mc.player.inventory.getStackInSlot(i).getItem() == Items.TOTEM_OF_UNDYING) {
					++totems;
					if (slot < 0) {
						slot = i < 9 ? 36 + i : i;
					}
				}
			}
			ItemStack off = mc.player.getHeldItemOffhand();
			if (off.getItem() == Items.TOTEM_OF_UNDYING) {
				++totems;
				had = true;
				return;
			}
			if (had) {
				timer = delay.getI();
				had = false;
			}
			if (busy || slot < 0 || health.get() > 0.0D && (double) mc.player.getHealth() > health.get() * 2.0D) {
				return;
			}
			if (timer > 0) {
				--timer;
				return;
			}
			FluxusClient.click(slot, 0, ClickType.PICKUP);
			FluxusClient.click(45, 0, ClickType.PICKUP);
			if (!off.func_190926_b()) {
				putBack = slot;
			}
		}

		@Override
		public String getSuffix() {
			return Integer.toString(totems);
		}
	}

}
