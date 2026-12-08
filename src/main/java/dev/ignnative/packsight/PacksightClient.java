package dev.ignnative.packsight;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

import dev.ignnative.packsight.command.PacksightCommands;
import dev.ignnative.packsight.config.PacksightConfig;
import dev.ignnative.packsight.tracker.PossessionTracker;
import dev.ignnative.packsight.util.ChatUtil;

public final class PacksightClient implements ClientModInitializer {
	public static final String MOD_ID = "packsight";
	public static final String VERSION = "1.0.0";
	public static final String DISCORD = "discord.gg/mvmrHSEybt";
	public static final Logger LOGGER = LoggerFactory.getLogger("Packsight");

	private static boolean welcomed;

	@Override
	public void onInitializeClient() {
		PacksightConfig.load();
		PacksightCommands.register();

		ClientTickEvents.END_CLIENT_TICK.register(client -> PossessionTracker.tick(client));

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			PossessionTracker.reset();
			if (welcomed) {
				return;
			}
			welcomed = true;
			client.execute(() -> ChatUtil.msg("Packsight loaded. Highlights the wolf Packmaster Soul possesses. /packsight"));
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> PossessionTracker.reset());

		LOGGER.info("Packsight {} loaded", VERSION);
	}
}
