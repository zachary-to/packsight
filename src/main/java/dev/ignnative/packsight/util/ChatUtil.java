package dev.ignnative.packsight.util;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import dev.ignnative.packsight.config.PacksightConfig;

public final class ChatUtil {
	private ChatUtil() {
	}

	public static MutableComponent prefix() {
		return Component.literal("« ")
				.withStyle(net.minecraft.ChatFormatting.DARK_GRAY)
				.append(Component.literal("PACKSIGHT").withStyle(style -> style
						.withColor(PacksightConfig.get().themeColor().formatting)
						.withBold(true)))
				.append(Component.literal(" » ").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
	}

	public static void msg(String message) {
		send(prefix().append(Component.literal(message).withStyle(net.minecraft.ChatFormatting.GRAY)));
	}

	public static void send(Component component) {
		Minecraft client = Minecraft.getInstance();
		if (client.player != null) {
			client.player.sendSystemMessage(component);
		}
	}

	public static Component separator() {
		String title = " PACKSIGHT ";
		int dashes = 11;
		MutableComponent left = Component.literal("-".repeat(dashes)).withStyle(net.minecraft.ChatFormatting.DARK_GRAY);
		MutableComponent mid = Component.literal(title).withStyle(style -> style
				.withColor(PacksightConfig.get().themeColor().formatting)
				.withBold(true));
		MutableComponent right = Component.literal("-".repeat(dashes)).withStyle(net.minecraft.ChatFormatting.DARK_GRAY);
		return left.copy().append(mid).append(right);
	}
}
