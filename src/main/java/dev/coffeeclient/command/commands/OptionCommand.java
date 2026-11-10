package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.coffeeclient.command.Args;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.command.Commands;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.setting.Setting;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

import java.util.List;

/** The client-wide "Mod options" of the Settings screen, by command. */
public final class OptionCommand extends Command {
	public OptionCommand() {
		super("option", "Shows or changes a client-wide option (Settings, Mod options)");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.executes(context -> {
			SetCommand.list("Options", options(), Commands.prefix() + "option ");
			return DONE;
		}).then(argument("option", StringArgumentType.word())
			.suggests(suggest(() -> Args.keys(options())))
			.executes(context -> {
				Setting<?> option = option(context);
				reply(option.name() + " is " + option.display() + ". " + option.description());
				return DONE;
			})
			.then(argument("value", StringArgumentType.greedyString())
				.suggests((context, builder) -> Args.suggestValue(Args.setting(options(), StringArgumentType.getString(context, "option")), builder))
				.executes(context -> {
					Setting<?> option = option(context);
					String problem = option.parse(StringArgumentType.getString(context, "value"));
					if (problem != null) throw fail(problem);
					reply(option.name() + " set to " + option.display());
					return DONE;
				})));
	}

	private static List<Setting<?>> options() {
		return CoffeeClient.options().all();
	}

	private static Setting<?> option(CommandContext<ClientSuggestionProvider> context) throws CommandSyntaxException {
		String typed = StringArgumentType.getString(context, "option");
		Setting<?> option = Args.setting(options(), typed);
		if (option == null) throw fail("No option named " + typed);
		return option;
	}
}
