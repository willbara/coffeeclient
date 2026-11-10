package dev.coffeeclient.command.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.coffeeclient.command.Args;
import dev.coffeeclient.command.Command;
import dev.coffeeclient.command.Commands;
import dev.coffeeclient.gui.screen.AccountsScreen;
import dev.coffeeclient.gui.screen.ClickGuiScreen;
import dev.coffeeclient.gui.screen.DashboardScreen;
import dev.coffeeclient.gui.screen.FriendsScreen;
import dev.coffeeclient.gui.screen.HistoryScreen;
import dev.coffeeclient.gui.screen.HudEditorScreen;
import dev.coffeeclient.gui.screen.KeybindsScreen;
import dev.coffeeclient.gui.screen.MacrosScreen;
import dev.coffeeclient.gui.screen.ProfilesScreen;
import dev.coffeeclient.gui.screen.ProxiesScreen;
import dev.coffeeclient.gui.screen.SettingsScreen;
import dev.coffeeclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class OpenCommand extends Command {
	/** Screen words; "module" is taken by the module form below. */
	private static final Map<String, Supplier<Screen>> SCREENS = screens();

	public OpenCommand() {
		super("open", "Opens a client screen, or a module's settings window (open module <name>)");
	}

	private static Map<String, Supplier<Screen>> screens() {
		Map<String, Supplier<Screen>> screens = new LinkedHashMap<>();
		screens.put("clickgui", () -> new ClickGuiScreen(null));
		screens.put("dashboard", () -> new DashboardScreen(null));
		screens.put("hud-editor", () -> new HudEditorScreen(null));
		screens.put("settings", () -> new SettingsScreen(null));
		screens.put("keybinds", () -> new KeybindsScreen(null));
		screens.put("macros", () -> new MacrosScreen(null));
		screens.put("profiles", () -> new ProfilesScreen(null));
		screens.put("friends", () -> new FriendsScreen(null));
		screens.put("history", () -> new HistoryScreen(null));
		screens.put("accounts", () -> new AccountsScreen(null));
		screens.put("proxies", () -> new ProxiesScreen(null));
		return screens;
	}

	@Override
	protected void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
		for (var screen : SCREENS.entrySet()) {
			root.then(literal(screen.getKey()).executes(context -> open(screen.getValue())));
		}
		root.then(literal("module").then(argument("module", Args.module()).executes(context -> {
			Module module = Args.module(context);
			return open(() -> module.configScreen(null));
		})));
	}

	/** On the next tick: the chat box that sent the command closes itself after the command has run. */
	private static int open(Supplier<Screen> screen) {
		Commands.later(() -> Minecraft.getInstance().gui.setScreen(screen.get()));
		return DONE;
	}
}
