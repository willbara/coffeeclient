package dev.coffeeclient.command;

import com.mojang.brigadier.ParseResults;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandsTest {
	@Test
	void everyCommandAndAliasIsRegisteredOnce() {
		Set<String> words = new HashSet<>();
		for (Command command : Commands.all()) {
			assertTrue(words.add(command.name()), "duplicate command word " + command.name());
			assertFalse(command.description().isBlank(), command.name() + " needs a description");
			assertNotNull(Commands.dispatcher().getRoot().getChild(command.name()), command.name());
			for (String alias : command.aliases()) {
				assertTrue(words.add(alias), "duplicate command word " + alias);
				assertNotNull(Commands.dispatcher().getRoot().getChild(alias), alias);
				assertEquals(command, Commands.byName(alias));
			}
		}
		assertEquals(words.size(), Commands.dispatcher().getRoot().getChildren().size());
	}

	@Test
	void sayTakesTheRestOfTheLine() {
		ParseResults<ClientSuggestionProvider> parse = Commands.dispatcher().parse("say ~hello there", null);
		assertFalse(parse.getReader().canRead());
		assertTrue(parse.getExceptions().isEmpty());
		assertNotNull(parse.getContext().getCommand());
	}

	@Test
	void fixedWordsWinOverAModuleName() {
		// "layout" and "bind" must not be read as the <module> of "reset <module>".
		assertNotNull(Commands.dispatcher().parse("reset layout hud", null).getContext().getLastChild().getCommand());
		assertNotNull(Commands.dispatcher().parse("reset layout clickgui", null).getContext().getLastChild().getCommand());
		assertNotNull(Commands.dispatcher().parse("open clickgui", null).getContext().getCommand());
		assertNull(Commands.dispatcher().parse("open", null).getContext().getCommand());
	}

	@Test
	void valuesCompleteWithOrWithoutTheirNamespace() {
		assertTrue(Args.completes("minecraft:diamond_ore", "dia"));
		assertTrue(Args.completes("minecraft:diamond_ore", "minecraft:d"));
		assertTrue(Args.completes("Toggle", "tog"));
		assertTrue(Args.completes("anything", ""));
		assertFalse(Args.completes("minecraft:stone", "dia"));
	}

	@Test
	void anUnknownWordIsNotACommand() {
		assertNull(Commands.dispatcher().getRoot().getChild("notacommand"));
		assertNull(Commands.byName("notacommand"));
	}

	@Test
	void aCommandThatNeedsMoreIsNotRunnableYet() {
		ParseResults<ClientSuggestionProvider> parse = Commands.dispatcher().parse("friend add", null);
		assertNull(parse.getContext().getCommand());
	}
}
