package net.fluxus.util;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class MoveUtil {

	private MoveUtil() {
	}

	public static boolean isMoving(LocalPlayer p) {
		return p.input.getMoveVector().lengthSquared() > 0.0F;
	}

	public static void set(LocalPlayer p, double x, double y, double z) {
		p.setDeltaMovement(new Vec3(x, y, z));
	}

	public static void setY(LocalPlayer p, double y) {
		Vec3 v = p.getDeltaMovement();
		p.setDeltaMovement(new Vec3(v.x, y, v.z));
	}

	public static void setFlat(LocalPlayer p, double x, double z) {
		p.setDeltaMovement(new Vec3(x, p.getDeltaMovement().y, z));
	}

	/** horizontal motion (x, z) for the keys that are held, at the given speed in blocks per tick */
	public static double[] direction(LocalPlayer p, double speed) {
		float forward = Math.signum(p.input.getMoveVector().y);
		float strafe = Math.signum(p.input.getMoveVector().x);
		if (forward == 0.0F && strafe == 0.0F) {
			return new double[] { 0.0D, 0.0D };
		}
		// 0 is straight ahead, left is negative
		double turn = Math.toDegrees(Math.atan2((double) -strafe, (double) forward));
		double rad = Math.toRadians((double) p.getYRot() + turn);
		return new double[] { -Math.sin(rad) * speed, Math.cos(rad) * speed };
	}

	public static void hold(KeyMapping key) {
		if (!key.isDown()) {
			key.setDown(true);
		}
	}

	/** back to what you are really holding */
	public static void release(KeyMapping key) {
		InputConstants.Key k = InputConstants.getKey(key.saveString());
		Minecraft mc = Minecraft.getInstance();
		boolean down;
		if (k.getType() == InputConstants.Type.MOUSE) {
			down = k.getValue() == 0 ? mc.mouseHandler.isLeftPressed()
					: (k.getValue() == 1 ? mc.mouseHandler.isRightPressed() : mc.mouseHandler.isMiddlePressed());
		} else {
			down = Keys.isDown(k.getValue());
		}
		if (key.isDown() != down) {
			key.setDown(down);
		}
	}

}
