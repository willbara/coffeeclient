package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.coffeeclient.command.Args;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.command.CommandText;
import dev.coffeeclient.command.Commands;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.module.Category;
import dev.coffeeclient.module.Module;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Arrays;
import java.util.List;

public final class ModulesCommand extends Command {
	private static final int ON = 0x55FF55, OFF = 0xAAAAAA;

	public ModulesCommand() {
		super("modules", "Lists what is switched on, or every module of one category");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.executes(context -> {
			for (Category category : Category.values()) {
				List<Module> modules = CoffeeClient.modules().byCategory(category);
				List<String> on = modules.stream().filter(Module::isEnabled).map(Module::name).toList();
				reply(category.displayName() + " " + on.size() + "/" + modules.size() + (on.isEmpty() ? "" : ": " + String.join(", ", on)));
			}
			return DONE;
		}).then(argument("category", StringArgumentType.word())
			.suggests(suggest(() -> Arrays.stream(Category.values()).map(c -> CommandText.key(c.displayName())).toList()))
			.executes(context -> {
				String typed = StringArgumentType.getString(context, "category");
				Category category = Args.category(typed);
				if (category == null) throw fail("No category named " + typed);
				MutableComponent line = Component.literal(category.displayName() + ": ").withColor(0xFFFFFF);
				boolean first = true;
				for (Module module : CoffeeClient.modules().byCategory(category)) {
					if (!first) line.append(Component.literal(", ").withColor(OFF));
					line.append(Component.literal(module.name()).withColor(module.isEnabled() ? ON : OFF));
					first = false;
				}
				Commands.reply(line);
				return DONE;
			}));
	}
}
