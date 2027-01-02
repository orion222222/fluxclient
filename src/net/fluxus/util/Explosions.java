package net.fluxus.util;

import net.fluxus.hacks.CombatHacks;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;

/** Explosion damage worked out the way the 26.2 server does it: distance, cover, difficulty, armor, enchantments. */
public final class Explosions {

	public static final float CRYSTAL = 6.0F;
	public static final float BED = 5.0F;
	private static final EquipmentSlot[] ARMOR = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
			EquipmentSlot.FEET };

	private Explosions() {
	}

	/** damage if nothing stands in the way, before armor; cheap upper bound for damage() */
	public static double raw(Vec3 c, float size, LivingEntity e, double dx, double dz) {
		return curve(c, size, e, dx, dz, 1.0D);
	}

	/** dx and dz move the entity, used to look a few ticks ahead. The cover is the one it has now */
	public static double damage(Vec3 c, float size, LivingEntity e, double dx, double dz) {
		if (raw(c, size, e, dx, dz) <= 0.0D) {
			return 0.0D;
		}
		double d = curve(c, size, e, dx, dz, (double) ServerExplosion.getSeenPercent(c, e));
		if (e instanceof Player) {
			if (((Player) e).getAbilities().invulnerable) {
				return 0.0D;
			}
			Difficulty diff = e.level().getDifficulty();
			if (diff == Difficulty.PEACEFUL) {
				return 0.0D;
			} else if (diff == Difficulty.EASY) {
				d = Math.min(d / 2.0D + 1.0D, d);
			} else if (diff == Difficulty.HARD) {
				d = d * 1.5D;
			}
		}
		double armor = (double) e.getArmorValue();
		double toughness = 2.0D + e.getAttributeValue(Attributes.ARMOR_TOUGHNESS) / 4.0D;
		d *= 1.0D - Math.max(armor * 0.2D, Math.min(20.0D, armor - d / toughness)) / 25.0D;
		if (e.hasEffect(MobEffects.RESISTANCE)) {
			d *= Math.max(0.0D, 1.0D - 0.2D * (double) (e.getEffect(MobEffects.RESISTANCE).getAmplifier() + 1));
		}
		int prot = 0;
		for (int i = 0; i < ARMOR.length; ++i) {
			ItemStack s = e.getItemBySlot(ARMOR[i]);
			if (!s.isEmpty()) {
				prot += CombatHacks.level(s, Enchantments.PROTECTION) + 2 * CombatHacks.level(s, Enchantments.BLAST_PROTECTION);
			}
		}
		return d * (1.0D - (double) Math.min(20, prot) / 25.0D);
	}

	private static double curve(Vec3 c, float size, LivingEntity e, double dx, double dz, double cover) {
		double reach = (double) size * 2.0D;
		double x = e.getX() + dx - c.x;
		double y = e.getY() - c.y;
		double z = e.getZ() + dz - c.z;
		double dist = Math.sqrt(x * x + y * y + z * z) / reach;
		if (dist > 1.0D) {
			return 0.0D;
		}
		double k = (1.0D - dist) * cover;
		return (k * k + k) / 2.0D * 7.0D * reach + 1.0D;
	}

}
