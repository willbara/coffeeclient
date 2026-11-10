package dev.coffeeclient.setting;

import com.google.gson.JsonPrimitive;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeybindModeTest {
	@Test
	void aPlainBindingHasNoMode() {
		KeybindSetting key = new KeybindSetting("Key", "", KeybindSetting.UNBOUND);
		assertNull(key.mode());
		assertFalse(key.hold());
	}

	@Test
	void aModuleBindingTogglesUnlessSetToHold() {
		KeybindSetting key = new KeybindSetting("Key", "", KeybindSetting.UNBOUND).withMode();
		assertFalse(key.hold());
		key.mode().set(KeybindSetting.Mode.HOLD);
		assertTrue(key.hold());
	}

	@Test
	void theModeSurvivesASaveAndLoad() {
		KeybindSetting saved = new KeybindSetting("Key", "", KeybindSetting.UNBOUND).withMode();
		saved.mode().set(KeybindSetting.Mode.HOLD);
		KeybindSetting loaded = new KeybindSetting("Key", "", KeybindSetting.UNBOUND).withMode();
		loaded.mode().fromJson(saved.mode().toJson());
		assertTrue(loaded.hold());
		assertEquals("Hold", loaded.mode().display());
	}

	@Test
	void anUnknownSavedModeFallsBackToToggle() {
		KeybindSetting key = new KeybindSetting("Key", "", KeybindSetting.UNBOUND).withMode();
		key.mode().set(KeybindSetting.Mode.HOLD);
		key.mode().fromJson(new JsonPrimitive("SOMETHING_ELSE"));
		assertFalse(key.hold());
	}
}
