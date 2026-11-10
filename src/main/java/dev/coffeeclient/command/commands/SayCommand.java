package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.command.Commands;
import dev.coffeeclient.util.StarscriptUtils;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

public final class SayCommand extends Command {
	public SayCommand() {
		super("say", "Sends the text as normal chat, even when it starts with the command prefix. Starscript works");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.then(argument("text", StringArgumentType.greedyString()).executes(context -> {
			// {player.health} and the like are filled in. A broken template sends nothing, not its error text.
			String text = StarscriptUtils.formatStrict(StringArgumentType.getString(context, "text"));
			if (text == null) throw fail("Nothing was sent: the Starscript in that text has an error (a lone { starts an expression)");
			if (text.isBlank()) throw fail("Nothing was sent: the text is empty");
			Commands.sendChat(text);
			return DONE;
		}));
	}
}
