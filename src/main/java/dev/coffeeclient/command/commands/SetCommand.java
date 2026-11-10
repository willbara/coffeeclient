package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.coffeeclient.command.Args;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.command.CommandText;
import dev.coffeeclient.command.Commands;
import dev.coffeeclient.module.Module;
import dev.coffeeclient.setting.Setting;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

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
				list(module.name(), Args.settings(module), Commands.prefix() + "set " + module.name() + " ");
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
					.suggests((context, builder) -> Args.suggestValue(
						Args.setting(Args.module(context), StringArgumentType.getString(context, "setting")), builder))
					.executes(context -> {
						Setting<?> setting = setting(context);
						String problem = setting.parse(StringArgumentType.getString(context, "value"));
						if (problem != null) throw fail(problem);
						reply(Args.module(context).name() + " " + setting.name() + " set to " + setting.display());
						return DONE;
					}))));
	}

	/** One line of setting names; each shows its value and description on hover and starts a command when clicked. */
	static void list(String owner, List<Setting<?>> settings, String command) {
		if (settings.isEmpty()) {
			reply(owner + " has no settings");
			return;
		}
		List<MutableComponent> parts = settings.stream().map(s -> Commands.link(CommandText.key(s.name()),
			s.typable() ? 0xFFFFFF : 0xAAAAAA, s.name() + ": " + s.display(), command + CommandText.key(s.name()) + " ",
			s.description(), s.typable() ? null : "Changed in the GUI only")).toList();
		Commands.reply(Commands.join(Component.literal(owner + ": ").withColor(0xAAAAAA), parts));
	}

	static Setting<?> setting(CommandContext<ClientSuggestionProvider> context) throws CommandSyntaxException {
		Module module = Args.module(context);
		String typed = StringArgumentType.getString(context, "setting");
		Setting<?> setting = Args.setting(module, typed);
		if (setting == null) throw fail(module.name() + " has no setting named " + typed);
		return setting;
	}
}
