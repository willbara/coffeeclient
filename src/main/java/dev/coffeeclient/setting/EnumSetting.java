package dev.coffeeclient.setting;

import java.util.List;
import java.util.ArrayList;
import org.jspecify.annotations.Nullable;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Locale;

public class EnumSetting<E extends Enum<E>> extends Setting<E> {
	private final E[] constants;

	public EnumSetting(String name, String description, E defaultValue) {
		super(name, description, defaultValue);
		this.constants = defaultValue.getDeclaringClass().getEnumConstants();
	}

	public void cycle(int direction) {
		int next = Math.floorMod(value.ordinal() + direction, constants.length);
		set(constants[next]);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value.name());
	}

	@Override
	public void fromJson(JsonElement json) {
		try {
			set(Enum.valueOf(defaultValue().getDeclaringClass(), json.getAsString()));
		} catch (RuntimeException e) {
			set(defaultValue());
		}
	}

	@Override
	public String display() {
		if (value instanceof Labeled l) return l.label();
		String n = value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
		return Character.toUpperCase(n.charAt(0)) + n.substring(1);
	}

	@Override
	public boolean typable() {
		return true;
	}

	/** Accepts a constant's label or its name, typed as a {@link Setting#key}. */
	@Override
	public @Nullable String parse(String text) {
		String typed = key(text);
		for (E constant : constants) {
			if (key(label(constant)).equals(typed) || key(constant.name()).equals(typed)) {
				set(constant);
				return null;
			}
		}
		return "Use one of: " + String.join(", ", suggestions(""));
	}

	@Override
	public List<String> suggestions(String earlier) {
		if (!earlier.isEmpty()) return List.of();
		List<String> keys = new ArrayList<>();
		for (E constant : constants) keys.add(key(label(constant)));
		return keys;
	}

	/** Unlabelled constants show as their name with spaces, as in {@link #display()}. */
	private static String label(Enum<?> constant) {
		return constant instanceof Labeled l ? l.label() : constant.name().replace('_', ' ');
	}
}
