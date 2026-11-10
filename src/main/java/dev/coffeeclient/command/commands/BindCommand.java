package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.coffeeclient.command.Args;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.module.Module;
import dev.coffeeclient.setting.KeybindSetting;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import org.jspecify.annotations.Nullable;

public final class BindCommand extends Command {
	public BindCommand() {
		super("bind", "Binds a module to the next key you press, or to a named key (\"none\" clears it)");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.then(argument("module", Args.module())
			.executes(context -> listen(Args.module(context), null))
			.then(literal("toggle").executes(context -> listen(Args.module(context), KeybindSetting.Mode.TOGGLE)))
			.then(literal("hold").executes(context -> listen(Args.module(context), KeybindSetting.Mode.HOLD)))
			.then(argument("key", StringArgumentType.word()).suggests(suggest(Args::keyNames))
				.executes(context -> bind(context, null))
				.then(literal("toggle").executes(context -> bind(context, KeybindSetting.Mode.TOGGLE)))
				.then(literal("hold").executes(context -> bind(context, KeybindSetting.Mode.HOLD)))));
	}

	/** Waits for a key press; any key works this way, including the ones with no name to type. */
	private static int listen(Module module, KeybindSetting.@Nullable Mode mode) throws CommandSyntaxException {
		check(module, mode);
		if (mode != null) module.bindMode().set(mode);
		CoffeeClient.modules().listenForBind(module);
		reply("Press a key or mouse button for " + module.name()
			+ (module.keybind().isBound() ? " (now " + module.keybind().displayWithMode() + ")" : "") + ". Esc cancels");
		return DONE;
	}

	/** @param mode the bind mode to set as well, or null to keep the module's current one */
	private static int bind(CommandContext<ClientSuggestionProvider> context, KeybindSetting.@Nullable Mode mode) throws CommandSyntaxException {
		Module module = Args.module(context);
		String typed = StringArgumentType.getString(context, "key");
		Integer key = Args.key(typed);
		if (key == null) throw fail("No key named " + typed + ". Leave the key out to bind the next key you press");
		check(module, mode);
		module.keybind().set(key);
		if (mode != null) module.bindMode().set(mode);
		reply(module.name() + (module.keybind().isBound() ? " bound to " + module.keybind().displayWithMode() : " is no longer bound"));
		return DONE;
	}

	private static void check(Module module, KeybindSetting.@Nullable Mode mode) throws CommandSyntaxException {
		if (!module.isToggleable()) throw fail(module.name() + " cannot be bound to a key");
		if (mode != null && module.isAction()) throw fail(module.name() + " runs once per press, so it has no hold mode");
	}
}
