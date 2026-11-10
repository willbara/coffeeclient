package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.command.Commands;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public final class HelpCommand extends Command {
	public HelpCommand() {
		super("help", "Lists the commands, or shows how to use one");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.executes(context -> {
			for (Command command : Commands.all()) {
				List<String> forms = forms(command, context.getSource());
				Commands.reply(Commands.link(Commands.prefix() + command.name(), 0xFFFFFF, Commands.prefix() + command.name(),
						Commands.prefix() + command.name() + " ", forms.toArray(String[]::new))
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
		for (String form : forms(command, source)) {
			Commands.reply(Commands.link(form, 0xFFFFFF, form, Commands.prefix() + command.name() + " "));
		}
		if (!command.aliases().isEmpty()) reply("Also: " + Commands.prefix() + String.join(", " + Commands.prefix(), command.aliases()));
		return DONE;
	}

	/** Every way to write {@code command}, as full lines ("~toggle <module> [on|off]"). */
	private static List<String> forms(Command command, ClientSuggestionProvider source) {
		String start = Commands.prefix() + command.name();
		CommandNode<ClientSuggestionProvider> node = Commands.dispatcher().getRoot().getChild(command.name());
		List<String> forms = new ArrayList<>();
		if (node.getCommand() != null) forms.add(start);
		for (String form : Commands.dispatcher().getSmartUsage(node, source).values()) forms.add(start + " " + form);
		if (forms.isEmpty()) forms.add(start);
		return forms;
	}
}
