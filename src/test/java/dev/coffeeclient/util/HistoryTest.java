package dev.coffeeclient.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HistoryTest {
	@Test
	void newestFirstAndCapped() {
		for (int i = 0; i < 2100; i++) History.add(History.Kind.MESSAGE, "Mod", "line " + i);
		List<History.Entry> lines = History.newestFirst();
		assertEquals(2000, lines.size());
		assertEquals("line 2099", lines.get(0).text());
		assertEquals("line 100", lines.get(lines.size() - 1).text());
	}

	@Test
	void errorLineKeepsKeyAndTrace() {
		History.error("tick:Mod", "Mod", "tick", new IllegalStateException("boom\nsecond line"));
		History.Entry e = History.newestFirst().get(0);
		assertEquals(History.Kind.ERROR, e.kind());
		assertEquals("tick:Mod", e.key());
		assertEquals("failed in tick: IllegalStateException: boom", e.text());
		assertNotNull(e.detail());
		assertTrue(e.detail().startsWith("java.lang.IllegalStateException: boom"));
		assertTrue(e.detail().contains("HistoryTest"));
	}
}
