package dev.coffeeclient.command.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.command.Commands;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.module.Module;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Comparator;
import java.util.List;

public final class BindsCommand extends Command {
	public BindsCommand() {
		super("binds", "Lists the modules that have a key");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.executes(context -> {
			List<Module> bound = CoffeeClient.modules().all().stream().filter(m -> m.keybind().isBound())
				.sorted(Comparator.comparing(Module::name, String.CASE_INSENSITIVE_ORDER)).toList();
			if (bound.isEmpty()) {
				reply("No module has a key");
				return DONE;
			}
			List<MutableComponent> parts = bound.stream().map(module -> Commands.link(
				module.name() + ": " + module.keybind().displayWithMode(), 0xFFFFFF, module.name(),
				Commands.prefix() + "bind " + module.name() + " ", module.description())).toList();
			Commands.reply(Commands.join(Component.empty(), parts));
			return DONE;
		});
	}
}
