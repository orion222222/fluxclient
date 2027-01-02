package net.fluxus.module;

import java.util.ArrayList;
import java.util.List;

import net.fluxus.setting.Setting;
import net.minecraft.client.Minecraft;

/**
 * Base class for every FluxusXP feature. All callbacks are dispatched through the
 * run* wrappers so a faulty module disables itself instead of crashing the game.
 */
public abstract class Mod {

	public final String name;
	public final String description;
	public final Category category;
	public final List<Setting> settings = new ArrayList<Setting>();
	protected final Minecraft mc = Minecraft.getInstance();

	/** hidden modules are left out of the on-screen module list */
	public boolean hidden;
	/** stays on when everything is switched off at once */
	public boolean keep;
	/** modules that should not switch themselves back on after a restart */
	public boolean sessionOnly;

	private boolean enabled;
	private int key;
	/** switched on while no world was loaded, onEnable is still to come */
	private boolean pending;

	protected Mod(String name, String description, Category category) {
		this.name = name;
		this.description = description;
		this.category = category;
	}

	public final <T extends Setting> T add(T setting) {
		settings.add(setting);
		return setting;
	}

	public final boolean isEnabled() {
		return enabled;
	}

	public final void setEnabled(boolean value) {
		if (value == enabled) {
			return;
		}
		enabled = value;
		if (!net.fluxus.FluxusClient.isLoading()) {
			net.fluxus.FluxusClient.log(name + (value ? " enabled" : " disabled"));
		}
		try {
			if (value) {
				pending = mc.player == null || mc.level == null;
				if (!pending) {
					onEnable();
				}
			} else if (pending) {
				pending = false;
			} else {
				onDisable();
			}
		} catch (Throwable t) {
			fail(t);
		}
	}

	public final void toggle() {
		setEnabled(!enabled);
	}

	/** restore every setting and the keybind to their defaults */
	public final void resetSettings() {
		for (int i = 0; i < settings.size(); ++i) {
			settings.get(i).reset();
			onSettingChanged(settings.get(i));
		}
		setKey(0);
	}

	public final int getKey() {
		return key;
	}

	public final void setKey(int key) {
		this.key = key;
	}

	public void onEnable() {
	}

	public void onDisable() {
	}

	/** you are a new player entity: another world or server, or a respawn. Forget positions and slots here */
	public void onNewPlayer() {
	}

	/** client tick, only called while a world is loaded */
	public void onTick() {
	}

	/** called right before the local player updates */
	public void onPreUpdate() {
	}

	/** around the movement packet, the server sees a faked rotation between the two */
	public void onPreMotion() {
	}

	public void onPostMotion() {
	}

	/** right before the local player hits an entity */
	public void onAttack(net.minecraft.world.entity.Entity target) {
	}

	public void onRender2D(int width, int height) {
	}

	public void onRender3D(float partialTicks) {
	}

	public void onSettingChanged(Setting setting) {
	}

	/** extra text shown next to the name in the module list */
	public String getSuffix() {
		return null;
	}

	public final void runNewPlayer() {
		if (pending) {
			return;
		}
		try {
			onNewPlayer();
		} catch (Throwable t) {
			fail(t);
		}
	}

	public final void runTick() {
		try {
			if (pending) {
				pending = false;
				onEnable();
				if (!enabled) {
					return;
				}
			}
			onTick();
		} catch (Throwable t) {
			fail(t);
		}
	}

	public final void runPreUpdate() {
		try {
			if (pending) {
				pending = false;
				onEnable();
				if (!enabled) {
					return;
				}
			}
			onPreUpdate();
		} catch (Throwable t) {
			fail(t);
		}
	}

	public final void runPreMotion() {
		if (pending) {
			return;
		}
		try {
			onPreMotion();
		} catch (Throwable t) {
			fail(t);
		}
	}

	public final void runPostMotion() {
		if (pending) {
			return;
		}
		try {
			onPostMotion();
		} catch (Throwable t) {
			fail(t);
		}
	}

	public final void runAttack(net.minecraft.world.entity.Entity target) {
		if (pending) {
			return;
		}
		try {
			onAttack(target);
		} catch (Throwable t) {
			fail(t);
		}
	}

	public final void runRender2D(int width, int height) {
		if (pending) {
			return;
		}
		try {
			onRender2D(width, height);
		} catch (Throwable t) {
			fail(t);
		}
	}

	public final void runRender3D(float partialTicks) {
		if (pending) {
			return;
		}
		try {
			onRender3D(partialTicks);
		} catch (Throwable t) {
			fail(t);
		}
	}

	private void fail(Throwable t) {
		// the game wraps drawing errors in a crash report, the reason is inside
		for (int i = 0; i < 8 && t.getCause() != null && t.getCause() != t; ++i) {
			t = t.getCause();
		}
		System.err.println("[FluxusXP] " + name + " hit an error and was disabled: " + t);
		net.fluxus.FluxusClient.log(name + " FAILED: " + t);
		net.fluxus.util.SelfTest.failed(name + ": " + t);
		boolean was = enabled;
		enabled = false;
		if (was) {
			try {
				onDisable();
			} catch (Throwable ignored) {
				// nothing else to do
			}
		}
	}

}
