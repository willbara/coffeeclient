package dev.coffeeclient.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.coffeeclient.config.ConfigManager;
import dev.coffeeclient.module.Category;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Where the user left the ClickGUI columns, saved with the config. A layout belongs to the screen width it
 * was made at (positions for one width do not fit another), so one is kept per width, for the last few
 * widths used. Free of Minecraft types so it can be tested.
 */
public final class ClickGuiLayout {
	/** A window, a fullscreen mode and a couple of interface scales. */
	static final int WIDTHS_KEPT = 4;

	public record Column(int x, int y, boolean collapsed) {
	}

	/** Least recently used width first. */
	private static final Map<Integer, Map<Category, Column>> BY_WIDTH = new LinkedHashMap<>(8, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Integer, Map<Category, Column>> eldest) {
			return size() > WIDTHS_KEPT;
		}
	};

	private ClickGuiLayout() {
	}

	/** The saved place of {@code category}'s column at this screen width, or null when it was never moved. */
	public static @Nullable Column get(int width, Category category) {
		Map<Category, Column> columns = BY_WIDTH.get(width);
		return columns == null ? null : columns.get(category);
	}

	public static void put(int width, Category category, Column column) {
		BY_WIDTH.computeIfAbsent(width, w -> new EnumMap<>(Category.class)).put(category, column);
		ConfigManager.markDirty();
	}

	/** Forget the layout for one screen width ("Reset layout"). */
	public static void clear(int width) {
		if (BY_WIDTH.remove(width) != null) ConfigManager.markDirty();
	}

	public static void clearAll() {
		BY_WIDTH.clear();
		ConfigManager.markDirty();
	}

	/** {@code {"<width>": {"COMBAT": [x, y, collapsed 0/1]}}} */
	public static JsonObject toJson() {
		JsonObject root = new JsonObject();
		for (var byWidth : BY_WIDTH.entrySet()) {
			JsonObject columns = new JsonObject();
			for (var entry : byWidth.getValue().entrySet()) {
				Column c = entry.getValue();
				JsonArray values = new JsonArray();
				values.add(c.x());
				values.add(c.y());
				values.add(c.collapsed() ? 1 : 0);
				columns.add(entry.getKey().name(), values);
			}
			if (!columns.isEmpty()) root.add(String.valueOf(byWidth.getKey()), columns);
		}
		return root;
	}

	/** Replaces the stored layouts with the saved ones; entries that do not parse are skipped. */
	public static void fromJson(JsonObject root) {
		BY_WIDTH.clear();
		for (var byWidth : root.entrySet()) {
			if (!byWidth.getValue().isJsonObject()) continue;
			try {
				int width = Integer.parseInt(byWidth.getKey());
				Map<Category, Column> columns = new EnumMap<>(Category.class);
				for (var entry : byWidth.getValue().getAsJsonObject().entrySet()) {
					Column column = column(entry.getValue());
					Category category = category(entry.getKey());
					if (column != null && category != null) columns.put(category, column);
				}
				if (!columns.isEmpty()) BY_WIDTH.put(width, columns);
			} catch (NumberFormatException ignored) {
				// not a width: skip
			}
		}
	}

	private static @Nullable Category category(String name) {
		for (Category c : Category.values()) if (c.name().equals(name)) return c;
		return null;
	}

	private static @Nullable Column column(JsonElement el) {
		try {
			JsonArray a = el.getAsJsonArray();
			return a.size() == 3 ? new Column(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt() != 0) : null;
		} catch (RuntimeException e) {
			return null;
		}
	}
}
