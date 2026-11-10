package dev.coffeeclient.config;

import com.google.gson.JsonObject;
import dev.coffeeclient.setting.BooleanSetting;
import dev.coffeeclient.setting.NumberSetting;
import dev.coffeeclient.setting.Setting;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigSettingsTest {
	private final NumberSetting range = new NumberSetting("Range", "", 4, 1, 6, 0.5);
	private final BooleanSetting rotate = new BooleanSetting("Rotate", "", false);
	private final List<Setting<?>> settings = List.of(range, rotate);

	private static JsonObject stored(double rangeValue) {
		JsonObject values = new JsonObject();
		values.addProperty("Range", rangeValue);
		JsonObject parent = new JsonObject();
		parent.add("settings", values);
		return parent;
	}

	@Test
	void launchLoadLeavesUnsavedSettingsAlone() {
		rotate.set(true);
		ConfigManager.readSettings(stored(5.5), "settings", settings, false);
		assertEquals(5.5, range.get());
		assertTrue(rotate.get());
	}

	@Test
	void profileLoadResetsSettingsTheProfileLacks() {
		rotate.set(true);
		ConfigManager.readSettings(stored(5.5), "settings", settings, true);
		assertEquals(5.5, range.get());
		assertFalse(rotate.get());
	}

	@Test
	void profileLoadResetsEverythingWhenTheSectionIsMissing() {
		range.set(2.0);
		rotate.set(true);
		ConfigManager.readSettings(new JsonObject(), "settings", settings, true);
		assertEquals(4.0, range.get());
		assertFalse(rotate.get());
	}

	@Test
	void aRenamedSettingLoadsTheValueSavedUnderItsOldName() {
		NumberSetting reach = new NumberSetting("Reach", "", 4, 1, 6, 0.5).aliases("Range");
		ConfigManager.readSettings(stored(5.5), "settings", List.<Setting<?>>of(reach), true);
		assertEquals(5.5, reach.get());
	}

	@Test
	void theCurrentNameWinsOverAnAlias() {
		NumberSetting reach = new NumberSetting("Reach", "", 4, 1, 6, 0.5).aliases("Range");
		JsonObject parent = stored(5.5);
		parent.getAsJsonObject("settings").addProperty("Reach", 2.5);
		ConfigManager.readSettings(parent, "settings", List.<Setting<?>>of(reach), false);
		assertEquals(2.5, reach.get());
	}

	@Test
	void sessionOnlySettingsAreNeverReset() {
		BooleanSetting live = new BooleanSetting("Live", "", false);
		live.transientValue();
		live.set(true);
		ConfigManager.readSettings(new JsonObject(), "settings", List.<Setting<?>>of(live), true);
		assertTrue(live.get());
	}
}
