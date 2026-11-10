package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.coffeeclient.command.Args;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.module.Module;
import dev.coffeeclient.setting.KeybindSetting;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import org.jspecify.annotations.Nullable;

public final class BindCommand extends Command {
	public BindCommand() {
		super("bind", "Sets a module's key (\"none\" clears it), optionally as a hold key");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.then(argument("module", Args.module())
			.executes(context -> {
				Module module = Args.module(context);
				reply(module.name() + " is " + (module.keybind().isBound() ? "bound to " + module.keybind().displayWithMode() : "not bound"));
				return DONE;
			})
			.then(argument("key", StringArgumentType.word()).suggests(suggest(Args::keyNames))
				.executes(context -> bind(context, null))
				.then(literal("toggle").executes(context -> bind(context, KeybindSetting.Mode.TOGGLE)))
				.then(literal("hold").executes(context -> bind(context, KeybindSetting.Mode.HOLD)))));
	}

	/** @param mode the bind mode to set as well, or null to keep the module's current one */
	private static int bind(CommandContext<ClientSuggestionProvider> context, KeybindSetting.@Nullable Mode mode) throws CommandSyntaxException {
		Module module = Args.module(context);
		String typed = StringArgumentType.getString(context, "key");
		Integer key = Args.key(typed);
		if (key == null) throw fail("No key named " + typed + ". Keys with no plain name can be bound in the GUI");
		if (!module.isToggleable()) throw fail(module.name() + " cannot be bound to a key");
		if (mode != null && module.isAction()) throw fail(module.name() + " runs once per press, so it has no hold mode");
		module.keybind().set(key);
		if (mode != null) module.bindMode().set(mode);
		reply(module.name() + (module.keybind().isBound() ? " bound to " + module.keybind().displayWithMode() : " is no longer bound"));
		return DONE;
	}
}
