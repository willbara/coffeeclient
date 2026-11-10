package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.macro.Macro;
import dev.coffeeclient.macro.MacroManager;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

import java.util.List;

public final class MacroCommand extends Command {
	public MacroCommand() {
		super("macro", "Runs, stops or lists macros");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.then(literal("run").then(argument("name", StringArgumentType.greedyString()).suggests(suggest(MacroCommand::names))
				.executes(context -> {
					Macro macro = macro(context);
					macros().run(macro);
					reply("Started macro " + macro.name);
					return DONE;
				})))
			.then(literal("stop").then(argument("name", StringArgumentType.greedyString())
				.suggests(suggest(() -> macros().all().stream().filter(macros()::isRunning).map(m -> m.name).toList()))
				.executes(context -> {
					Macro macro = macro(context);
					if (!macros().isRunning(macro)) throw fail(macro.name + " is not running");
					macros().stop(macro);
					reply("Stopped macro " + macro.name);
					return DONE;
				})))
			.then(literal("stopall").executes(context -> {
				macros().stopAll();
				reply("Stopped every macro");
				return DONE;
			}))
			.then(literal("list").executes(context -> {
				List<String> names = macros().all().stream().map(m -> macros().isRunning(m) ? m.name + " (running)" : m.name).toList();
				reply(names.isEmpty() ? "No macros saved" : String.join(", ", names));
				return DONE;
			}));
	}

	private static Macro macro(CommandContext<ClientSuggestionProvider> context) throws CommandSyntaxException {
		String name = StringArgumentType.getString(context, "name").trim();
		Macro macro = macros().byName(name);
		if (macro == null) throw fail("No macro named " + name);
		return macro;
	}

	private static MacroManager macros() {
		return CoffeeClient.macros();
	}

	private static List<String> names() {
		return macros().all().stream().map(m -> m.name).toList();
	}
}
