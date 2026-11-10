package dev.coffeeclient.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ConfigBackupsTest {
	private static final LocalDateTime START = LocalDateTime.of(2026, 11, 9, 18, 30, 12);

	@TempDir
	Path dir;

	private Path config() {
		return dir.resolve("config.json");
	}

	@Test
	void newestComesFirstWithItsReason() throws Exception {
		ConfigBackups.write(config(), "{\"a\":1}", ConfigBackups.Reason.LAUNCH, START);
		ConfigBackups.write(config(), "{\"a\":2}", ConfigBackups.Reason.PROFILE, START.plusMinutes(1));
		List<ConfigBackups.Backup> list = ConfigBackups.list(config());
		assertEquals(2, list.size());
		assertEquals(ConfigBackups.Reason.PROFILE, list.get(0).reason());
		assertEquals("2026-11-09 18:31:12, before a profile load", list.get(0).label());
		assertEquals("{\"a\":1}", Files.readString(list.get(1).file()));
	}

	@Test
	void onlyTheNewestFewAreKept() throws Exception {
		for (int i = 0; i < ConfigBackups.KEEP + 3; i++) {
			assertNotNull(ConfigBackups.write(config(), "{\"n\":" + i + "}", ConfigBackups.Reason.LAUNCH, START.plusSeconds(i)));
		}
		List<ConfigBackups.Backup> list = ConfigBackups.list(config());
		assertEquals(ConfigBackups.KEEP, list.size());
		assertEquals("{\"n\":" + (ConfigBackups.KEEP + 2) + "}", Files.readString(list.get(0).file()));
		assertEquals("{\"n\":3}", Files.readString(list.get(ConfigBackups.KEEP - 1).file()));
	}

	@Test
	void anUnchangedConfigIsNotCopiedAgain() throws Exception {
		assertNotNull(ConfigBackups.write(config(), "{}", ConfigBackups.Reason.LAUNCH, START));
		assertNull(ConfigBackups.write(config(), "{}", ConfigBackups.Reason.LAUNCH, START.plusHours(1)));
		assertEquals(1, ConfigBackups.list(config()).size());
	}

	@Test
	void otherFilesInTheFolderAreLeftAlone() throws Exception {
		Path folder = ConfigBackups.directory(config());
		Files.createDirectories(folder);
		Path mine = folder.resolve("notes.txt");
		Files.writeString(mine, "keep me");
		for (int i = 0; i < ConfigBackups.KEEP + 2; i++) {
			ConfigBackups.write(config(), "{\"n\":" + i + "}", ConfigBackups.Reason.RESET, START.plusSeconds(i));
		}
		assertEquals("keep me", Files.readString(mine));
		assertEquals(ConfigBackups.KEEP, ConfigBackups.list(config()).size());
	}
}
