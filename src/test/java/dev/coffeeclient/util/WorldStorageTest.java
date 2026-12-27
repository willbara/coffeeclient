package dev.coffeeclient.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldStorageTest {
	@Test
	void localWorldNamesStayDistinctEvenWhenSanitizingWouldCollide() {
		assertNotEquals(WorldStorage.key("Save A"), WorldStorage.key("Save_A"));
		assertEquals(WorldStorage.key("Save A"), WorldStorage.key("Save A"));
	}
}
