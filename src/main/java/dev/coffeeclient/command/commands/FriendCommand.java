package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.friend.Friend;
import dev.coffeeclient.friend.FriendManager;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

import java.util.List;

public final class FriendCommand extends Command {
	public FriendCommand() {
		super("friend", "Adds, removes or lists friends", "f");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.then(literal("add").then(argument("name", StringArgumentType.word())
				.suggests((context, builder) -> suggest(() -> context.getSource().getOnlinePlayerNames().stream()
					.filter(name -> !friends().isFriend(name)).toList()).getSuggestions(context, builder))
				.executes(context -> {
					String name = StringArgumentType.getString(context, "name");
					if (friends().isFriend(name)) throw fail(name + " is already a friend");
					if (!friends().add(name)) throw fail("Could not add " + name);
					reply("Added " + name + " as a friend");
					return DONE;
				})))
			.then(literal("remove").then(argument("name", StringArgumentType.word())
				.suggests(suggest(FriendCommand::names))
				.executes(context -> {
					String name = StringArgumentType.getString(context, "name");
					if (!friends().remove(name)) throw fail(name + " is not a friend");
					reply("Removed " + name + " from your friends");
					return DONE;
				})))
			.then(literal("list").executes(context -> {
				List<String> names = names();
				reply(names.isEmpty() ? "You have no friends listed" : names.size() + " friends: " + String.join(", ", names));
				return DONE;
			}));
	}

	private static FriendManager friends() {
		return CoffeeClient.friends();
	}

	private static List<String> names() {
		return friends().all().stream().map(Friend::name).toList();
	}
}
