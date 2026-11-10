package dev.coffeeclient.command.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.coffeeclient.command.Args;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.config.ModuleCode;
import dev.coffeeclient.module.Module;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

import java.util.function.Function;

public final class CodeCommand extends Command {
	public CodeCommand() {
		super("code", "Copies a module's settings as a shareable code, or pastes one from the clipboard");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.then(literal("copy").then(argument("module", Args.module()).executes(context -> run(Args.module(context), ModuleCode::copy))))
			.then(literal("paste").then(argument("module", Args.module()).executes(context -> run(Args.module(context), ModuleCode::paste))))
			.then(literal("undo").then(argument("module", Args.module()).executes(context -> run(Args.module(context), ModuleCode::undo))));
	}

	private static int run(Module module, Function<Module, ModuleCode.Result> action) throws CommandSyntaxException {
		ModuleCode.Result result = action.apply(module);
		if (!result.ok()) throw fail(module.name() + ": " + result.message());
		reply(module.name() + ": " + result.message());
		return DONE;
	}
}
