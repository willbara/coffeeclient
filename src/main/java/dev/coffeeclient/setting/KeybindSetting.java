package dev.coffeeclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.coffeeclient.util.KeyNames;
import dev.coffeeclient.util.LegacyKeyCodes;
import org.jspecify.annotations.Nullable;

/**
 * A keyboard key code, a {@link KeyNames#mouseKey(int) mouse button} code, or {@link #UNBOUND}.
 * Bindings are edited through the client's GUI widgets, which accept both keys and mouse buttons.
 */
public class KeybindSetting extends Setting<Integer> {
	public static final int UNBOUND = -1;

	/** What pressing a module's key does. */
	public enum Mode implements Labeled {
		TOGGLE("Toggle"),
		HOLD("Hold");

		private final String label;

		Mode(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	/** The Toggle/Hold choice of a module bind; null for bindings that only fire once (screens, macros). */
	private @Nullable EnumSetting<Mode> mode;

	/** Set while loading JSON written by the 26.3 build, whose key codes need translating. */
	private static boolean legacyCodes;

	public KeybindSetting(String name, String description, int defaultKey) {
		super(name, description, defaultKey);
	}

	/** Treat bindings read until the next call as 26.3 codes ({@link LegacyKeyCodes}). */
	public static void readingLegacyCodes(boolean legacy) {
		legacyCodes = legacy;
	}

	/** Gives this binding a {@link Mode} choice, shown as its own row under the key. */
	public KeybindSetting withMode() {
		mode = new EnumSetting<>("Bind mode", "Toggle: each press switches the module. Hold: it is on only while the key is down", Mode.TOGGLE);
		return this;
	}

	public @Nullable EnumSetting<Mode> mode() {
		return mode;
	}

	/** True when this binding keeps its module on only while the key is down. */
	public boolean hold() {
		return mode != null && mode.get() == Mode.HOLD;
	}

	/** {@link #display()} with the mode added when it is not the usual toggle: "G (hold)". */
	public String displayWithMode() {
		return hold() && isBound() ? display() + " (hold)" : display();
	}

	public int key() {
		return value;
	}

	public boolean isBound() {
		return KeyNames.isBound(value);
	}

	public void clear() {
		set(UNBOUND);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		try {
			int key = json.getAsInt();
			set(legacyCodes ? LegacyKeyCodes.fromLegacy(key) : key);
		} catch (RuntimeException e) {
			set(defaultValue());
		}
	}

	@Override
	public String display() {
		return KeyNames.name(value);
	}
}
