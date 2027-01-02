/*
 * Part of FluxusXP. The behaviour of these modules is adapted to Minecraft 26.2 from Wurst7,
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors, https://github.com/Wurst-Imperium/Wurst7
 * Licensed under the GNU General Public License, version 3: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.fluxus.util;

import java.util.ArrayList;
import java.util.List;

import net.fluxus.module.Mod;
import net.fluxus.setting.BoolSetting;
import net.fluxus.setting.ModeSetting;
import net.fluxus.setting.NumSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Target selection shared by the combat modules: range, field of view, priority and entity filters. */
public final class Targeting {

	private final Minecraft mc = Minecraft.getInstance();
	private final NumSetting range;
	private final ModeSetting priority;
	private final NumSetting fov;
	private final BoolSetting los;
	private final NumSetting walls;
	private final BoolSetting players;
	private final BoolSetting hostile;
	private final BoolSetting neutral;
	private final BoolSetting passive;
	private final BoolSetting pets;
	private final BoolSetting invisible;

	public Targeting(Mod owner, double defRange, double maxRange, double defFov, boolean defLos, boolean choosePriority) {
		range = owner.add(new NumSetting("Range", defRange, 1.0D, maxRange, 0.05D)
				.describe("Distance to the hitbox. 26.2 servers ignore hits from more than 6 blocks."));
		priority = choosePriority
				? owner.add(new ModeSetting("Priority", new String[] { "Distance", "Angle", "Health" }, 1))
				: null;
		fov = owner.add(new NumSetting("FOV", defFov, 30.0D, 360.0D, 10.0D));
		los = owner.add(new BoolSetting("Check line of sight", defLos));
		walls = owner.add(new NumSetting("Wall range", 6.0D, 0.0D, 6.0D, 0.1D)
				.describe("Range for targets behind a wall. The 26.2 server itself has no check for walls, only for the distance."));
		players = owner.add(new BoolSetting("Players", true));
		hostile = owner.add(new BoolSetting("Hostile mobs", true));
		neutral = owner.add(new BoolSetting("Neutral mobs", false)
				.describe("Zombified piglins and endermen that leave you alone. Hitting one piglin angers the whole group."));
		passive = owner.add(new BoolSetting("Passive mobs", false));
		pets = owner.add(new BoolSetting("Pets", false));
		invisible = owner.add(new BoolSetting("Invisible", false));
	}

	public String rangeText() {
		return range.display();
	}

	public boolean accepts(Entity e) {
		if (!isAttackable(mc.player, e) || !invisible.get() && e.isInvisible()) {
			return false;
		}
		if (e instanceof Player) {
			return players.get() && !net.fluxus.FluxusClient.isProtected(e);
		}
		if (e instanceof Enemy) {
			return hostile.get() && (neutral.get() || !calm(e));
		}
		if (e instanceof TamableAnimal && ((TamableAnimal) e).isTame()
				|| e instanceof AbstractHorse && ((AbstractHorse) e).isTamed()) {
			return pets.get();
		}
		return passive.get();
	}

	public boolean inRange(Entity e) {
		Entity part = hitPart(e);
		return distanceToHitboxSq(mc.player, part) <= range.get() * range.get()
				&& reachable(part, walls.get());
	}

	/** in sight, or close enough to be hit through a wall */
	public static boolean reachable(Entity e, double wallRange) {
		LocalPlayer me = Minecraft.getInstance().player;
		return distanceToHitboxSq(me, e) < wallRange * wallRange || me.hasLineOfSight(e);
	}

	/** a mob that only fights back */
	private static boolean calm(Entity e) {
		return e instanceof ZombifiedPiglin && !((ZombifiedPiglin) e).isAggressive()
				|| e instanceof EnderMan && !((EnderMan) e).isCreepy();
	}

