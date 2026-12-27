package dev.coffeeclient.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.module.Module;
import dev.coffeeclient.setting.Setting;
import net.minecraft.client.Minecraft;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * One module's settings as a short text code for sharing: {@code coffee1:<Module>:<data>}, where the data is
 * the settings that differ from their defaults, as JSON, deflated and base64url-encoded. Pasting makes the
 * module match the code: settings in it are set, the rest go back to default. The keybind, the HUD-list
 * flag and the on/off state are never part of it.
 *
 * <p>Sizes are capped both ways (the code read from the clipboard, and the JSON it inflates to), so a
 * huge or hostile clipboard cannot stall or crash the game; the code is never drawn or typed anywhere.
 */
public final class ModuleCode {
	public static final String PREFIX = "coffee1:";
	/** Longest code copied or accepted, in characters. */
	static final int MAX_CODE_CHARS = 32 * 1024;
	/** Most JSON a code may inflate to, in bytes. */
	static final int MAX_JSON_BYTES = 256 * 1024;

	/** The state before the last paste into each module, for {@link #undo}; this session only. */
	private static final Map<String, JsonObject> UNDO = new HashMap<>();

	private ModuleCode() {
	}

	/** What a copy, paste or undo did, for the bar that shows it. */
	public record Result(boolean ok, String message) {
	}

	/** A code that could not be read; the message says why, for the user. */
	static final class BadCode extends Exception {
		BadCode(String message) {
			super(message);
		}
	}

	record Decoded(String module, JsonObject settings) {
	}

	// ---- codec (no game types) ----

	static String encode(String module, JsonObject settings) {
		byte[] json = settings.toString().getBytes(StandardCharsets.UTF_8);
		Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
		try {
			deflater.setInput(json);
			deflater.finish();
			ByteArrayOutputStream out = new ByteArrayOutputStream(json.length / 2 + 16);
			byte[] buf = new byte[4096];
			while (!deflater.finished()) out.write(buf, 0, deflater.deflate(buf));
			return PREFIX + module + ":" + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
		} finally {
			deflater.end();
		}
	}

	static Decoded decode(String raw) throws BadCode {
		if (raw == null) throw new BadCode("Clipboard is empty");
		if (raw.length() > MAX_CODE_CHARS) throw new BadCode("Clipboard is too long for a settings code");
		String code = raw.strip();
		if (code.isEmpty()) throw new BadCode("Clipboard is empty");
		if (!code.startsWith(PREFIX)) throw new BadCode("Clipboard holds no Coffee settings code");
		int colon = code.lastIndexOf(':');
		if (colon <= PREFIX.length()) throw new BadCode("Settings code is damaged");
		String module = code.substring(PREFIX.length(), colon);
		byte[] packed;
		try {
			packed = Base64.getUrlDecoder().decode(code.substring(colon + 1));
		} catch (IllegalArgumentException e) {
			throw new BadCode("Settings code is damaged");
		}
		JsonElement json;
		try {
			json = JsonParser.parseString(new String(inflate(packed), StandardCharsets.UTF_8));
		} catch (BadCode e) {
			throw e;
		} catch (RuntimeException e) {
			throw new BadCode("Settings code is damaged");
		}
		if (!json.isJsonObject()) throw new BadCode("Settings code is damaged");
		return new Decoded(module, json.getAsJsonObject());
	}

	private static byte[] inflate(byte[] packed) throws BadCode {
		Inflater inflater = new Inflater();
		try {
			inflater.setInput(packed);
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buf = new byte[4096];
			while (!inflater.finished()) {
				int n = inflater.inflate(buf);
				if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) throw new BadCode("Settings code is damaged");
				out.write(buf, 0, n);
				if (out.size() > MAX_JSON_BYTES) throw new BadCode("Settings code is too large");
			}
			return out.toByteArray();
		} catch (DataFormatException e) {
			throw new BadCode("Settings code is damaged");
		} finally {
			inflater.end();
		}
	}

	// ---- module ----

	/** The settings a code carries for {@code module}: persisted ones only (no buttons or session values). */
	private static List<Setting<?>> shareable(Module module) {
		return module.ownSettings().stream().filter(Setting::isPersistent).toList();
	}

	public static boolean hasSettings(Module module) {
		return !shareable(module).isEmpty();
	}

	/** The code for {@code module}'s current settings. */
	static String codeFor(Module module) {
		JsonObject changed = new JsonObject();
		for (Setting<?> s : shareable(module)) {
			if (!Objects.equals(s.get(), s.defaultValue())) changed.add(s.name(), s.toJson());
		}
		return encode(module.name(), changed);
	}

	/** Puts {@code module}'s code on the clipboard. */
	public static Result copy(Module module) {
		String code = codeFor(module);
		if (code.length() > MAX_CODE_CHARS) return new Result(false, "Too many changes to share as a code");
		Minecraft.getInstance().keyboardHandler.setClipboard(code);
		return new Result(true, "Copied (" + code.length() + " characters)");
	}

	/** Reads a code from the clipboard and applies it to {@code module}. */
	public static Result paste(Module module) {
		Decoded decoded;
		try {
			decoded = decode(Minecraft.getInstance().keyboardHandler.getClipboard());
		} catch (BadCode e) {
			return new Result(false, e.getMessage());
		}
		if (!decoded.module().equalsIgnoreCase(module.name())) return new Result(false, "That code is for " + decoded.module());
		ConfigManager.migrateModuleSettings(module.name(), decoded.settings());
		List<Setting<?>> settings = shareable(module);
		JsonObject before = snapshot(settings);
		int applied = 0;
		for (Setting<?> s : settings) {
			JsonElement value = s.storedIn(decoded.settings());
			try {
				if (value == null) {
					s.reset();
				} else {
					s.fromJson(value);
					applied++;
				}
			} catch (RuntimeException e) {
				s.reset();
			}
		}
		int skipped = decoded.settings().size() - applied;
		UNDO.put(module.name(), before);
		ConfigManager.markDirty();
		CoffeeClient.LOG.info("[ModuleCode] pasted {} settings into {} ({} skipped)", applied, module.name(), skipped);
		String message = applied == 0 ? "Pasted: all defaults" : "Pasted " + applied + (applied == 1 ? " setting" : " settings");
		return new Result(true, skipped > 0 ? message + " (" + skipped + " skipped)" : message);
	}

	public static boolean canUndo(Module module) {
		return UNDO.containsKey(module.name());
	}

	/** Puts {@code module}'s settings back as they were before the last paste. */
	public static Result undo(Module module) {
		JsonObject before = UNDO.remove(module.name());
		if (before == null) return new Result(false, "Nothing to undo");
		for (Setting<?> s : shareable(module)) {
			JsonElement value = before.get(s.name());
			if (value == null) continue;
			try {
				s.fromJson(value);
			} catch (RuntimeException e) {
				CoffeeClient.LOG.warn("[ModuleCode] could not restore {} {}: {}", module.name(), s.name(), e.toString());
			}
		}
		ConfigManager.markDirty();
		return new Result(true, "Paste undone");
	}

	private static JsonObject snapshot(List<Setting<?>> settings) {
		JsonObject out = new JsonObject();
		for (Setting<?> s : settings) out.add(s.name(), s.toJson());
		return out;
	}
}
