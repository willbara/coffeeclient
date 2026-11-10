package dev.coffeeclient.command.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.coffeeclient.command.Args;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.module.Module;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import org.jspecify.annotations.Nullable;

public final class ToggleCommand extends Command {
	public ToggleCommand() {
		super("toggle", "Switches a module on or off", "t");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.then(argument("module", Args.module())
			.executes(context -> toggle(Args.module(context), null))
			.then(literal("on").executes(context -> toggle(Args.module(context), true)))
			.then(literal("off").executes(context -> toggle(Args.module(context), false))));
	}

	/** @param want the state to reach, or null to flip it */
	private static int toggle(Module module, @Nullable Boolean want) throws CommandSyntaxException {
		if (module.isAction()) {
			module.setEnabled(true);
			reply(module.name() + " ran");
			return DONE;
		}
		if (!module.isToggleable()) throw fail(module.name() + " has no on or off state");
		boolean target = want == null ? !module.isEnabled() : want;
		if (module.isEnabled() == target) {
			reply(module.name() + " is already " + (target ? "ON" : "OFF"));
			return DONE;
		}
		module.setEnabled(target);
		if (module.isEnabled() != target) throw fail(module.name() + " is blocked on this server (ModuleBlocklist)");
		// The module prints its own "is now ON" line unless toggle messages are switched off.
		if (!module.announcesToggle()) reply(module.name() + " is now " + (target ? "ON" : "OFF"));
		return DONE;
	}
}
