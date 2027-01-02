/*
 * Part of FluxusXP. The behaviour of these modules is adapted to Minecraft 26.2 from Wurst7,
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors, https://github.com/Wurst-Imperium/Wurst7
 * Licensed under the GNU General Public License, version 3: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.fluxus.hacks;

import java.util.List;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.fluxus.FluxusClient;
import net.fluxus.module.Category;
import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.ModeSetting;
import net.fluxus.setting.NumSetting;
import net.fluxus.util.AttackTimer;
import net.fluxus.util.Draw;
import net.fluxus.util.MoveUtil;
import net.fluxus.util.Targeting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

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

	public static int level(ItemStack s, ResourceKey<Enchantment> enchantment) {
		for (Object2IntMap.Entry<Holder<Enchantment>> e : s.getEnchantments().entrySet()) {
			if (e.getKey().is(enchantment)) {
				return e.getIntValue();
			}
		}
		return 0;
	}

	/** what the item adds to an attribute while it is in that slot */
	static double bonus(ItemStack s, EquipmentSlot slot, Holder<Attribute> attribute) {
		double sum = 0.0D;
		ItemAttributeModifiers all = s.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		for (ItemAttributeModifiers.Entry e : all.modifiers()) {
			if (e.slot().test(slot) && e.attribute().is(attribute) && e.modifier().operation() == AttributeModifier.Operation.ADD_VALUE) {
				sum += e.modifier().amount();
			}
		}
		return sum;
	}

	static void attack(Mod m, Entity target) {
		Minecraft mc = Minecraft.getInstance();
		mc.gameMode.attack(mc.player, Targeting.hitPart(target));
		mc.player.swing(InteractionHand.MAIN_HAND);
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
				.describe("Only attacks while you hold a sword, an axe or a mace."));
		public final BoolSetting targetHud = add(new BoolSetting("Target HUD", true)
				.describe("Shows name, health and distance of the current target. Move it with Edit HUD."));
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
			ItemStack s = mc.player.getMainHandItem();
			return s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES) || s.is(Items.MACE);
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
			LocalPlayer p = mc.player;
			if (crit.is("Auto jump") && p.onGround() && p.getAttackStrengthScale(10.0F) >= 1.0F && !p.isInWater() && !p.isInLava() && !p.onClimbable()) {
				p.jumpFromGround();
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
					// a sprinting hit is never a critical
					stopSprint(mc.player);
				}
				attack(this, target);
				speed.reset();
				if (targetMode.is("Switch")) {
					++switchIndex;
				}
				target = null;
			}
		}

		private Vec3 aimPoint(Entity e) {
			e = Targeting.hitPart(e);
			double lead = predict.get();
			double dx = (e.getX() - e.xo) * lead;
			double dz = (e.getZ() - e.zo) * lead;
			Vec3 base;
			if (aim.is("Eyes")) {
				base = new Vec3(e.getX(), e.getY() + (double) e.getEyeHeight(), e.getZ());
			} else if (aim.is("Nearest")) {
				AABB bb = e.getBoundingBox();
				Vec3 eyes = mc.player.getEyePosition();
				base = new Vec3(clamp(eyes.x, bb.minX + 0.05D, bb.maxX - 0.05D),
						clamp(eyes.y, bb.minY + 0.05D, bb.maxY - 0.05D),
						clamp(eyes.z, bb.minZ + 0.05D, bb.maxZ - 0.05D));
			} else {
				base = Targeting.center(e);
			}
			return new Vec3(base.x + dx, base.y, base.z + dz);
		}

		private static double clamp(double v, double lo, double hi) {
			return Math.max(lo, Math.min(hi, v));
		}

		/** for the target display of the overlay */
		public LivingEntity shownTarget() {
			return isEnabled() && shown instanceof LivingEntity
					? (LivingEntity) shown : null;
		}

		@Override
		public void onRender3D(float pt) {
			if (shown == null || !indicator.get() || !(shown instanceof LivingEntity)) {
				return;
			}
			LivingEntity e = (LivingEntity) shown;
			float health = Math.max(0.0F, Math.min(1.0F, e.getHealth() / e.getMaxHealth()));
			AABB bb = Draw.boxOf(e, pt);
			bb = bb.inflate((bb.maxX - bb.minX) * (double) (health - 1.0F) * 0.5D,
					(bb.maxY - bb.minY) * (double) (health - 1.0F) * 0.5D, (bb.maxZ - bb.minZ) * (double) (health - 1.0F) * 0.5D);
			Draw.box(bb, 0xCCFFFFFF, 0x4DFFFFFF);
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
			LocalPlayer p = mc.player;
			for (int i = 0; i < list.size(); ++i) {
				float[] r = Targeting.rotationsTo(p, Targeting.center(list.get(i)));
				p.connection.send(new ServerboundMovePlayerPacket.Rot(r[0], r[1], p.onGround(), p.horizontalCollision));
				mc.gameMode.attack(p, Targeting.hitPart(list.get(i)));
			}
			// the client only reports a rotation that changed, so tell the server where we really look
			p.connection.send(new ServerboundMovePlayerPacket.Rot(p.getYRot(), p.getXRot(), p.onGround(), p.horizontalCollision));
			p.swing(InteractionHand.MAIN_HAND);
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
			if (mc.gui.screen() != null || !mc.options.keyAttack.isDown() || !speed.ready()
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
			if (!speed.ready() || targets.paused() || !whileUsing.get() && mc.player.isUsingItem()) {
				return;
			}
			if (!(mc.hitResult instanceof EntityHitResult)) {
				return;
			}
			Entity e = ((EntityHitResult) mc.hitResult).getEntity();
			if (e instanceof EnderDragonPart) {
				e = ((EnderDragonPart) e).parentMob;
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
			if (mc.gui.screen() != null || targets.paused()) {
				return;
			}
			Entity e = targets.best();
			if (e == null) {
				return;
			}
			FluxusClient.autoSword.select(e);
			float[] r = Targeting.rotationsTo(mc.player, Targeting.center(e));
			float dy = r[0] - mc.player.getYRot();
			float dp = r[1] - mc.player.getXRot();
			float dist = (float) Math.sqrt((double) (dy * dy + dp * dp));
			float max = turn.getF() / 20.0F;
			float k = dist > max ? max / dist : 1.0F;
			mc.player.setYRot(mc.player.getYRot() + dy * k);
			mc.player.setXRot(mc.player.getXRot() + dp * k);
		}
	}

	/** the server has to know before the hit arrives */
	static void stopSprint(LocalPlayer p) {
		p.setSprinting(false);
		p.connection.send(new ServerboundPlayerCommandPacket(p, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
	}

	/** the conditions the game needs for a critical hit, apart from the sprint state */
	static boolean canCrit(LocalPlayer p) {
		return p.fallDistance > 0.0D && !p.onGround() && !p.onClimbable() && !p.isInWater() && !p.isInLava()
				&& !p.hasEffect(MobEffects.BLINDNESS) && !p.isPassenger();
	}

	public static final class Criticals extends Mod {
		private final ModeSetting mode = add(
				new ModeSetting("Mode", new String[] { "Packet", "Mini Jump", "Full Jump" }, 0)
						.describe("Packet crits on the hit itself. The jump modes only crit on hits made while you are already in the air."));
		private final BoolSetting fullCharge = add(new BoolSetting("Only on full charge", true)
				.describe("Skips the critical when the weapon has not recharged, because that hit would not crit anyway."));
		private final BoolSetting stopSprint = add(new BoolSetting("Stop sprinting", true)
				.describe("A sprinting hit is never a critical, so sprint is cancelled for the hit."));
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
			if (!(target instanceof LivingEntity) || !mc.player.onGround() || mc.player.isInWater()
					|| mc.player.isInLava() || mc.player.onClimbable() || cooldown > 0
					|| fullCharge.get() && mc.player.getAttackStrengthScale(0.5F) < 0.9F) {
				return;
			}
			cooldown = delay.getI();
			if (stopSprint.get() && mc.player.isSprinting()) {
				stopSprint(mc.player);
			}
			if (mode.is("Packet")) {
				fakeY(0.0625D, true);
				fakeY(0.0D, false);
				fakeY(1.1E-5D, false);
				fakeY(0.0D, false);
			} else if (mode.is("Mini Jump")) {
				MoveUtil.setY(mc.player, 0.1D);
				mc.player.fallDistance = 0.1D;
				mc.player.setOnGround(false);
			} else {
				mc.player.jumpFromGround();
			}
		}

		private void fakeY(double off, boolean ground) {
			mc.player.connection.send(new ServerboundMovePlayerPacket.Pos(mc.player.getX(), mc.player.getY() + off,
					mc.player.getZ(), ground, mc.player.horizontalCollision));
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
				.describe("Attack and place distance. The server accepts hits up to 3 blocks beyond your normal reach and blocks up to 1 beyond."));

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
			return e instanceof LivingEntity && e != mc.player && !FluxusClient.isProtected(e) ? expand.getF() : 0.0F;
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
			if (mc.hitResult instanceof EntityHitResult) {
				Entity e = ((EntityHitResult) mc.hitResult).getEntity();
				if (Targeting.isAttackable(mc.player, e) && !FluxusClient.isProtected(e)) {
					select(e);
				}
			}
			if (timer > 0) {
				--timer;
				return;
			}
			restore();
		}

		public void select(Entity target) {
			if (!isEnabled() || FluxusClient.autoEat.isEating() || FluxusClient.autoGapple.isEating()
					|| mc.player.isUsingItem() && mc.player.getUsedItemHand() == InteractionHand.MAIN_HAND) {
				// switching now would cancel the meal or the bow shot
				return;
			}
			int selected = mc.player.getInventory().getSelectedSlot();
			if (oldSlot >= 0 && selected != mySlot
					&& mc.player.getMainHandItem().getUseAnimation() != ItemUseAnimation.NONE) {
				userSlot = selected;
			}
			if (selected == userSlot && !mc.player.getMainHandItem().isEmpty()) {
				return;
			}
			userSlot = -1;
			int best = -1;
			double bestDps = 0.0D;
			// start with the held slot so that a tie doesn't cause a switch
			for (int i = 0; i < 9; ++i) {
				int slot = (selected + i) % 9;
				double d = dps(mc.player.getInventory().getItem(slot), target);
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
			mySlot = best;
			mc.player.getInventory().setSelectedSlot(best);
			timer = release.getI();
		}

		private double dps(ItemStack s, Entity target) {
			// spears hit in their own way and are left to you
			if (s.has(DataComponents.PIERCING_WEAPON) || bonus(s, EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE) <= 0.0D) {
				return 0.0D;
			}
			double damage = 1.0D + bonus(s, EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE);
			int sharp = level(s, Enchantments.SHARPNESS);
			if (sharp > 0) {
				damage += 0.5D + 0.5D * (double) sharp;
			}
			if (target.is(EntityTypeTags.SENSITIVE_TO_SMITE)) {
				damage += 2.5D * (double) level(s, Enchantments.SMITE);
			}
			if (target.is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)) {
				damage += 2.5D * (double) level(s, Enchantments.BANE_OF_ARTHROPODS);
			}
			double d = damage * (4.0D + bonus(s, EquipmentSlot.MAINHAND, Attributes.ATTACK_SPEED));
			if (type.is("Sword") && s.is(ItemTags.SWORDS) || type.is("Axe") && s.is(ItemTags.AXES)) {
				d += 1000.0D;
			}
			return d;
		}

		private void restore() {
			// not if you picked another slot yourself in the meantime
			if (oldSlot >= 0 && switchBack.get() && mc.player != null && mc.player.getInventory().getSelectedSlot() == mySlot) {
				mc.player.getInventory().setSelectedSlot(oldSlot);
			}
			oldSlot = -1;
		}
	}

	public static final class AutoArmor extends Mod {
		private static final EquipmentSlot[] SLOTS = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
				EquipmentSlot.FEET };
		private final BoolSetting enchants = add(new BoolSetting("Use enchantments", true));
		private final ModeSetting prefer = add(new ModeSetting("Prefer", new String[] { "Protection", "Blast protection" }, 0)
				.describe("Which enchantment counts more. Blast protection is the better one against crystals."));
		private final BoolSetting keepElytra = add(new BoolSetting("Keep elytra", true)
				.describe("Leaves an elytra on instead of swapping it for a chestplate."));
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
			if (!mc.player.containerMenu.getCarried().isEmpty() || !FluxusClient.ownInventory()
					|| !moving.get() && MoveUtil.isMoving(mc.player) || mc.player.isDeadOrDying()) {
				return;
			}
			for (int type = 0; type < SLOTS.length; ++type) {
				ItemStack worn = mc.player.getItemBySlot(SLOTS[type]);
				// cursed armor can't be taken off
				if (!worn.isEmpty() && level(worn, Enchantments.BINDING_CURSE) > 0 && !mc.player.getAbilities().instabuild
						|| keepElytra.get() && worn.has(DataComponents.GLIDER)) {
					continue;
				}
				int best = -1;
				double bestValue = value(worn, SLOTS[type]);
				for (int i = 0; i < 36; ++i) {
					ItemStack s = mc.player.getInventory().getItem(i);
					double v = value(s, SLOTS[type]);
					if (v > bestValue && level(s, Enchantments.BINDING_CURSE) == 0) {
						best = i;
						bestValue = v;
					}
				}
				if (best < 0 || !worn.isEmpty() && mc.player.getInventory().getFreeSlot() < 0) {
					continue;
				}
				// the armor slots of your own inventory are 5 helmet, 6 chest, 7 legs, 8 boots
				if (!worn.isEmpty()) {
					FluxusClient.click(5 + type, 0, ContainerInput.QUICK_MOVE);
				}
				FluxusClient.click(best < 9 ? 36 + best : best, 0, ContainerInput.QUICK_MOVE);
				timer = delay.getI();
				return;
			}
		}

		/** 0 if the item isn't armor for this slot */
		private double value(ItemStack s, EquipmentSlot slot) {
			Equippable e = s.get(DataComponents.EQUIPPABLE);
			if (e == null || e.slot() != slot) {
				return 0.0D;
			}
			double armor = bonus(s, slot, Attributes.ARMOR);
			if (armor <= 0.0D) {
				return 0.0D;
			}
			double prot = 0.0D;
			if (enchants.get()) {
				int normal = level(s, Enchantments.PROTECTION);
				int blast = level(s, Enchantments.BLAST_PROTECTION);
				// against an explosion a level of blast protection is worth two of protection
				prot = prefer.is("Protection") ? normal * 3 + blast : normal * 2 + blast * 4;
			}
			return armor * 5.0D + prot + bonus(s, slot, Attributes.ARMOR_TOUGHNESS);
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
				if (!mc.player.containerMenu.getCarried().isEmpty()) {
					FluxusClient.click(putBack, 0, ContainerInput.PICKUP);
				}
				putBack = -1;
			}
			boolean busy = !mc.player.containerMenu.getCarried().isEmpty();
			totems = 0;
			int slot = -1;
			for (int i = 0; i < 36; ++i) {
				if (mc.player.getInventory().getItem(i).getItem() == Items.TOTEM_OF_UNDYING) {
					++totems;
					if (slot < 0) {
						slot = i < 9 ? 36 + i : i;
					}
				}
			}
			ItemStack off = mc.player.getOffhandItem();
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
			FluxusClient.click(slot, 0, ContainerInput.PICKUP);
			FluxusClient.click(45, 0, ContainerInput.PICKUP);
			if (!off.isEmpty()) {
				putBack = slot;
			}
		}

		@Override
		public String getSuffix() {
			return Integer.toString(totems);
		}
	}

}
