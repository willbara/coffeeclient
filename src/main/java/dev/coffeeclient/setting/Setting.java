package dev.coffeeclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.coffeeclient.config.ConfigManager;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * A named, persisted value. Every change marks the config dirty (debounced save) and notifies listeners.
 */
public abstract class Setting<T> {
	private final String name;
	private final String description;
	private final T defaultValue;
	protected T value;
	private final List<Consumer<T>> listeners = new CopyOnWriteArrayList<>();
	private BooleanSupplier visibility = () -> true;
	private boolean persistent = true;
	private String group = "";
	private List<String> aliases = List.of();

	protected Setting(String name, String description, T defaultValue) {
		this.name = name;
		this.description = description;
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public String name() {
		return name;
	}

	public String description() {
		return description;
	}

	/**
	 * Earlier names of this setting. A value saved under one of them still loads, so renaming a setting
	 * does not lose what the user had set.
	 */
	@SuppressWarnings("unchecked")
	public <S extends Setting<T>> S aliases(String... names) {
		this.aliases = List.of(names);
		return (S) this;
	}

	public List<String> aliases() {
		return aliases;
	}

	/** This setting's stored value in {@code values}: under its name, else under an alias; null if neither. */
	public JsonElement storedIn(JsonObject values) {
		JsonElement value = values.get(name);
		for (int i = 0; value == null && i < aliases.size(); i++) value = values.get(aliases.get(i));
		return value;
	}

	public T get() {
		return value;
	}

	public T defaultValue() {
		return defaultValue;
	}

	public void set(T newValue) {
		T sanitized = sanitize(newValue);
		if (Objects.equals(value, sanitized)) return;
		value = sanitized;
		for (Consumer<T> listener : listeners) listener.accept(sanitized);
		if (persistent) ConfigManager.markDirty();
	}

	public void reset() {
		set(defaultValue);
	}

	/** Clamp/normalise incoming values. */
	protected T sanitize(T v) {
		return v == null ? defaultValue : v;
	}

	public Setting<T> onChange(Consumer<T> listener) {
		listeners.add(listener);
		return this;
	}

	/** For editor-only values (e.g. a colour channel in an editor) that must not trigger a config save. */
	/** False for values that live only this session (buttons, live state); they are not saved or shared. */
	public boolean isPersistent() {
		return persistent;
	}

	public Setting<T> transientValue() {
		this.persistent = false;
		return this;
	}

	/** Section heading this setting appears under in a module's config window. */
	@SuppressWarnings("unchecked")
	public <S extends Setting<T>> S group(String group) {
		this.group = group;
		return (S) this;
	}

	public String group() {
		return group;
	}

	/**
	 * Show this setting only while {@code condition} holds. Generic in the concrete setting type so
	 * builders can be chained: {@code setting(new NumberSetting(...).visibleWhen(...))}.
	 */
	@SuppressWarnings("unchecked")
	public <S extends Setting<T>> S visibleWhen(BooleanSupplier condition) {
		this.visibility = condition;
		return (S) this;
	}

	public boolean isVisible() {
		return visibility.getAsBoolean();
	}

	// ---- typed text (chat commands) ----

	/** True when {@link #parse} can set this kind of setting from typed text. */
	public boolean typable() {
		return false;
	}

	/**
	 * Sets this setting from typed text.
	 *
	 * @return null when it was set, else why the text was not accepted
	 */
	public @Nullable String parse(String text) {
		return "This setting can only be changed in the GUI";
	}

	/**
	 * What could be typed next in a value for {@link #parse}.
	 *
	 * @param earlier the words of the value already typed before the one being completed ("" for the first)
	 */
	public List<String> suggestions(String earlier) {
		return List.of();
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

	public abstract JsonElement toJson();

	/** Parse a stored value; implementations must fall back to the default on bad input rather than throw. */
	public abstract void fromJson(JsonElement json);

	/** Short human-readable form of the current value. */
	public String display() {
		return String.valueOf(value);
	}
}
