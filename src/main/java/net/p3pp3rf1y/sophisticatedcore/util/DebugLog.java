package net.p3pp3rf1y.sophisticatedcore.util;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalTime;
import java.util.function.Supplier;

/**
 * Verbose debugging for Sophisticated mods. Off by default.
 * <p>
 * Enabled when any of these holds: the JVM property {@code -Dsophisticated.debug=true}, the {@code *.debug} marker resource that
 * the {@code -debug} jars ship (see {@link #enableIfFlag(String)}). Lines go to the game log (prefix {@code [SB-DEBUG]}) and to
 * {@code <game dir>/logs/sophisticated-debug.log}. Messages are built lazily so the disabled path costs one boolean read.
 */
public final class DebugLog {
	private static final String PREFIX = "[SB-DEBUG] ";
	private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("SophisticatedDebug");
	private static volatile boolean enabled = Boolean.getBoolean("sophisticated.debug") || hasFlag("sophisticatedcore");
	private static volatile Path file;

	private DebugLog() {
	}

	private static boolean hasFlag(String modId) {
		return DebugLog.class.getClassLoader().getResource(modId + ".debug") != null;
	}

	/** Called by an addon mod on init: turns debugging on when that mod's own {@code <modId>.debug} marker is in its jar. */
	public static void enableIfFlag(String modId) {
		if (hasFlag(modId)) {
			enabled = true;
			log("debug", () -> "debug mode enabled by " + modId + ".debug marker");
		}
	}

	public static boolean enabled() {
		return enabled;
	}

	public static void log(String category, Supplier<String> message) {
		if (!enabled) {
			return;
		}
		String line = LocalTime.now() + " [" + Thread.currentThread().getName() + "] " + category + ": " + message.get();
		LOGGER.info(PREFIX + line);
		write(line);
	}

	private static synchronized void write(String line) {
		try {
			if (file == null) {
				Path dir = FabricLoader.getInstance().getGameDir().resolve("logs");
				Files.createDirectories(dir);
				file = dir.resolve("sophisticated-debug.log");
			}
			Files.writeString(file, line + System.lineSeparator(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException | RuntimeException e) {
			// debug output must never break the game
		}
	}
}
