package dev.ignnative.packsight.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import dev.ignnative.packsight.PacksightClient;
import dev.ignnative.packsight.config.PacksightConfig;
import dev.ignnative.packsight.tracker.PossessionTracker;
import dev.ignnative.packsight.util.ChatUtil;
import dev.ignnative.packsight.util.ColorMode;

public final class PacksightCommands {
	private PacksightCommands() {
	}

	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> {
			LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommands.literal("packsight")
					.executes(ctx -> {
						showHelp();
						return 1;
					});

			root.then(ClientCommands.literal("help").executes(ctx -> {
				showHelp();
				return 1;
			}));

			root.then(ClientCommands.literal("discord").executes(ctx -> {
				ChatUtil.msg(" " + PacksightClient.DISCORD);
				return 1;
			}));

			root.then(ClientCommands.literal("settings").executes(ctx -> {
				showSettings();
				return 1;
			}));

			root.then(ClientCommands.literal("status").executes(ctx -> {
				Integer id = PossessionTracker.highlightedId();
				if (id == null) {
					ChatUtil.msg("No possessed wolf highlighted right now.");
				} else {
					ChatUtil.msg("Highlighting entity id " + id + ".");
				}
				return 1;
			}));

			root.then(ClientCommands.literal("toggle")
					.then(ClientCommands.argument("key", StringArgumentType.word())
							.executes(ctx -> {
								toggle(StringArgumentType.getString(ctx, "key"));
								return 1;
							})));

			root.then(ClientCommands.literal("color")
					.then(ClientCommands.argument("key", StringArgumentType.word())
							.executes(ctx -> {
								cycleColor(StringArgumentType.getString(ctx, "key"));
								return 1;
							})));

			dispatcher.register(root);
		});
	}

	private static void showHelp() {
		ChatUtil.send(ChatUtil.separator());
		ChatUtil.msg("Version " + PacksightClient.VERSION);
		ChatUtil.msg("/packsight help - Shows this message.");
		ChatUtil.msg("/packsight settings - Opens settings.");
		ChatUtil.msg("/packsight status - Shows current highlight target.");
		ChatUtil.msg("/packsight discord - Discord invite.");
		ChatUtil.send(ChatUtil.separator());
	}

	private static void showSettings() {
		Minecraft client = Minecraft.getInstance();
		ChatComponent chat = client.gui.hud.getChat();
		chat.clearMessages(false);

		ChatUtil.send(Component.empty());
		ChatUtil.send(ChatUtil.separator());
		ChatUtil.send(Component.empty());

		PacksightConfig config = PacksightConfig.get();
		sendToggle("Enabled", config.enabled, "Master toggle.");
		sendColor("Theme", config.themeColor(), "Outline color for the possessed wolf.");
		sendToggle("OnlyOwnSlayer", config.onlyOwnSlayer, "Only highlight during your own slayer fight.");
		sendToggle("AnnounceTarget", config.announceTarget, "Chat message when possession target changes.");

		ChatUtil.send(Component.empty());
		ChatUtil.send(ChatUtil.separator());
		ChatUtil.send(Component.empty());
	}

	private static void sendToggle(String key, boolean value, String description) {
		MutableComponent line = ChatUtil.prefix()
				.append(Component.literal(key + ": ").withStyle(ChatFormatting.GRAY))
				.append(Component.literal(value ? "Enabled" : "Disabled")
						.withStyle(value ? ChatFormatting.GREEN : ChatFormatting.RED))
				.append(Component.literal(".").withStyle(ChatFormatting.GRAY));

		line.withStyle(style -> style
				.withClickEvent(new ClickEvent.RunCommand("/packsight toggle " + key))
				.withHoverEvent(new HoverEvent.ShowText(Component.literal(description))));

		ChatUtil.send(line);
	}

	private static void sendColor(String key, ColorMode color, String description) {
		MutableComponent line = ChatUtil.prefix()
				.append(Component.literal(key + ": ").withStyle(ChatFormatting.GRAY))
				.append(Component.literal(color.title).withStyle(color.formatting));

		line.withStyle(style -> style
				.withClickEvent(new ClickEvent.RunCommand("/packsight color " + key))
				.withHoverEvent(new HoverEvent.ShowText(Component.literal(description))));

		ChatUtil.send(line);
	}

	private static void toggle(String key) {
		PacksightConfig config = PacksightConfig.get();
		switch (key.toLowerCase()) {
			case "enabled" -> config.enabled = !config.enabled;
			case "onlyownslayer" -> config.onlyOwnSlayer = !config.onlyOwnSlayer;
			case "announcetarget" -> config.announceTarget = !config.announceTarget;
			default -> {
				ChatUtil.msg("Unknown setting. Use /packsight settings.");
				return;
			}
		}
		PacksightConfig.save();
		showSettings();
	}

	private static void cycleColor(String key) {
		PacksightConfig config = PacksightConfig.get();
		if (!"theme".equalsIgnoreCase(key)) {
			ChatUtil.msg("Unknown color key. Use /packsight settings.");
			return;
		}
		config.cycleTheme();
		showSettings();
	}
}
