package net.fluxus.util;

import net.minecraft.client.entity.EntityPlayerSP;

public final class MoveUtil {

	private MoveUtil() {
	}

	public static boolean isMoving(EntityPlayerSP p) {
		return p.movementInput.field_192832_b != 0.0F || p.movementInput.moveStrafe != 0.0F;
	}

	/**
	 * Horizontal motion (x, z) for the current movement input at the given speed
	 * in blocks per tick.
	 */
	public static double[] direction(EntityPlayerSP p, double speed) {
		float forward = p.movementInput.field_192832_b;
		float strafe = p.movementInput.moveStrafe;
		float yaw = p.rotationYaw;
		if (forward == 0.0F && strafe == 0.0F) {
			return new double[] { 0.0D, 0.0D };
		}
		if (forward != 0.0F) {
			if (strafe > 0.0F) {
				yaw += forward > 0.0F ? -45.0F : 45.0F;
			} else if (strafe < 0.0F) {
				yaw += forward > 0.0F ? 45.0F : -45.0F;
			}
			strafe = 0.0F;
			forward = forward > 0.0F ? 1.0F : -1.0F;
		}
		double rad = Math.toRadians((double) (yaw + 90.0F));
		double cos = Math.cos(rad);
		double sin = Math.sin(rad);
		return new double[] { (double) forward * speed * cos + (double) strafe * speed * sin,
				(double) forward * speed * sin - (double) strafe * speed * cos };
	}

}
