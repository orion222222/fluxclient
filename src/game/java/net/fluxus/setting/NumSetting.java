package net.fluxus.setting;

public class NumSetting extends Setting {

	public final double min;
	public final double max;
	public final double step;
	private final double def;
	private double value;

	public NumSetting(String name, double def, double min, double max, double step) {
		super(name);
		this.min = min;
		this.max = max;
		this.step = step;
		this.def = def;
		set(def);
	}

	public NumSetting describe(String d) {
		this.description = d;
		return this;
	}

	public void reset() {
		set(def);
	}

	public double get() {
		return value;
	}

	public float getF() {
		return (float) value;
	}

	public int getI() {
		return (int) Math.round(value);
	}

	public void set(double v) {
		if (Double.isNaN(v)) {
			v = def;
		}
		if (v < min) {
			v = min;
		}
		if (v > max) {
			v = max;
		}
		if (step > 0.0D) {
			v = min + (double) Math.round((v - min) / step) * step;
		}
		if (v < min) {
			v = min;
		}
		if (v > max) {
			v = max;
		}
		value = (double) Math.round(v * 10000.0D) / 10000.0D;
	}

	/** Sets the value from a 0..1 position along the slider. */
	public void setFraction(double t) {
		if (t < 0.0D) {
			t = 0.0D;
		}
		if (t > 1.0D) {
			t = 1.0D;
		}
		set(min + (max - min) * t);
	}

	public double fraction() {
		return max > min ? (value - min) / (max - min) : 0.0D;
	}

	public String display() {
		if (step >= 1.0D) {
			return Long.toString(Math.round(value));
		}
		return Double.toString((double) Math.round(value * 100.0D) / 100.0D);
	}

	public boolean parse(String s) {
		try {
			double v = Double.parseDouble(s);
			if (Double.isNaN(v)) {
				return false;
			}
			set(v);
			return true;
		} catch (NumberFormatException e) {
			return false;
		}
	}

	public String serialize() {
		return Double.toString(value);
	}

	public void deserialize(String s) {
		try {
			set(Double.parseDouble(s));
		} catch (NumberFormatException e) {
			// keep the default
		}
	}

}
