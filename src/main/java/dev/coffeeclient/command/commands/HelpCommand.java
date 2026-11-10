package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.command.Commands;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.Collection;

public final class HelpCommand extends Command {
	public HelpCommand() {
		super("help", "Lists the commands, or shows how to use one");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.executes(context -> {
			for (Command command : Commands.all()) {
				Commands.reply(Component.literal(Commands.prefix() + command.name()).withColor(0xFFFFFF)
					.append(Component.literal("  " + command.description()).withColor(0xAAAAAA)));
			}
			return DONE;
		}).then(argument("command", StringArgumentType.word())
			.suggests(suggest(() -> Commands.all().stream().map(Command::name).toList()))
			.executes(context -> usage(context.getSource(), StringArgumentType.getString(context, "command"))));
	}

	private static int usage(ClientSuggestionProvider source, String word) throws CommandSyntaxException {
		Command command = Commands.byName(word);
		if (command == null) throw fail("No command named " + word);
		reply(command.description());
		String start = Commands.prefix() + command.name();
		CommandNode<ClientSuggestionProvider> node = Commands.dispatcher().getRoot().getChild(command.name());
		Collection<String> forms = Commands.dispatcher().getSmartUsage(node, source).values();
		if (node.getCommand() != null || forms.isEmpty()) Commands.reply(Component.literal(start).withColor(0xFFFFFF));
		for (String form : forms) Commands.reply(Component.literal(start + " " + form).withColor(0xFFFFFF));
		if (!command.aliases().isEmpty()) reply("Also: " + Commands.prefix() + String.join(", " + Commands.prefix(), command.aliases()));
		return DONE;
	}
}
