package dev.coffeeclient.gui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.coffeeclient.module.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ClickGuiLayoutTest {
	@BeforeEach
	void empty() {
		ClickGuiLayout.clearAll();
	}

	@Test
	void aLayoutSurvivesASaveAndLoad() {
		ClickGuiLayout.put(640, Category.COMBAT, new ClickGuiLayout.Column(12, 30, true));
		ClickGuiLayout.put(640, Category.RENDER, new ClickGuiLayout.Column(200, 8, false));
		JsonObject saved = ClickGuiLayout.toJson();
		ClickGuiLayout.clearAll();
		ClickGuiLayout.fromJson(saved);
		assertEquals(new ClickGuiLayout.Column(12, 30, true), ClickGuiLayout.get(640, Category.COMBAT));
		assertEquals(new ClickGuiLayout.Column(200, 8, false), ClickGuiLayout.get(640, Category.RENDER));
		assertNull(ClickGuiLayout.get(640, Category.WORLD));
	}

	@Test
	void eachScreenWidthKeepsItsOwnLayout() {
		ClickGuiLayout.put(640, Category.COMBAT, new ClickGuiLayout.Column(12, 30, false));
		ClickGuiLayout.put(960, Category.COMBAT, new ClickGuiLayout.Column(400, 30, false));
		assertEquals(12, ClickGuiLayout.get(640, Category.COMBAT).x());
		assertEquals(400, ClickGuiLayout.get(960, Category.COMBAT).x());
		ClickGuiLayout.clear(640);
		assertNull(ClickGuiLayout.get(640, Category.COMBAT));
		assertNotNull(ClickGuiLayout.get(960, Category.COMBAT));
	}

	@Test
	void onlyTheLastFewWidthsAreKept() {
		for (int i = 0; i <= ClickGuiLayout.WIDTHS_KEPT; i++) {
			ClickGuiLayout.put(600 + i, Category.MISC, new ClickGuiLayout.Column(i, 0, false));
		}
		assertNull(ClickGuiLayout.get(600, Category.MISC));
		assertNotNull(ClickGuiLayout.get(601, Category.MISC));
		assertNotNull(ClickGuiLayout.get(600 + ClickGuiLayout.WIDTHS_KEPT, Category.MISC));
	}

	@Test
	void brokenEntriesAreSkipped() {
		ClickGuiLayout.fromJson(JsonParser.parseString("""
			{"640": {"COMBAT": [1, 2, 0], "GONE": [3, 4, 0], "MISC": [5], "WORLD": "x"}, "wide": {"COMBAT": [9, 9, 0]}, "800": 3}
			""").getAsJsonObject());
		assertEquals(new ClickGuiLayout.Column(1, 2, false), ClickGuiLayout.get(640, Category.COMBAT));
		assertNull(ClickGuiLayout.get(640, Category.MISC));
		assertNull(ClickGuiLayout.get(640, Category.WORLD));
		assertNull(ClickGuiLayout.get(800, Category.COMBAT));
	}
}
