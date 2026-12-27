package dev.coffeeclient.profile;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProfileManagerTest {
	@TempDir
	Path dir;

	@Test
	void notesSurviveASaveAndLoad() throws Exception {
		Path file = dir.resolve("profiles.json");
		Files.writeString(file, "{\"active\":\"Work\",\"profiles\":[{\"name\":\"Work\",\"config\":{},\"notes\":\"line one\\nline two\"}]}");
		ProfileManager first = new ProfileManager(file);
		first.load();
		assertEquals("line one\nline two", first.byName("Work").notes());

		first.setNotes(first.byName("Work"), "changed");
		first.flushPending();
		dev.coffeeclient.util.Async.flush(5000);
		ProfileManager second = new ProfileManager(file);
		second.load();
		assertEquals("changed", second.byName("Work").notes());
	}
	@Test
	void rapidChangesAndRenameSurviveShutdown() throws Exception {
		Path file = dir.resolve("profiles.json");
		Files.writeString(file, """
			{"active":"Two","profiles":[{"name":"One","config":{}},{"name":"Two","config":{}}]}
			""");
		ProfileManager first = new ProfileManager(file);
		first.load();
		Profile two = first.byName("Two");
		for (int i = 0; i < 100; i++) first.setServers(two, "server" + i);
		first.rename(two, "Renamed");
		assertEquals("Renamed", first.active());
		first.flushPending();
		dev.coffeeclient.util.Async.flush(5000);
		ProfileManager second = new ProfileManager(file);
		second.load();
		assertEquals("Renamed", second.active());
		assertEquals("server99", second.byName("Renamed").servers());
	}
}
