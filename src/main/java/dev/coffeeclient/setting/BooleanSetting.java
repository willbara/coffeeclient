package dev.coffeeclient.setting;

import java.util.Locale;
import java.util.List;
import org.jspecify.annotations.Nullable;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class BooleanSetting extends Setting<Boolean> {
	public BooleanSetting(String name, String description, boolean defaultValue) {
		super(name, description, defaultValue);
	}

	public void toggle() {
		set(!value);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		set(json != null && json.isJsonPrimitive() ? json.getAsBoolean() : defaultValue());
	}

	@Override
	public String display() {
		return value ? "On" : "Off";
	}

	@Override
	public boolean typable() {
		return true;
	}

	@Override
	public @Nullable String parse(String text) {
		switch (text.trim().toLowerCase(Locale.ROOT)) {
			case "true", "on", "yes", "1" -> set(true);
			case "false", "off", "no", "0" -> set(false);
			case "toggle" -> toggle();
			default -> {
				return "Use true, false or toggle";
			}
		}
		return null;
	}

	@Override
	public List<String> suggestions(String earlier) {
		return earlier.isEmpty() ? List.of("true", "false", "toggle") : List.of();
	}
}
