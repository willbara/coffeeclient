package dev.coffeeclient.setting;

import java.util.List;
import org.jspecify.annotations.Nullable;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** An ARGB colour. */
public class ColorSetting extends Setting<Integer> {
	public ColorSetting(String name, String description, int defaultArgb) {
		super(name, description, defaultArgb);
	}

	public int argb() {
		return value;
	}

	public int red() {
		return (value >> 16) & 0xFF;
	}

	public int green() {
		return (value >> 8) & 0xFF;
	}

	public int blue() {
		return value & 0xFF;
	}

	public int alpha() {
		return (value >>> 24) & 0xFF;
	}

	/** Set one channel: 0 = red, 1 = green, 2 = blue, 3 = alpha. */
	public void setChannel(int channel, int v) {
		int shift = switch (channel) {
			case 0 -> 16;
			case 1 -> 8;
			case 2 -> 0;
			default -> 24;
		};
		int clamped = Math.max(0, Math.min(255, v));
		set((value & ~(0xFF << shift)) | (clamped << shift));
	}

	public int channel(int channel) {
		return switch (channel) {
			case 0 -> red();
			case 1 -> green();
			case 2 -> blue();
			default -> alpha();
		};
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(String.format("#%08X", value));
	}

	@Override
	public void fromJson(JsonElement json) {
		try {
			String s = json.getAsString().replace("#", "");
			set((int) Long.parseLong(s, 16));
		} catch (RuntimeException e) {
			set(defaultValue());
		}
	}

	@Override
	public String display() {
		return String.format("#%06X", value & 0xFFFFFF);
	}

	@Override
	public boolean typable() {
		return true;
	}

	/** {@code #RRGGBB} keeps the current opacity; {@code #AARRGGBB} sets it too. The # is optional. */
	@Override
	public @Nullable String parse(String text) {
		String hex = text.trim();
		if (hex.startsWith("#")) hex = hex.substring(1);
		if (!hex.matches("[0-9a-fA-F]{6}|[0-9a-fA-F]{8}")) return "Use a colour like #FF8800, or #80FF8800 with opacity first";
		int parsed = (int) Long.parseLong(hex, 16);
		set(hex.length() == 6 ? (value & 0xFF000000) | parsed : parsed);
		return null;
	}

	@Override
	public List<String> suggestions(String earlier) {
		return earlier.isEmpty() ? List.of(String.format("#%08X", value)) : List.of();
	}
}
