package dev.coffeeclient.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CommandTextTest {
	@Test
	void aLineWithThePrefixIsACommand() {
		assertEquals("toggle Sprint", CommandText.body("~toggle Sprint", "~", true));
		assertEquals("toggle Sprint", CommandText.body("~  toggle Sprint ", "~", true));
	}

	@Test
	void ordinaryChatAndServerCommandsAreLeftAlone() {
		assertNull(CommandText.body("hello ~there", "~", true));
		assertNull(CommandText.body("/tp ~ ~1 ~", "~", true));
		assertNull(CommandText.body(" ~toggle Sprint", "~", true));
	}

	@Test
	void anythingThatStartsWithThePrefixIsHeldBackEvenWhenItIsNotACommand() {
		// These would be public chat if they were passed on, so they count as (unknown) commands.
		assertEquals("", CommandText.body("~", "~", true));
		assertEquals("notacommand", CommandText.body("~notacommand", "~", true));
		assertEquals("~strike~~", CommandText.body("~~strike~~", "~", true));
		assertEquals("5 minutes", CommandText.body("~5 minutes", "~", true));
	}

	@Test
	void withCommandsSwitchedOffEveryLineIsChat() {
		assertNull(CommandText.body("~toggle Sprint", "~", false));
	}

	@Test
	void anotherPrefixCanBeChosen() {
		assertEquals("help", CommandText.body(".help", ".", true));
		assertNull(CommandText.body("~help", ".", true));
	}

	@Test
	void aBadStoredPrefixFallsBackToTheDefault() {
		assertEquals("~", CommandText.prefix(null));
		assertEquals("~", CommandText.prefix(""));
		assertEquals("~", CommandText.prefix(" "));
		assertEquals("~", CommandText.prefix("/"));
		assertEquals("~", CommandText.prefix("ab"));
		assertEquals(".", CommandText.prefix("."));
	}

	@Test
	void namesAreTypedInLowerCaseWithDashes() {
		assertEquals("replace-durability", CommandText.key("Replace durability"));
		assertEquals("inventory+", CommandText.key("Inventory+"));
		assertEquals("hits-per-second-max", CommandText.key(" Hits per second (max) "));
		assertEquals("grim_2373", CommandText.key("GRIM_2373"));
	}

	@Test
	void theFirstWordNamesTheCommand() {
		assertEquals("toggle", CommandText.firstWord("toggle Sprint on"));
		assertEquals("help", CommandText.firstWord("help"));
	}
}
