package dev.coffeeclient.setting;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Settings set from typed text, as the chat commands do. */
class SettingParseTest {
	private enum Plain {
		FIRST_ONE, SECOND_ONE
	}

	private static final List<String> BLOCKS = List.of("minecraft:stone", "minecraft:diamond_ore", "minecraft:deepslate_diamond_ore", "mod:ruby_ore");

	@Test
	void namesAreTypedInLowerCaseWithDashes() {
		assertEquals("replace-durability", Setting.key("Replace durability"));
		assertEquals("inventory+", Setting.key("Inventory+"));
		assertEquals("grim_2373", Setting.key("GRIM_2373"));
	}

	@Test
	void booleansTakeWordsAndToggle() {
		BooleanSetting rotate = new BooleanSetting("Rotate", "", false);
		assertNull(rotate.parse("on"));
		assertTrue(rotate.get());
		assertNull(rotate.parse("toggle"));
		assertFalse(rotate.get());
		assertNull(rotate.parse(" TRUE "));
		assertTrue(rotate.get());
		assertNotNull(rotate.parse("maybe"));
		assertTrue(rotate.get());
		assertEquals(List.of("true", "false", "toggle"), rotate.suggestions(""));
	}

	@Test
	void numbersAreClampedToTheSettingsRange() {
		NumberSetting range = new NumberSetting("Range", "", 4, 1, 6, 0.5);
		assertNull(range.parse("5.5"));
		assertEquals(5.5, range.get());
		assertNull(range.parse("99"));
		assertEquals(6.0, range.get());
		assertNotNull(range.parse("far"));
		assertNotNull(range.parse("NaN"));
		assertEquals(6.0, range.get());
	}

	@Test
	void enumsMatchTheirLabelOrTheirName() {
		EnumSetting<KeybindSetting.Mode> mode = new EnumSetting<>("Mode", "", KeybindSetting.Mode.TOGGLE);
		assertEquals(List.of("toggle", "hold"), mode.suggestions(""));
		assertNull(mode.parse("Hold"));
		assertEquals(KeybindSetting.Mode.HOLD, mode.get());
		assertNotNull(mode.parse("press"));
		assertEquals(KeybindSetting.Mode.HOLD, mode.get());

		EnumSetting<Plain> plain = new EnumSetting<>("Plain", "", Plain.FIRST_ONE);
		assertEquals(List.of("first-one", "second-one"), plain.suggestions(""));
		assertNull(plain.parse("second-one"));
		assertEquals(Plain.SECOND_ONE, plain.get());
		assertNull(plain.parse("FIRST_ONE"));
		assertEquals(Plain.FIRST_ONE, plain.get());
	}

	@Test
	void textIsStoredAsTyped() {
		StringSetting message = new StringSetting("Message", "", "", 32);
		assertNull(message.parse(" hello there "));
		assertEquals("hello there", message.get());
	}

	@Test
	void coloursKeepTheirOpacityUnlessOneIsGiven() {
		ColorSetting color = new ColorSetting("Color", "", 0x80112233);
		assertNull(color.parse("#FF8800"));
		assertEquals(0x80FF8800, color.argb());
		assertNull(color.parse("40aabbcc"));
		assertEquals(0x40AABBCC, color.argb());
		assertNotNull(color.parse("orange"));
		assertNotNull(color.parse("#FFF"));
		assertEquals(0x40AABBCC, color.argb());
		assertEquals(List.of("#40AABBCC"), color.suggestions(""));
	}

	@Test
	void idListsAddRemoveAndClear() {
		IdListSetting ores = new IdListSetting("Ores", "", List.of("minecraft:stone"), () -> BLOCKS, false);
		assertEquals(List.of("add", "remove", "clear"), ores.suggestions(""));
		assertEquals(List.of("minecraft:diamond_ore", "minecraft:deepslate_diamond_ore", "mod:ruby_ore"), ores.suggestions("add"));
		assertEquals(List.of("minecraft:stone"), ores.suggestions("remove"));

		assertNull(ores.parse("add diamond_ore"));
		assertNull(ores.parse("add mod:ruby_ore"));
		assertEquals(List.of("minecraft:stone", "minecraft:diamond_ore", "mod:ruby_ore"), ores.get());
		assertNotNull(ores.parse("add diamond_ore"));
		assertNotNull(ores.parse("add minecraft:unobtainium"));
		assertNotNull(ores.parse("diamond_ore"));

		assertNull(ores.parse("remove stone"));
		assertNotNull(ores.parse("remove stone"));
		assertEquals(List.of("minecraft:diamond_ore", "mod:ruby_ore"), ores.get());
		assertNull(ores.parse("clear"));
		assertTrue(ores.get().isEmpty());
	}

	@Test
	void aSingleChoiceListTakesTheIdItself() {
		IdListSetting sound = new IdListSetting("Sound", "", List.of("minecraft:stone"), () -> BLOCKS, true);
		assertEquals(BLOCKS, sound.suggestions(""));
		assertNull(sound.parse("ruby_ore"));
		assertEquals(List.of("mod:ruby_ore"), sound.get());
		assertNotNull(sound.parse("clear"));
		assertEquals(List.of("mod:ruby_ore"), sound.get());
	}

	@Test
	void textListsAddRemoveAndClear() {
		StringListSetting words = new StringListSetting("Words", "", List.of("one"), 32);
		assertNull(words.parse("add two words"));
		assertEquals(List.of("one", "two words"), words.get());
		assertNotNull(words.parse("add one"));
		assertNull(words.parse("remove one"));
		assertNotNull(words.parse("remove one"));
		assertEquals(List.of("two words"), words.suggestions("remove"));
		assertNull(words.parse("clear"));
		assertTrue(words.get().isEmpty());
	}

	@Test
	void otherSettingsAreLeftToTheGui() {
		KeybindSetting key = new KeybindSetting("Key", "", KeybindSetting.UNBOUND);
		assertFalse(key.typable());
		assertNotNull(key.parse("g"));
		assertEquals(KeybindSetting.UNBOUND, key.key());
	}
}
