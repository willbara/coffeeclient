package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.coffeeclient.command.Args;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.module.Module;
import dev.coffeeclient.setting.Setting;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

public final class ResetCommand extends Command {
	public ResetCommand() {
		super("reset", "Puts one setting of a module, or all of them, back to the default");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.then(argument("module", Args.module())
			.executes(context -> {
				Module module = Args.module(context);
				Args.settings(module).forEach(Setting::reset);
				reply(module.name() + " settings reset");
				return DONE;
			})
			.then(argument("setting", StringArgumentType.word())
				.suggests((context, builder) -> suggest(() -> Args.settingKeys(Args.module(context))).getSuggestions(context, builder))
				.executes(context -> {
					Setting<?> setting = SetCommand.setting(context);
					setting.reset();
					reply(Args.module(context).name() + " " + setting.name() + " reset to " + setting.display());
					return DONE;
				})));
	}
}
