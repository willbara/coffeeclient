package dev.coffeeclient.command.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.module.modules.misc.Panic;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

public final class PanicCommand extends Command {
	public PanicCommand() {
		super("panic", "Switches every module off; run it again to restore them");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.executes(context -> {
			Panic panic = CoffeeClient.modules().get(Panic.class);
			panic.toggle();
			reply(panic.isEnabled() ? "Panic is ON: every module is off. Run it again to restore them" : "Panic is OFF");
			return DONE;
		});
	}
}
