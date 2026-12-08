package dev.ignnative.packsight.util;

import java.util.Locale;
import java.util.regex.Pattern;

import net.minecraft.network.chat.Component;

public final class TextUtil {
	private static final Pattern FORMATTING = Pattern.compile("§.");

	private TextUtil() {
	}

	public static String plain(Component component) {
		if (component == null) {
			return "";
		}
		return strip(component.getString());
	}

	public static String strip(String input) {
		if (input == null || input.isEmpty()) {
			return "";
		}
		return FORMATTING.matcher(input).replaceAll("").trim();
	}

	public static String lower(String input) {
		return strip(input).toLowerCase(Locale.ROOT);
	}

	public static boolean containsIgnoreCase(String haystack, String needle) {
		return lower(haystack).contains(needle.toLowerCase(Locale.ROOT));
	}
}
