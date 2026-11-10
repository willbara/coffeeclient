package dev.coffeeclient.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Timestamped copies of {@code config.json}, kept in a {@code backups} folder beside it. A copy is taken
 * at launch and before anything that replaces the whole configuration (a profile load, a reset, a
 * restore); only the newest {@link #KEEP} are kept. Free of Minecraft types so it can be tested.
 */
public final class ConfigBackups {
	public static final int KEEP = 5;
	private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS", Locale.ROOT);
	private static final DateTimeFormatter SHOWN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
	private static final Pattern NAME = Pattern.compile("config-(\\d{8}-\\d{6}-\\d{3})-([a-z]+)\\.json");

	/** Why a copy was taken. */
	public enum Reason {
		LAUNCH("at launch"),
		PROFILE("before a profile load"),
		RESET("before a reset"),
		RESTORE("before a restore");

		private final String label;

		Reason(String label) {
			this.label = label;
		}

		private String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public record Backup(Path file, LocalDateTime time, Reason reason) {
		/** "2026-11-09 18:30:12, at launch" */
		public String label() {
			return SHOWN.format(time) + ", " + reason.label;
		}
	}

	private ConfigBackups() {
	}

	public static Path directory(Path configFile) {
		return configFile.resolveSibling("backups");
	}

	/**
	 * Stores {@code content} as the newest backup and deletes the ones beyond {@link #KEEP}. Nothing is
	 * written when the newest backup already holds the same content.
	 *
	 * @return the new file, or null when it was skipped as a duplicate
	 */
	public static Path write(Path configFile, String content, Reason reason, LocalDateTime now) throws IOException {
		List<Backup> existing = list(configFile);
		if (!existing.isEmpty() && content.equals(Files.readString(existing.getFirst().file(), StandardCharsets.UTF_8))) return null;
		Path dir = directory(configFile);
		Files.createDirectories(dir);
		Path file = dir.resolve("config-" + STAMP.format(now) + "-" + reason.id() + ".json");
		Files.writeString(file, content, StandardCharsets.UTF_8);
		List<Backup> all = list(configFile);
		for (int i = KEEP; i < all.size(); i++) Files.deleteIfExists(all.get(i).file());
		return file;
	}

	/** Every backup of {@code configFile}, newest first. Files that are not ours are ignored. */
	public static List<Backup> list(Path configFile) {
		Path dir = directory(configFile);
		List<Backup> found = new ArrayList<>();
		if (!Files.isDirectory(dir)) return found;
		try (Stream<Path> files = Files.list(dir)) {
			files.forEach(file -> {
				Backup backup = parse(file);
				if (backup != null) found.add(backup);
			});
		} catch (IOException e) {
			return found;
		}
		found.sort(Comparator.comparing((Backup b) -> b.file().getFileName().toString()).reversed());
		return found;
	}

	private static Backup parse(Path file) {
		Matcher m = NAME.matcher(file.getFileName().toString());
		if (!m.matches() || !Files.isRegularFile(file)) return null;
		try {
			LocalDateTime time = LocalDateTime.parse(m.group(1), STAMP);
			for (Reason reason : Reason.values()) if (reason.id().equals(m.group(2))) return new Backup(file, time, reason);
		} catch (DateTimeParseException ignored) {
			// not one of ours
		}
		return null;
	}
}
