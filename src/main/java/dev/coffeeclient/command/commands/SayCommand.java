package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.command.Commands;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

public final class SayCommand extends Command {
	public SayCommand() {
		super("say", "Sends the text as normal chat, even when it starts with the command prefix");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.then(argument("text", StringArgumentType.greedyString()).executes(context -> {
			Commands.sendChat(StringArgumentType.getString(context, "text"));
			return DONE;
		}));
	}
}
