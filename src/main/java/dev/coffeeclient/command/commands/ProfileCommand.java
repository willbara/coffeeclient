package dev.coffeeclient.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.profile.Profile;
import dev.coffeeclient.profile.ProfileManager;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

import java.util.List;

public final class ProfileCommand extends Command {
	public ProfileCommand() {
		super("profile", "Loads, saves, deletes or lists profiles");
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		root.then(literal("load").then(argument("name", StringArgumentType.greedyString()).suggests(suggest(ProfileCommand::names))
				.executes(context -> {
					String name = StringArgumentType.getString(context, "name").trim();
					Profile profile = profiles().byName(name);
					if (profile == null) throw fail("No profile named " + name);
					if (!profiles().apply(profile)) throw fail("Invalid config version in " + profile.name());
					reply("Loaded profile " + profile.name());
					return DONE;
				})))
			.then(literal("save").then(argument("name", StringArgumentType.greedyString()).suggests(suggest(ProfileCommand::names))
				.executes(context -> {
					Profile profile = profiles().capture(StringArgumentType.getString(context, "name"));
					reply("Saved the current settings as profile " + profile.name());
					return DONE;
				})))
			.then(literal("delete").then(argument("name", StringArgumentType.greedyString()).suggests(suggest(ProfileCommand::names))
				.executes(context -> {
					String name = StringArgumentType.getString(context, "name").trim();
					Profile profile = profiles().byName(name);
					if (profile == null) throw fail("No profile named " + name);
					profiles().remove(profile);
					reply("Deleted profile " + profile.name());
					return DONE;
				})))
			.then(literal("list").executes(context -> {
				List<String> names = names();
				String active = profiles().active();
				reply(names.isEmpty() ? "No profiles saved" : String.join(", ", names) + (active == null ? "" : " (active: " + active + ")"));
				return DONE;
			}));
	}

	private static ProfileManager profiles() {
		return CoffeeClient.profiles();
	}

	private static List<String> names() {
		return profiles().all().stream().map(Profile::name).toList();
	}
}
