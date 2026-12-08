package dev.ignnative.packsight.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

import dev.ignnative.packsight.PacksightClient;
import dev.ignnative.packsight.util.ChatUtil;
import dev.ignnative.packsight.util.ColorMode;

public final class PacksightConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("packsight.json");
	private static final String CONFIG_VERSION = PacksightClient.VERSION;

	private static PacksightConfig INSTANCE = new PacksightConfig();

	public String configVersion = CONFIG_VERSION;
	public boolean enabled = true;
	public int theme = 0;
	public boolean onlyOwnSlayer = true;
	public boolean announceTarget = false;
	public double possessDistance = 2.75;

	private PacksightConfig() {
	}

	public static PacksightConfig get() {
		return INSTANCE;
	}

	public ColorMode themeColor() {
		return ColorMode.byIndex(theme);
	}

	public void cycleTheme() {
		theme = (theme + 1) % ColorMode.VALUES.length;
		save();
	}

	public static void load() {
		if (!Files.exists(PATH)) {
			INSTANCE = new PacksightConfig();
			save();
			return;
		}

		try (Reader reader = Files.newBufferedReader(PATH)) {
			PacksightConfig loaded = GSON.fromJson(reader, PacksightConfig.class);
			if (loaded == null) {
				INSTANCE = new PacksightConfig();
				ChatUtil.msg("Settings could not be loaded; defaults restored.");
				save();
				return;
			}

			if (loaded.configVersion == null || !CONFIG_VERSION.equals(loaded.configVersion)) {
				loaded.configVersion = CONFIG_VERSION;
			}

			INSTANCE = loaded;
			save();
		} catch (Exception e) {
			PacksightClient.LOGGER.error("Failed to load packsight.json", e);
			INSTANCE = new PacksightConfig();
			ChatUtil.msg("Settings could not be loaded; defaults restored.");
			save();
		}
	}

	public static void save() {
		try {
			Files.createDirectories(PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(PATH)) {
				GSON.toJson(INSTANCE, writer);
			}
		} catch (IOException e) {
			PacksightClient.LOGGER.error("Failed to save packsight.json", e);
		}
	}
}
