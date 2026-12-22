package com.example.cursedshenanigans;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;

/** Saves each player's level and experience in the game's config folder so they survive restarts. */
final class Progress {
	private static final Properties DATA = new Properties();
	private static boolean fileRead = false;

	private Progress() {
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("cursedshenanigans-progress.properties");
	}

	private static void ensureRead() {
		if (fileRead) {
			return;
		}
		fileRead = true;
		Path path = file();
		if (Files.exists(path)) {
			try (InputStream in = Files.newInputStream(path)) {
				DATA.load(in);
			} catch (IOException e) {
				CursedShenanigans.LOGGER.warn("Could not read progress file", e);
			}
		}
	}

	static void apply(UUID id, KitState s) {
		ensureRead();
		try {
			s.level = Math.max(1, Math.min(Balance.MAX_LEVEL, Integer.parseInt(DATA.getProperty(id + ".level", "1"))));
			s.xp = Math.max(0, Integer.parseInt(DATA.getProperty(id + ".xp", "0")));
		} catch (NumberFormatException e) {
			s.level = 1;
			s.xp = 0;
		}
		s.ce = Balance.maxCe(s.level);
		s.loaded = true;
	}

	static void store(UUID id, KitState s) {
		ensureRead();
		DATA.setProperty(id + ".level", Integer.toString(s.level));
		DATA.setProperty(id + ".xp", Integer.toString(s.xp));
	}

	static void flush() {
		if (!fileRead) {
			return;
		}
		try (OutputStream out = Files.newOutputStream(file())) {
			DATA.store(out, "Jujutsu Kaisen mod: player levels");
		} catch (IOException e) {
			CursedShenanigans.LOGGER.warn("Could not save progress file", e);
		}
	}
}
