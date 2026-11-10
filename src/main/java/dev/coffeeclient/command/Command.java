package dev.coffeeclient.command;

import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.commands.SharedSuggestionProvider;

import java.util.List;
import java.util.function.Supplier;

/**
 * A chat command, typed after the command prefix. Subclasses describe their arguments in {@link #build};
 * to add one, write the class and list it in {@link Commands}.
 */
public abstract class Command {
	/** Brigadier's "command ran" result. */
	protected static final int DONE = 1;

	private final String name;
	private final List<String> aliases;
	private final String description;

	protected Command(String name, String description, String... aliases) {
		this.name = name;
		this.description = description;
		this.aliases = List.of(aliases);
	}

	public String name() {
		return name;
	}

	public List<String> aliases() {
		return aliases;
	}

	public String description() {
		return description;
	}

	/** Adds this command's arguments and actions under {@code root} (called once for the name and once per alias). */
	protected abstract void build(LiteralArgumentBuilder<ClientSuggestionProvider> root);

	protected static LiteralArgumentBuilder<ClientSuggestionProvider> literal(String name) {
		return LiteralArgumentBuilder.literal(name);
	}

	protected static <T> RequiredArgumentBuilder<ClientSuggestionProvider, T> argument(String name, ArgumentType<T> type) {
		return RequiredArgumentBuilder.argument(name, type);
	}

	/** Offers {@code names} while an argument is typed. */
	protected static SuggestionProvider<ClientSuggestionProvider> suggest(Supplier<? extends Iterable<String>> names) {
		return (context, builder) -> SharedSuggestionProvider.suggest(names.get(), builder);
	}

	/** A plain reply line in chat. */
	protected static void reply(String text) {
		Commands.reply(text);
	}

	/** Stops the command with {@code message} shown as its error. */
	protected static CommandSyntaxException fail(String message) {
		return new SimpleCommandExceptionType(new LiteralMessage(message)).create();
	}
}