	/** every valid target */
	public List<Entity> all() {
		List<Entity> out = new ArrayList<Entity>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (accepts(e) && inRange(e) && (fov.get() >= 360.0D || angleTo(mc.player, e) <= fov.get() / 2.0D)
					&& (!los.get() || mc.player.hasLineOfSight(e))) {
				out.add(e);
			}
		}
		return out;
	}

	/** the target the priority setting prefers, or null */
	public Entity best() {
		List<Entity> list = all();
		Entity best = null;
		double bestScore = Double.MAX_VALUE;
		for (int i = 0; i < list.size(); ++i) {
			Entity e = list.get(i);
			double score;
			if (priority != null && priority.is("Distance")) {
				score = distanceToHitboxSq(mc.player, e);
			} else if (priority != null && priority.is("Health")) {
				score = (double) ((LivingEntity) e).getHealth();
			} else {
				score = angleTo(mc.player, e);
			}
			if (score < bestScore) {
				bestScore = score;
				best = e;
			}
		}
		return best;
	}

	/** don't fight while a chest or the inventory is open */
	public boolean paused() {
		return mc.player.getHealth() <= 0.0F || mc.gui.screen() instanceof AbstractContainerScreen;
	}

	public static boolean isAttackable(LocalPlayer me, Entity e) {
		return e instanceof LivingEntity && e != me && e != me.getVehicle() && !e.isRemoved() && ((LivingEntity) e).getHealth() > 0.0F
				&& !(e instanceof ArmorStand)
				&& !(e instanceof Player && ((Player) e).isSpectator());
	}

	/** living enemies by distance to the player, friends and teammates left out */
	public static List<LivingEntity> enemies(double range, boolean players, boolean hostile, boolean invisible) {
		Minecraft mc = Minecraft.getInstance();
		List<LivingEntity> out = new ArrayList<LivingEntity>();
		for (Entity e : mc.level.entitiesForRendering()) {
			boolean wanted = e instanceof Player ? players && !net.fluxus.FluxusClient.isProtected(e)
					: hostile && e instanceof Enemy && !calm(e);
			if (wanted && isAttackable(mc.player, e) && (invisible || !e.isInvisible())
					&& (double) mc.player.distanceTo(e) <= range) {
				out.add((LivingEntity) e);
			}
		}
		return out;
	}

	/** The ender dragon only takes damage through its parts: the closest one, the head if it is about as close. */
	public static Entity hitPart(Entity e) {
		EnderDragonPart[] parts = e instanceof EnderDragon ? ((EnderDragon) e).getSubEntities() : null;
		if (parts == null) {
			return e;
		}
		LocalPlayer me = Minecraft.getInstance().player;
		Entity best = e;
		double bestDist = Double.MAX_VALUE;
		for (int i = 0; i < parts.length; ++i) {
			double d = distanceToHitboxSq(me, parts[i]) - (parts[i] == ((EnderDragon) e).head ? 1.0D : 0.0D);
			if (d < bestDist) {
				bestDist = d;
				best = parts[i];
			}
		}
		return best;
	}

	public static double distanceToHitboxSq(LocalPlayer me, Entity e) {
		AABB bb = e.getBoundingBox();
		double ex = me.getX();
		double ey = me.getY() + (double) me.getEyeHeight();
		double ez = me.getZ();
		double dx = ex - Math.max(bb.minX, Math.min(ex, bb.maxX));
		double dy = ey - Math.max(bb.minY, Math.min(ey, bb.maxY));
		double dz = ez - Math.max(bb.minZ, Math.min(ez, bb.maxZ));
		return dx * dx + dy * dy + dz * dz;
	}

	public static Vec3 center(Entity e) {
		e = hitPart(e);
		return new Vec3(e.getX(), e.getY() + (double) e.getBbHeight() * 0.5D, e.getZ());
	}

	/** yaw and pitch needed to look at a point, the yaw continues from the current one */
	public static float[] rotationsTo(LocalPlayer me, Vec3 p) {
		double dx = p.x - me.getX();
		double dy = p.y - (me.getY() + (double) me.getEyeHeight());
		double dz = p.z - me.getZ();
		double flat = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, flat));
		return new float[] { me.getYRot() + wrap(yaw - me.getYRot()), Math.max(-90.0F, Math.min(90.0F, pitch)) };
	}

	public static double angleTo(LocalPlayer me, Entity e) {
		float[] r = rotationsTo(me, center(e));
		double y = (double) (r[0] - me.getYRot());
		double p = (double) (r[1] - me.getXRot());
		return Math.sqrt(y * y + p * p);
	}

	public static float wrap(float deg) {
		deg %= 360.0F;
		if (deg >= 180.0F) {
			deg -= 360.0F;
		}
		if (deg < -180.0F) {
			deg += 360.0F;
		}
		return deg;
	}

}
