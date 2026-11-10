package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.coffeeclient.command.Args;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.module.Module;
import dev.coffeeclient.setting.Setting;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

import java.util.List;

public final class SetCommand extends Command {
	public SetCommand() {
		super("set", "Shows or changes a module setting");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.then(argument("module", Args.module())
			.executes(context -> {
				Module module = Args.module(context);
				List<String> keys = Args.settingKeys(module);
				reply(keys.isEmpty() ? module.name() + " has no settings" : module.name() + ": " + String.join(", ", keys));
				return DONE;
			})
			.then(argument("setting", StringArgumentType.word())
				.suggests((context, builder) -> suggest(() -> Args.settingKeys(Args.module(context))).getSuggestions(context, builder))
				.executes(context -> {
					Setting<?> setting = setting(context);
					reply(Args.module(context).name() + " " + setting.name() + " is " + setting.display() + ". " + setting.description());
					return DONE;
				})
				.then(argument("value", StringArgumentType.greedyString())
					.suggests((context, builder) -> suggest(() -> Args.valueHints(settingOrNull(context))).getSuggestions(context, builder))
					.executes(context -> {
						Setting<?> setting = setting(context);
						String problem = Args.apply(setting, StringArgumentType.getString(context, "value"));
						if (problem != null) throw fail(problem);
						reply(Args.module(context).name() + " " + setting.name() + " set to " + setting.display());
						return DONE;
					}))));
	}

	static Setting<?> setting(CommandContext<ClientSuggestionProvider> context) throws CommandSyntaxException {
		Module module = Args.module(context);
		String typed = StringArgumentType.getString(context, "setting");
		Setting<?> setting = Args.setting(module, typed);
		if (setting == null) throw fail(module.name() + " has no setting named " + typed);
		return setting;
	}

	/** The setting typed so far, or null when no setting has that name. */
	private static Setting<?> settingOrNull(CommandContext<ClientSuggestionProvider> context) {
		return Args.setting(Args.module(context), StringArgumentType.getString(context, "setting"));
	}
}
