package net.fluxus.setting;

public class BoolSetting extends Setting {

	private final boolean def;
	private boolean value;

	public BoolSetting(String name, boolean def) {
		super(name);
		this.def = def;
		this.value = def;
	}

	public BoolSetting describe(String d) {
		this.description = d;
		return this;
	}

	public void reset() {
		this.value = def;
	}

	public boolean get() {
		return value;
	}

	public void set(boolean value) {
		this.value = value;
	}

	public void toggle() {
		this.value = !this.value;
	}

	public String serialize() {
		return value ? "1" : "0";
	}

	public boolean parse(String s) {
		if (s.equals("1") || s.equalsIgnoreCase("on") || s.equalsIgnoreCase("true") || s.equalsIgnoreCase("yes")) {
			value = true;
		} else if (s.equals("0") || s.equalsIgnoreCase("off") || s.equalsIgnoreCase("false")
				|| s.equalsIgnoreCase("no")) {
			value = false;
		} else {
			return false;
		}
		return true;
	}

	public String display() {
		return value ? "on" : "off";
	}

	public void deserialize(String s) {
		value = "1".equals(s);
	}

}
