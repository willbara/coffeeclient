package dev.coffeeclient.command;

import dev.coffeeclient.setting.BooleanSetting;
import dev.coffeeclient.setting.EnumSetting;
import dev.coffeeclient.setting.KeybindSetting;
import dev.coffeeclient.setting.NumberSetting;
import dev.coffeeclient.setting.StringSetting;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArgsApplyTest {
	private enum Plain {
		FIRST_ONE, SECOND_ONE
	}

	@Test
	void booleansTakeWordsAndToggle() {
		BooleanSetting rotate = new BooleanSetting("Rotate", "", false);
		assertNull(Args.apply(rotate, "on"));
		assertTrue(rotate.get());
		assertNull(Args.apply(rotate, "toggle"));
		assertFalse(rotate.get());
		assertNull(Args.apply(rotate, " TRUE "));
		assertTrue(rotate.get());
		assertNotNull(Args.apply(rotate, "maybe"));
		assertTrue(rotate.get());
	}

	@Test
	void numbersAreClampedToTheSettingsRange() {
		NumberSetting range = new NumberSetting("Range", "", 4, 1, 6, 0.5);
		assertNull(Args.apply(range, "5.5"));
		assertEquals(5.5, range.get());
		assertNull(Args.apply(range, "99"));
		assertEquals(6.0, range.get());
		assertNotNull(Args.apply(range, "far"));
		assertNotNull(Args.apply(range, "NaN"));
		assertEquals(6.0, range.get());
	}

	@Test
	void enumsMatchTheirLabelOrTheirName() {
		EnumSetting<KeybindSetting.Mode> mode = new EnumSetting<>("Mode", "", KeybindSetting.Mode.TOGGLE);
		assertEquals(List.of("toggle", "hold"), Args.valueHints(mode));
		assertNull(Args.apply(mode, "Hold"));
		assertEquals(KeybindSetting.Mode.HOLD, mode.get());
		assertNotNull(Args.apply(mode, "press"));
		assertEquals(KeybindSetting.Mode.HOLD, mode.get());

		EnumSetting<Plain> plain = new EnumSetting<>("Plain", "", Plain.FIRST_ONE);
		assertEquals(List.of("first-one", "second-one"), Args.valueHints(plain));
		assertNull(Args.apply(plain, "second-one"));
		assertEquals(Plain.SECOND_ONE, plain.get());
		assertNull(Args.apply(plain, "FIRST_ONE"));
		assertEquals(Plain.FIRST_ONE, plain.get());
	}

	@Test
	void textIsStoredAsTyped() {
		StringSetting message = new StringSetting("Message", "", "", 32);
		assertNull(Args.apply(message, " hello there "));
		assertEquals("hello there", message.get());
	}

	@Test
	void otherSettingsAreLeftToTheGui() {
		KeybindSetting key = new KeybindSetting("Key", "", KeybindSetting.UNBOUND);
		assertFalse(Args.typable(key));
		assertNotNull(Args.apply(key, "g"));
		assertEquals(KeybindSetting.UNBOUND, key.key());
	}
}
