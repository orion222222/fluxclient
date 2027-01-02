/*
 * Part of FluxusXP. The behaviour of these modules is adapted to Minecraft 26.2 from Wurst7,
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors, https://github.com/Wurst-Imperium/Wurst7
 * Licensed under the GNU General Public License, version 3: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.fluxus.util;

import net.fluxus.module.Mod;
import net.fluxus.setting.NumSetting;
import net.minecraft.client.Minecraft;

/** Attack speed slider: 0 waits for the weapon to recharge, like vanilla, anything else is attacks per second. */
public final class AttackTimer {

	private final NumSetting speed;
	private int timer;

	public AttackTimer(Mod owner) {
		speed = owner.add(new NumSetting("Speed (0 = auto)", 0.0D, 0.0D, 20.0D, 0.5D));
	}

	public void update() {
		if (timer > 0) {
			timer -= 50;
		}
	}

	public void reset() {
		timer = speed.get() <= 0.0D ? 0 : (int) (1000.0D / speed.get());
	}

	public boolean ready() {
		return speed.get() > 0.0D ? timer <= 0
				: Minecraft.getInstance().player.getAttackStrengthScale(0.0F) >= 1.0F;
	}

}
