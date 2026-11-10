package dev.coffeeclient.command;

import org.jspecify.annotations.Nullable;

import java.util.Locale;

/** Text rules of the command system, free of Minecraft types so they can be tested. */
public final class CommandText {
	public static final String DEFAULT_PREFIX = "~";

	private CommandText() {
	}

	/**
	 * The prefix to use for a stored option value: exactly one visible character that is not {@code /}
	 * (vanilla's own command prefix), else {@link #DEFAULT_PREFIX}.
	 */
	public static String prefix(@Nullable String stored) {
		if (stored == null || stored.length() != 1) return DEFAULT_PREFIX;
		char c = stored.charAt(0);
		return Character.isWhitespace(c) || Character.isISOControl(c) || c == '/' ? DEFAULT_PREFIX : stored;
	}

	/**
	 * The command inside a chat line, or null when the line is ordinary chat. Every line that starts with
	 * the prefix is a command, a mistyped one included: such a line must never reach the server.
	 */
	public static @Nullable String body(String line, String prefix, boolean enabled) {
		if (!enabled || line == null || !line.startsWith(prefix)) return null;
		return line.substring(prefix.length()).trim();
	}

	/**
	 * A name as it is typed in a command: lower case, spaces as dashes, and nothing a command word cannot
	 * hold. "Replace durability" becomes {@code replace-durability}.
	 */
	public static String key(String name) {
		StringBuilder out = new StringBuilder(name.length());
		for (char c : name.trim().toLowerCase(Locale.ROOT).toCharArray()) {
			if (c == ' ') out.append('-');
			else if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '-' || c == '.' || c == '+') out.append(c);
		}
		return out.toString();
	}

	/** The first word of a command body ("toggle" in "toggle Sprint on"). */
	public static String firstWord(String body) {
		int space = body.indexOf(' ');
		return space < 0 ? body : body.substring(0, space);
	}
}
