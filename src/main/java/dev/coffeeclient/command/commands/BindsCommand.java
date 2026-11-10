package dev.coffeeclient.command.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.module.Module;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

import java.util.ArrayList;
import java.util.List;

public final class BindsCommand extends Command {
	public BindsCommand() {
		super("binds", "Lists the modules that have a key");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.executes(context -> {
			List<String> bound = new ArrayList<>();
			for (Module module : CoffeeClient.modules().all()) {
				if (module.keybind().isBound()) bound.add(module.name() + ": " + module.keybind().displayWithMode());
			}
			bound.sort(String.CASE_INSENSITIVE_ORDER);
			reply(bound.isEmpty() ? "No module has a key" : String.join(", ", bound));
			return DONE;
		});
	}
}
