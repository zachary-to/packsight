package dev.ignnative.packsight.util;

import net.minecraft.ChatFormatting;

public enum ColorMode {
	RED("Red", ChatFormatting.RED, 0xFFFF5555),
	GOLD("Gold", ChatFormatting.GOLD, 0xFFFFAA00),
	YELLOW("Yellow", ChatFormatting.YELLOW, 0xFFFFFF55),
	GREEN("Green", ChatFormatting.GREEN, 0xFF55FF55),
	AQUA("Aqua", ChatFormatting.AQUA, 0xFF55FFFF),
	BLUE("Blue", ChatFormatting.BLUE, 0xFF5555FF),
	LIGHT_PURPLE("Light Purple", ChatFormatting.LIGHT_PURPLE, 0xFFFF55FF),
	WHITE("White", ChatFormatting.WHITE, 0xFFFFFFFF),
	ORANGE("Orange", ChatFormatting.GOLD, 0xFFFF8800);

	public static final ColorMode[] VALUES = values();

	public final String title;
	public final ChatFormatting formatting;
	public final int argb;

	ColorMode(String title, ChatFormatting formatting, int argb) {
		this.title = title;
		this.formatting = formatting;
		this.argb = argb;
	}

	public static ColorMode byIndex(int index) {
		if (index < 0 || index >= VALUES.length) {
			return RED;
		}
		return VALUES[index];
	}

	public int rgb() {
		return argb & 0xFFFFFF;
	}
}
