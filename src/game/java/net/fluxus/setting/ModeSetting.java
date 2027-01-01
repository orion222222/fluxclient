package net.fluxus.setting;

public class ModeSetting extends Setting {

	public final String[] modes;
	private final int def;
	private int index;

	public ModeSetting(String name, String[] modes, int def) {
		super(name);
		this.modes = modes;
		this.def = def;
		this.index = def;
	}

	public ModeSetting describe(String d) {
		this.description = d;
		return this;
	}

	public void reset() {
		this.index = def;
	}

	public String get() {
		return modes[index];
	}

	public int getIndex() {
		return index;
	}

	public void set(int i) {
		if (i >= 0 && i < modes.length) {
			index = i;
		}
	}

	public boolean is(String mode) {
		return modes[index].equals(mode);
	}

	public void next() {
		index = (index + 1) % modes.length;
	}

	public void prev() {
		index = (index + modes.length - 1) % modes.length;
	}

	public boolean parse(String s) {
		String want = s.toLowerCase().replace(" ", "");
		for (int pass = 0; pass < 2; ++pass) {
			for (int i = 0; i < modes.length; ++i) {
				String have = modes[i].toLowerCase().replace(" ", "");
				if (pass == 0 ? have.equals(want) : !want.isEmpty() && have.startsWith(want)) {
					index = i;
					return true;
				}
			}
		}
		try {
			int i = Integer.parseInt(s);
			if (i < 0 || i >= modes.length) {
				return false;
			}
			index = i;
			return true;
		} catch (NumberFormatException e) {
			return false;
		}
	}

	public String display() {
		return modes[index];
	}

	public String serialize() {
		return Integer.toString(index);
	}

	public void deserialize(String s) {
		try {
			set(Integer.parseInt(s));
		} catch (NumberFormatException e) {
			// keep the default
		}
	}

}
