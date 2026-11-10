package dev.coffeeclient.command;

import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.module.Category;
import dev.coffeeclient.module.Module;
import dev.coffeeclient.setting.KeybindSetting;
import dev.coffeeclient.setting.Setting;
import dev.coffeeclient.util.KeyNames;
import net.minecraft.commands.SharedSuggestionProvider;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Argument types and lookups shared by the commands. */
public final class Args {
	private static final DynamicCommandExceptionType NO_MODULE = new DynamicCommandExceptionType(name -> new LiteralMessage("No module named " + name));

	private Args() {
	}

	// ---- modules ----

	/** A module by name or alias (case-insensitive). An unknown name shows red while it is typed. */
	public static final class ModuleArgument implements ArgumentType<Module> {
		@Override
		public Module parse(StringReader reader) throws CommandSyntaxException {
			int start = reader.getCursor();
			String name = reader.readUnquotedString();
			Module module = CoffeeClient.modules().byName(name).orElse(null);
			if (module == null) {
				reader.setCursor(start);
				throw NO_MODULE.createWithContext(reader, name);
			}
			return module;
		}

		@Override
		public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
			List<String> names = new ArrayList<>();
			for (Module m : CoffeeClient.modules().all()) names.add(m.name());
			return SharedSuggestionProvider.suggest(names, builder);
		}

		@Override
		public Collection<String> getExamples() {
			return List.of("Sprint", "KillAura");
		}
	}

	public static ModuleArgument module() {
		return new ModuleArgument();
	}

	public static Module module(CommandContext<?> context) {
		return context.getArgument("module", Module.class);
	}

	public static @Nullable Category category(String typed) {
		for (Category c : Category.values()) if (CommandText.key(c.displayName()).equals(CommandText.key(typed))) return c;
		return null;
	}

	// ---- settings ----

	/** The settings of {@code module} a command can name: its own, saved ones. */
	public static List<Setting<?>> settings(Module module) {
		return module.ownSettings().stream().filter(Setting::isPersistent).toList();
	}

	public static @Nullable Setting<?> setting(Module module, String typed) {
		return setting(settings(module), typed);
	}

	public static List<String> settingKeys(Module module) {
		return keys(settings(module));
	}

	public static List<String> keys(List<Setting<?>> settings) {
		return settings.stream().map(s -> CommandText.key(s.name())).toList();
	}

	/** The setting in {@code settings} typed as {@code typed}, or null. */
	public static @Nullable Setting<?> setting(List<Setting<?>> settings, String typed) {
		String key = CommandText.key(typed);
		for (Setting<?> s : settings) if (CommandText.key(s.name()).equals(key)) return s;
		return null;
	}

	/**
	 * Completes the value being typed for {@code setting}. Only the last word is completed, so
	 * "add dia" offers "minecraft:diamond_ore" after the "add".
	 */
	public static CompletableFuture<Suggestions> suggestValue(@Nullable Setting<?> setting, SuggestionsBuilder builder) {
		if (setting == null) return builder.buildFuture();
		String typed = builder.getRemaining();
		int space = typed.lastIndexOf(' ');
		String earlier = space < 0 ? "" : typed.substring(0, space).trim();
		String word = typed.substring(space + 1);
		SuggestionsBuilder last = builder.createOffset(builder.getStart() + space + 1);
		for (String option : setting.suggestions(earlier)) if (completes(option, word)) last.suggest(option);
		return last.buildFuture();
	}

	/** True when {@code option} starts with {@code word}, with or without its namespace ("dia" fits "minecraft:diamond"). */
	public static boolean completes(String option, String word) {
		String o = option.toLowerCase(Locale.ROOT), w = word.toLowerCase(Locale.ROOT);
		if (o.startsWith(w)) return true;
		int colon = o.indexOf(':');
		return colon >= 0 && o.startsWith(w, colon + 1);
	}

	// ---- keys ----

	private static @Nullable Map<String, Integer> keys;

	/** GLFW key codes that are real keys (the gaps between them are unused numbers). */
	private static final int[][] KEY_RANGES = {{32, 32}, {39, 39}, {44, 57}, {59, 59}, {61, 61}, {65, 93}, {96, 96},
		{256, 269}, {280, 284}, {290, 314}, {320, 336}, {340, 348}};

	/** Every key and mouse button by the name typed in a command ("g", "right-shift", "mouse4"). */
	private static Map<String, Integer> keys() {
		if (keys != null) return keys;
		Map<String, Integer> out = new LinkedHashMap<>();
		for (int[] range : KEY_RANGES) {
			for (int code = range[0]; code <= range[1]; code++) {
				String key = CommandText.key(KeyNames.name(code));
				if (!key.isEmpty()) out.putIfAbsent(key, code);
			}
		}
		for (int button = 0; button < 8; button++) out.putIfAbsent("mouse" + (button + 1), KeyNames.mouseKey(button));
		return keys = out;
	}

	public static List<String> keyNames() {
		List<String> names = new ArrayList<>(keys().keySet());
		names.add("none");
		return names;
	}

	/** The stored code for a typed key name, {@link KeybindSetting#UNBOUND} for "none", or null when unknown. */
	public static @Nullable Integer key(String typed) {
		String key = CommandText.key(typed);
		if (key.equals("none") || key.equals("unbound")) return KeybindSetting.UNBOUND;
		return keys().get(key);
	}
}
