package dev.coffeeclient.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.coffeeclient.command.commands.BindCommand;
import dev.coffeeclient.command.commands.BindsCommand;
import dev.coffeeclient.command.commands.CodeCommand;
import dev.coffeeclient.command.commands.FriendCommand;
import dev.coffeeclient.command.commands.HelpCommand;
import dev.coffeeclient.command.commands.MacroCommand;
import dev.coffeeclient.command.commands.ModulesCommand;
import dev.coffeeclient.command.commands.PanicCommand;
import dev.coffeeclient.command.commands.ProfileCommand;
import dev.coffeeclient.command.commands.ResetCommand;
import dev.coffeeclient.command.commands.SayCommand;
import dev.coffeeclient.command.commands.SetCommand;
import dev.coffeeclient.command.commands.ToggleCommand;
import dev.coffeeclient.config.ClientOptions;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.util.ChatOut;
import dev.coffeeclient.util.ErrorGuard;
import dev.coffeeclient.util.History;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Owns every chat command. A chat line that starts with the command prefix is run here instead of being
 * sent; the dispatcher uses vanilla's command source type, so the chat box offers tab completion and
 * marks mistakes for these commands the same way it does for server commands.
 */
public final class Commands {
	private static final int ERROR = 0xFF5555;

	private static final List<Command> COMMANDS = List.of(
		new HelpCommand(), new ToggleCommand(), new BindCommand(), new BindsCommand(), new SetCommand(), new ResetCommand(),
		new ModulesCommand(), new FriendCommand(), new ProfileCommand(), new MacroCommand(), new CodeCommand(),
		new PanicCommand(), new SayCommand());
	private static final CommandDispatcher<ClientSuggestionProvider> DISPATCHER = new CommandDispatcher<>();
	/** Set while {@link #sendChat} sends a line that must go out as chat even though it starts with the prefix. */
	private static boolean passThrough;

	static {
		for (Command command : COMMANDS) {
			register(command, command.name());
			for (String alias : command.aliases()) register(command, alias);
		}
	}

	private Commands() {
	}

	private static void register(Command command, String word) {
		LiteralArgumentBuilder<ClientSuggestionProvider> root = LiteralArgumentBuilder.literal(word);
		command.build(root);
		DISPATCHER.register(root);
	}

	public static List<Command> all() {
		return COMMANDS;
	}

	public static CommandDispatcher<ClientSuggestionProvider> dispatcher() {
		return DISPATCHER;
	}

	public static @Nullable Command byName(String word) {
		for (Command c : COMMANDS) if (c.name().equalsIgnoreCase(word) || c.aliases().contains(word.toLowerCase(java.util.Locale.ROOT))) return c;
		return null;
	}

	/** The character commands start with (the "Command prefix" option). */
	public static String prefix() {
		ClientOptions options = CoffeeClient.options();
		return CommandText.prefix(options == null ? null : options.commandPrefix.get());
	}

	private static boolean enabled() {
		ClientOptions options = CoffeeClient.options();
		return options != null && options.commands.get();
	}

	/** True when {@code line} is one of ours: the chat box then completes it from {@link #dispatcher()}. */
	public static boolean owns(String line) {
		return !passThrough && CommandText.body(line, prefix(), enabled()) != null;
	}

	/**
	 * Hook on every outgoing chat line.
	 *
	 * @return true when the line was a command: it has run (or failed with a message) and must not be sent
	 */
	public static boolean handle(String line) {
		if (passThrough) return false;
		String body = CommandText.body(line, prefix(), enabled());
		if (body == null) return false;
		run(body);
		return true;
	}

	private static void run(String body) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return;
		if (body.isEmpty()) {
			reply("Type " + prefix() + "help for the list of commands");
			return;
		}
		String word = CommandText.firstWord(body);
		if (DISPATCHER.getRoot().getChild(word) == null) {
			error("Unknown command \"" + word + "\". Type " + prefix() + "help for the list, or " + prefix() + "say to send the text as chat");
			return;
		}
		try {
			DISPATCHER.execute(body, player.connection.getSuggestionsProvider());
		} catch (CommandSyntaxException e) {
			error(e.getMessage());
		} catch (RuntimeException e) {
			ErrorGuard.report("command:" + word, e);
			error("That command failed; see the log");
		}
	}

	/** Sends {@code text} to the server as ordinary chat, even when it starts with the command prefix. */
	public static void sendChat(String text) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return;
		boolean was = passThrough;
		passThrough = true;
		try {
			player.connection.sendChat(text);
		} finally {
			passThrough = was;
		}
	}

	// ---- output ----

	public static void reply(String text) {
		reply(Component.literal(text));
	}

	public static void reply(Component text) {
		ChatOut.line(text);
		History.add(History.Kind.MESSAGE, "Command", text.getString());
	}

	public static void error(String text) {
		reply(Component.literal(text).withColor(ERROR));
	}
}
