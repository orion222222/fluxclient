/*
 * Part of FluxusXP. The behaviour of these modules is adapted to Minecraft 1.12.2 from Wurst7,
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
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;

/** Target selection shared by the combat modules: range, field of view, priority and entity filters. */
public final class Targeting {

	private final Minecraft mc = Minecraft.getMinecraft();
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
				.describe("Distance to the hitbox. 1.12.2 servers ignore hits from more than 6 blocks."));
		priority = choosePriority
				? owner.add(new ModeSetting("Priority", new String[] { "Distance", "Angle", "Health" }, 1))
				: null;
		fov = owner.add(new NumSetting("FOV", defFov, 30.0D, 360.0D, 10.0D));
		los = owner.add(new BoolSetting("Check line of sight", defLos));
		walls = owner.add(new NumSetting("Wall range", 3.0D, 0.0D, 6.0D, 0.1D)
				.describe("Range for targets behind a wall. 1.12.2 servers ignore hits through walls from 3 blocks on, and every hit costs you the attack cooldown."));
		players = owner.add(new BoolSetting("Players", true));
		hostile = owner.add(new BoolSetting("Hostile mobs", true));
		neutral = owner.add(new BoolSetting("Neutral mobs", false)
				.describe("Zombie pigmen and endermen that leave you alone. Hitting one pigman angers the whole group."));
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
		if (e instanceof EntityPlayer) {
			return players.get() && !net.fluxus.FluxusClient.isProtected(e);
		}
		if (e instanceof IMob) {
			return hostile.get() && (neutral.get() || !calm(e));
		}
		if (e instanceof EntityTameable && ((EntityTameable) e).isTamed()
				|| e instanceof AbstractHorse && ((AbstractHorse) e).isTame()) {
			return pets.get();
		}
		return passive.get();
	}

	public boolean inRange(Entity e) {
		Entity part = hitPart(e);
		return distanceToHitboxSq(mc.player, part) <= range.get() * range.get()
				&& reachable(part, walls.get());
	}

	/** the line of sight rule a server applies to hits, with its distances measured from feet to feet */
	public static boolean reachable(Entity e, double wallRange) {
		EntityPlayerSP me = Minecraft.getMinecraft().player;
		return me.getDistanceSqToEntity(e) < wallRange * wallRange || me.canEntityBeSeen(e);
	}

	/** a mob that only fights back */
	private static boolean calm(Entity e) {
		return e instanceof EntityPigZombie && !((EntityPigZombie) e).isArmsRaised()
				|| e instanceof EntityEnderman && !((EntityEnderman) e).isScreaming();
	}

	/** every valid target */
	public List<Entity> all() {
		List<Entity> out = new ArrayList<Entity>();
		List<Entity> list = mc.world.loadedEntityList;
		for (int i = 0; i < list.size(); ++i) {
			Entity e = list.get(i);
			if (accepts(e) && inRange(e) && (fov.get() >= 360.0D || angleTo(mc.player, e) <= fov.get() / 2.0D)
					&& (!los.get() || mc.player.canEntityBeSeen(e))) {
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
				score = (double) ((EntityLivingBase) e).getHealth();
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
		return mc.player.getHealth() <= 0.0F || mc.currentScreen instanceof GuiContainer;
	}

	public static boolean isAttackable(EntityPlayerSP me, Entity e) {
		return e instanceof EntityLivingBase && e != me && e != me.getRidingEntity() && !e.isDead && ((EntityLivingBase) e).getHealth() > 0.0F
				&& !(e instanceof EntityArmorStand) && !(e instanceof FreecamEntity)
				&& !(e instanceof EntityPlayer && ((EntityPlayer) e).isSpectator());
	}

	/** living enemies by distance to the player, friends and teammates left out */
	public static List<EntityLivingBase> enemies(double range, boolean players, boolean hostile, boolean invisible) {
		Minecraft mc = Minecraft.getMinecraft();
		List<EntityLivingBase> out = new ArrayList<EntityLivingBase>();
		List<Entity> list = mc.world.loadedEntityList;
		for (int i = 0; i < list.size(); ++i) {
			Entity e = list.get(i);
			boolean wanted = e instanceof EntityPlayer ? players && !net.fluxus.FluxusClient.isProtected(e)
					: hostile && e instanceof IMob && !calm(e);
			if (wanted && isAttackable(mc.player, e) && (invisible || !e.isInvisible())
					&& (double) mc.player.getDistanceToEntity(e) <= range) {
				out.add((EntityLivingBase) e);
			}
		}
		return out;
	}

	/** The ender dragon only takes damage through its parts: the closest one, the head if it is about as close. */
	public static Entity hitPart(Entity e) {
		Entity[] parts = e instanceof EntityDragon ? e.getParts() : null;
		if (parts == null) {
			return e;
		}
		EntityPlayerSP me = Minecraft.getMinecraft().player;
		Entity best = e;
		double bestDist = Double.MAX_VALUE;
		for (int i = 0; i < parts.length; ++i) {
			double d = distanceToHitboxSq(me, parts[i]) - (parts[i] == ((EntityDragon) e).dragonPartHead ? 1.0D : 0.0D);
			if (d < bestDist) {
				bestDist = d;
				best = parts[i];
			}
		}
		return best;
	}

	public static double distanceToHitboxSq(EntityPlayerSP me, Entity e) {
		AxisAlignedBB bb = e.getEntityBoundingBox();
		double ex = me.posX;
		double ey = me.posY + (double) me.getEyeHeight();
		double ez = me.posZ;
		double dx = ex - Math.max(bb.minX, Math.min(ex, bb.maxX));
		double dy = ey - Math.max(bb.minY, Math.min(ey, bb.maxY));
		double dz = ez - Math.max(bb.minZ, Math.min(ez, bb.maxZ));
		return dx * dx + dy * dy + dz * dz;
	}

	public static Vec3d center(Entity e) {
		e = hitPart(e);
		return new Vec3d(e.posX, e.posY + (double) e.height * 0.5D, e.posZ);
	}

	/** yaw and pitch needed to look at a point, the yaw continues from the current one */
	public static float[] rotationsTo(EntityPlayerSP me, Vec3d p) {
		double dx = p.xCoord - me.posX;
		double dy = p.yCoord - (me.posY + (double) me.getEyeHeight());
		double dz = p.zCoord - me.posZ;
		double flat = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, flat));
		return new float[] { me.rotationYaw + wrap(yaw - me.rotationYaw), Math.max(-90.0F, Math.min(90.0F, pitch)) };
	}

	public static double angleTo(EntityPlayerSP me, Entity e) {
		float[] r = rotationsTo(me, center(e));
		double y = (double) (r[0] - me.rotationYaw);
		double p = (double) (r[1] - me.rotationPitch);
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
