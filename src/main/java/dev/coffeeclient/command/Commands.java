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
import dev.coffeeclient.command.commands.OpenCommand;
import dev.coffeeclient.command.commands.OptionCommand;
import dev.coffeeclient.command.commands.PanicCommand;
import dev.coffeeclient.command.commands.ProfileCommand;
import dev.coffeeclient.command.commands.ResetCommand;
import dev.coffeeclient.command.commands.SayCommand;
import dev.coffeeclient.command.commands.SetCommand;
import dev.coffeeclient.command.commands.ToggleCommand;
import dev.coffeeclient.config.ClientOptions;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.core.EventBus;
import dev.coffeeclient.core.Events;
import dev.coffeeclient.util.ChatOut;
import dev.coffeeclient.util.ErrorGuard;
import dev.coffeeclient.util.History;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Owns every chat command. A chat line that starts with the command prefix is run here instead of being
 * sent; the dispatcher uses vanilla's command source type, so the chat box offers tab completion and
 * marks mistakes for these commands the same way it does for server commands.
 */
public final class Commands {
	private static final int ERROR = 0xFF5555;

	private static final List<Command> COMMANDS = List.of(
		new HelpCommand(), new ToggleCommand(), new BindCommand(), new BindsCommand(), new SetCommand(), new OptionCommand(),
		new ResetCommand(), new ModulesCommand(), new OpenCommand(), new FriendCommand(), new ProfileCommand(), new MacroCommand(),
		new CodeCommand(), new PanicCommand(), new SayCommand());
	private static final CommandDispatcher<ClientSuggestionProvider> DISPATCHER = new CommandDispatcher<>();
	/** Set while {@link #sendChat} sends a line that must go out as chat even though it starts with the prefix. */
	private static boolean passThrough;

	/** Work a command put off until the chat box that ran it has closed (opening a screen). */
	private static final List<Runnable> LATER = new ArrayList<>();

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

	/** Runs the work queued with {@link #later} at the end of each client tick. */
	public static void init(EventBus bus) {
		bus.subscribe(Events.Tick.class, tick -> {
			if (LATER.isEmpty()) return;
			List<Runnable> due = List.copyOf(LATER);
			LATER.clear();
			for (Runnable action : due) ErrorGuard.run("command:later", action);
		});
	}

	/** Runs {@code action} on the next tick: after the chat box that sent the command has closed itself. */
	public static void later(Runnable action) {
		LATER.add(action);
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

	/**
	 * A word in a reply that explains itself on hover and, when clicked, puts {@code command} in the chat
	 * box ready to finish or send.
	 *
	 * @param title the first tooltip line; {@code details} follow it in grey
	 */
	public static MutableComponent link(String text, int color, String title, String command, String... details) {
		MutableComponent tip = Component.literal(title).withColor(0xFFFFFF);
		for (String detail : details) if (detail != null && !detail.isEmpty()) tip.append(Component.literal("\n" + detail).withColor(0xAAAAAA));
		tip.append(Component.literal("\nClick to type " + command.trim()).withColor(0x777777));
		return Component.literal(text).withStyle(style -> style.withColor(color)
			.withHoverEvent(new HoverEvent.ShowText(tip))
			.withClickEvent(new ClickEvent.SuggestCommand(command)));
	}

	/** {@code parts} joined with grey commas. */
	public static MutableComponent join(MutableComponent line, List<? extends Component> parts) {
		for (int i = 0; i < parts.size(); i++) {
			if (i > 0) line.append(Component.literal(", ").withColor(0xAAAAAA));
			line.append(parts.get(i));
		}
		return line;
	}
}
