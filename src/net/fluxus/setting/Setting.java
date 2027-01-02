package net.fluxus.setting;

/**
 * Base class for every configurable option a FluxusXP module exposes.
 */
public abstract class Setting {

	public final String name;
	/** shown as a tooltip in the click gui; empty for none */
	public String description = "";

	protected Setting(String name) {
		this.name = name;
	}

	public Setting describe(String d) {
		this.description = d;
		return this;
	}

	public abstract String serialize();

	public abstract void deserialize(String value);

	/** value typed by a person: on/off, a number or a mode name; false if it makes no sense */
	public abstract boolean parse(String text);

	/** the value as shown to a person */
	public abstract String display();

	/** restore the value this setting was created with */
	public abstract void reset();

}
