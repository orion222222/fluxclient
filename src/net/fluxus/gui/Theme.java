package net.fluxus.gui;

/** Strictly black and white: white marks what is active, grey is only used for secondary text and borders. */
public final class Theme {

	private Theme() {
	}

	public static final int BLACK = 0xFF000000;
	public static final int WHITE = 0xFFFFFFFF;

	/** scrim drawn behind the click gui */
	public static final int DIM = 0xA0000000;
	public static final int PANEL = 0xFF000000;
	public static final int HOVER = 0xFF2E2E2E;
	/** a module row that is off */
	public static final int ROW = 0xFF161616;
	/** hovering something white */
	public static final int WHITE_HOVER = 0xFFD0D0D0;
	public static final int LINE = 0xFF3A3A3A;
	public static final int TEXT = 0xFFFFFFFF;
	public static final int TEXT_DIM = 0xFF9A9A9A;
	public static final int ACCENT = 0xFFFFFFFF;
	public static final int HUD_BG = 0xB0000000;

	// vanilla widgets and the title screen
	public static final int BUTTON = 0xFF000000;
	public static final int BUTTON_HOVER = 0xFFFFFFFF;
	public static final int BUTTON_OFF = 0xFF000000;
	public static final int BUTTON_EDGE = 0xFF8C8C8C;
	public static final int BUTTON_EDGE_OFF = 0xFF2E2E2E;
	public static final int BUTTON_TEXT = 0xFFFFFFFF;
	public static final int BUTTON_TEXT_OFF = 0xFF666666;
	public static final int BUTTON_TEXT_HOVER = 0xFF000000;
	/** visible on a black and on a white button */
	public static final int SLIDER = 0xFF7C7C7C;

}
