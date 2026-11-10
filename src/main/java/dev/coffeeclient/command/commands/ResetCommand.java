package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.coffeeclient.command.Args;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.gui.ClickGuiLayout;
import dev.coffeeclient.module.Module;
import dev.coffeeclient.setting.Setting;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

public final class ResetCommand extends Command {
	public ResetCommand() {
		super("reset", "Resets a module's settings (one or all), its key, or the HUD or ClickGUI layout");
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
				})))
			// Literal words are matched before a module name, and no module is called "bind" or "layout".
			.then(literal("bind").then(argument("module", Args.module()).executes(context -> {
				Module module = Args.module(context);
				module.keybind().reset();
				module.bindMode().reset();
				reply(module.name() + " is no longer bound");
				return DONE;
			})))
			.then(literal("layout")
				.then(literal("hud").executes(context -> {
					CoffeeClient.hud().resetLayout();
					reply("HUD layout reset");
					return DONE;
				}))
				.then(literal("clickgui").executes(context -> {
					ClickGuiLayout.clearAll();
					reply("ClickGUI layout reset");
					return DONE;
				})));
	}
}
