package net.fluxus.util;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.util.CombatRules;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.EnumDifficulty;

/** Explosion damage worked out the way the 1.12.2 server does it: distance, cover, difficulty, armor, enchantments. */
public final class Explosions {

	public static final float CRYSTAL = 6.0F;
	public static final float BED = 5.0F;

	private Explosions() {
	}

	/** damage if nothing stands in the way, before armor; cheap upper bound for damage() */
	public static double raw(Vec3d c, float size, EntityLivingBase e, double dx, double dz) {
		return curve(c, size, e, dx, dz, 1.0D);
	}

	/** dx and dz move the entity, used to look a few ticks ahead */
	public static double damage(Vec3d c, float size, EntityLivingBase e, double dx, double dz) {
		AxisAlignedBB bb = e.getEntityBoundingBox().offset(dx, 0.0D, dz);
		double d = curve(c, size, e, dx, dz, (double) e.world.getBlockDensity(c, bb));
		if (d <= 0.0D) {
			return 0.0D;
		}
		if (e instanceof EntityPlayer) {
			if (((EntityPlayer) e).capabilities.disableDamage) {
				return 0.0D;
			}
			EnumDifficulty diff = e.world.getDifficulty();
			if (diff == EnumDifficulty.PEACEFUL) {
				return 0.0D;
			} else if (diff == EnumDifficulty.EASY) {
				d = Math.min(d / 2.0D + 1.0D, d);
			} else if (diff == EnumDifficulty.HARD) {
				d = d * 1.5D;
			}
		}
		float f = CombatRules.getDamageAfterAbsorb((float) d, (float) e.getTotalArmorValue(),
				(float) e.getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS).getAttributeValue());
		if (e.isPotionActive(MobEffects.RESISTANCE)) {
			int left = 25 - (e.getActivePotionEffect(MobEffects.RESISTANCE).getAmplifier() + 1) * 5;
			f = Math.max(0.0F, f * (float) left / 25.0F);
		}
		int prot = EnchantmentHelper.getEnchantmentModifierDamage(e.getArmorInventoryList(),
				DamageSource.causeExplosionDamage((EntityLivingBase) null));
		if (prot > 0) {
			f = CombatRules.getDamageAfterMagicAbsorb(f, (float) prot);
		}
		return (double) f;
	}

	private static double curve(Vec3d c, float size, EntityLivingBase e, double dx, double dz, double cover) {
		double reach = (double) size * 2.0D;
		double x = e.posX + dx - c.xCoord;
		double y = e.posY - c.yCoord;
		double z = e.posZ + dz - c.zCoord;
		double dist = Math.sqrt(x * x + y * y + z * z) / reach;
		if (dist > 1.0D) {
			return 0.0D;
		}
		double k = (1.0D - dist) * cover;
		return (double) (int) ((k * k + k) / 2.0D * 7.0D * reach + 1.0D);
	}

}
