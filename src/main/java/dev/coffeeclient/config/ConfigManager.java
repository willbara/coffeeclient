package dev.coffeeclient.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.gui.ClickGuiLayout;
import dev.coffeeclient.module.Module;
import dev.coffeeclient.setting.KeybindSetting;
import dev.coffeeclient.setting.Setting;
import dev.coffeeclient.util.Async;
import dev.coffeeclient.util.JsonFiles;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ScheduledFuture;

/**
 * Persists modules (enabled, keybind, settings), mod options, theme and HUD layout to
 * {@code config/coffeeclient/config.json}.
 *
 * <p>Saving is debounced: any change calls {@link #markDirty()}, and ~750 ms after the last change the
 * JSON is built on the client thread and written on the I/O thread.
 */
public final class ConfigManager {
	private static final long DEBOUNCE_MS = 750;
	/** 2: key codes are GLFW (26.2). 1 was written by the 26.3 build, with SDL key codes. */
	private static final int VERSION = 2;

	private static volatile boolean ready;
	private static ConfigManager instance;

	private final Path directory = FabricLoader.getInstance().getConfigDir().resolve(CoffeeClient.MOD_ID);
	private final Path file = directory.resolve("config.json");
	private ScheduledFuture<?> pendingSave;
	private boolean writable = true;

	public ConfigManager() {
		instance = this;
	}

	public Path directory() {
		return directory;
	}

	/** Request a (debounced) save. No-op until the initial load has finished. */
	public static void markDirty() {
		if (ready && instance != null) instance.scheduleSave();
	}

	private synchronized void scheduleSave() {
		if (!writable) return;
		if (pendingSave != null) pendingSave.cancel(false);
		pendingSave = Async.ioLater(() -> Minecraft.getInstance().execute(this::saveAsync), DEBOUNCE_MS);
	}

	private void saveAsync() {
		// The tree must be built on the client thread (it reads live settings); stringifying it need not be.
		JsonObject tree = serialize();
		Async.io(() -> write(JsonFiles.GSON.toJson(tree)));
	}

	/** Synchronous save for shutdown. */
	public void saveNow() {
		if (!ready || !writable) return;
		synchronized (this) {
			if (pendingSave != null) pendingSave.cancel(false);
		}
		write(JsonFiles.GSON.toJson(serialize()));
	}

	private void write(String json) {
		try {
			JsonFiles.writeAtomic(file, json);
		} catch (Exception e) {
			CoffeeClient.LOG.error("Failed to save {}", file, e);
		}
	}

	// ---- load ----

	public void load() {
		JsonObject root = JsonFiles.read(file);
		if (root != null && version(root) < 1) {
			Path invalid = file.resolveSibling(file.getFileName() + ".corrupt-" + System.currentTimeMillis());
			try {
				Files.move(file, invalid);
				CoffeeClient.LOG.warn("Invalid config version. Saved the original at {}", invalid);
			} catch (IOException ex) {
				writable = false;
				CoffeeClient.LOG.error("Unable to preserve invalid config. Saving disabled.", ex);
				return;
			}
			root = null;
		}
		if (root == null) {
			CoffeeClient.LOG.info("No config at {}, using defaults", file);
		} else {
			// Stringified before it is applied: the migrations below edit the tree in place.
			backup(JsonFiles.GSON.toJson(root), ConfigBackups.Reason.LAUNCH);
			apply(root, false, false);
		}
		ready = true;
		// Rewrite once so translated 26.3 key codes are not translated again next launch.
		if (root != null && version(root) < VERSION) markDirty();
	}

	static int version(JsonObject root) {
		JsonElement v = root.get("version");
		if (v == null) return 1;
		if (!v.isJsonPrimitive()) return -1;
		try {
			return Integer.parseInt(v.getAsString());
		} catch (NumberFormatException bad) {
			return -1;
		}
	}

	/** Snapshot the current configuration (theme, options, modules, HUD) for a profile. */
	public JsonObject snapshot() {
		return serialize();
	}

	/**
	 * Replace the live configuration with a captured snapshot and schedule a save. In a world, modules
	 * switch through their enable and disable hooks; in the menus they are restored as at launch.
	 * Anything the snapshot does not mention (a module or setting added after it was captured, a
	 * favourite or hidden flag it never had) goes back to its default, so the result does not depend on
	 * what was loaded before.
	 */
	public boolean applySnapshot(JsonObject root) {
		if (version(root) < 1) return false;
		replaceWith(root, ConfigBackups.Reason.PROFILE);
		return true;
	}

	/** The backups of the config file, newest first. */
	public List<ConfigBackups.Backup> backups() {
		return ConfigBackups.list(file);
	}

	/**
	 * Replace the live configuration with a backup (the current one is backed up first).
	 *
	 * @return false when the backup could not be read
	 */
	public boolean restoreBackup(ConfigBackups.Backup backup) {
		JsonObject root = JsonFiles.read(backup.file());
		if (root == null || version(root) < 1) return false;
		replaceWith(root, ConfigBackups.Reason.RESTORE);
		CoffeeClient.LOG.info("Restored the configuration from {}", backup.file().getFileName());
		return true;
	}

	/** Keeps a copy of {@code content} in the backups folder, written on the I/O thread. */
	private void backup(String content, ConfigBackups.Reason reason) {
		Async.io(() -> {
			try {
				ConfigBackups.write(file, content, reason, LocalDateTime.now());
			} catch (IOException | RuntimeException e) {
				CoffeeClient.LOG.warn("Could not back up {}: {}", file.getFileName(), e.toString());
			}
		});
	}

	private void replaceWith(JsonObject root, ConfigBackups.Reason reason) {
		backup(JsonFiles.GSON.toJson(serialize()), reason);
		ready = false;
		try {
			apply(root, Minecraft.getInstance().level != null, true);
		} finally {
			ready = true;
		}
		markDirty();
	}

	/** Reset everything to defaults (Settings → Reset all settings). */
	public void resetAll() {
		backup(JsonFiles.GSON.toJson(serialize()), ConfigBackups.Reason.RESET);
		ready = false;
		try {
			CoffeeClient.theme().loading(true);
			try {
				CoffeeClient.theme().persistedSettings().forEach(Setting::reset);
			} finally {
				CoffeeClient.theme().loading(false);
			}
			CoffeeClient.options().all().forEach(Setting::reset);
			for (Module m : CoffeeClient.modules().all()) {
				m.ownSettings().forEach(Setting::reset);
				m.keybind().reset();
				m.bindMode().reset();
				m.shownInList().reset();
				m.restoreFavorite(false);
			}
			CoffeeClient.hud().resetLayout();
			ClickGuiLayout.clearAll();
		} finally {
			ready = true;
		}
		markDirty();
	}

	private void apply(JsonObject root, boolean live, boolean reset) {
		KeybindSetting.readingLegacyCodes(version(root) < 2);
		try {
			applyTree(root, live, reset);
		} finally {
			KeybindSetting.readingLegacyCodes(false);
		}
	}

	/**
	 * @param live  switch modules with their hooks (after their settings), not just restore the flag
	 * @param reset put whatever {@code root} leaves out back to its default (profiles); false at launch,
	 *              where everything still holds its default
	 */
	private void applyTree(JsonObject root, boolean live, boolean reset) {
		JsonObject themeJson = object(root, "theme");
		// switching presets while reading must not store the (not yet loaded) live look as the old theme's
		CoffeeClient.theme().loading(true);
		try {
			readSettings(root, "theme", CoffeeClient.theme().persistedSettings(), reset);
			CoffeeClient.theme().migrateLegacy(themeJson);
		} finally {
			CoffeeClient.theme().loading(false);
		}
		readSettings(root, "options", CoffeeClient.options().all(), reset);
		// Interface scale used to be a theme setting; carry a saved value into the universal option.
		JsonElement oldScale = themeJson == null ? null : themeJson.get(CoffeeClient.options().interfaceScale.name());
		JsonObject optionsJson = object(root, "options");
		boolean scaleSaved = optionsJson != null && optionsJson.has(CoffeeClient.options().interfaceScale.name());
		if (oldScale != null && !scaleSaved) CoffeeClient.options().interfaceScale.fromJson(oldScale);
		JsonObject modules = object(root, "modules");
		// A snapshot with no module list at all still resets every module when asked to.
		if (modules != null || reset) {
			// XCarry moved from InventoryTweaks (now Organizer) to Inventory+: carry a saved value over.
			JsonObject oldTweaks = object(object(modules, "InventoryTweaks"), "settings");
			JsonObject plus = object(object(modules, "Inventory+"), "settings");
			if (oldTweaks != null && plus != null && oldTweaks.has("XCarry") && !plus.has("XCarry")) {
				plus.add("XCarry", oldTweaks.get("XCarry"));
			}
			for (Module m : CoffeeClient.modules().all()) {
				JsonObject mj = object(modules, m.name());
				// A renamed module keeps its old name as an alias, so its saved settings still load.
				for (int i = 0; mj == null && i < m.aliases().size(); i++) mj = object(modules, m.aliases().get(i));
				try {
					if (mj == null) {
						if (reset) resetModule(m, live);
						continue;
					}
					Boolean enabled = mj.has("enabled") ? mj.get("enabled").getAsBoolean() : null;
					// "favorite" and "hidden" are only written when set, so a missing key means "not set".
					if (mj.has("favorite")) m.restoreFavorite(mj.get("favorite").getAsBoolean());
					else if (reset) m.restoreFavorite(false);
					if (mj.has("keybind")) m.keybind().fromJson(mj.get("keybind"));
					else if (reset) m.keybind().reset();
					// "bindMode" is only written for Hold.
					if (mj.has("bindMode")) m.bindMode().fromJson(mj.get("bindMode"));
					else if (reset) m.bindMode().reset();
					if (mj.has("hidden")) m.shownInList().set(!mj.get("hidden").getAsBoolean());
					else if (reset) m.shownInList().reset();
					if (m.keybind().isBound() && m.keybind().hold()) enabled = false;
					if (enabled != null && !live) m.restoreEnabled(enabled);
					migrateModuleSettings(m.name(), object(mj, "settings"));
					readSettings(mj, "settings", m.ownSettings(), reset);
					// onEnable sees the profile's settings, and a module the blocklist forbids here stays off.
					if (enabled != null && live) m.setEnabledSilently(enabled);
				} catch (RuntimeException e) {
					CoffeeClient.LOG.warn("Ignoring bad config for module {}: {}", m.name(), e.toString());
				}
			}
		}
		JsonObject hud = object(root, "hud");
		if (hud != null) CoffeeClient.hud().fromJson(hud);
		else if (reset) CoffeeClient.hud().resetLayout();
		JsonObject clickGui = object(root, "clickgui");
		if (clickGui != null) ClickGuiLayout.fromJson(clickGui);
		else if (reset) ClickGuiLayout.clearAll();
	}

	/** Before 1.15 the HUD booleans overwrote Bounce angles. Old clipboard codes may contain either type. */
	static void migrateModuleSettings(String module, JsonObject settings) {
		if (settings == null || !"ElytraFly".equals(module)) return;
		for (String angle : List.of("Yaw", "Pitch")) {
			JsonElement old = settings.get(angle);
			if (old == null || !old.isJsonPrimitive() || !old.getAsJsonPrimitive().isBoolean()) continue;
			String key = "HUD " + angle.toLowerCase(java.util.Locale.ROOT);
			if (!settings.has(key)) settings.add(key, old);
			settings.remove(angle);
		}
	}

	/** A module the snapshot does not know: defaults, and off. */
	private static void resetModule(Module m, boolean live) {
		for (Setting<?> s : m.ownSettings()) if (s.isPersistent()) s.reset();
		m.keybind().reset();
		m.bindMode().reset();
		m.shownInList().reset();
		m.restoreFavorite(false);
		if (live) m.setEnabledSilently(false);
		else m.restoreEnabled(false);
	}

	/**
	 * Reads the values stored under {@code key} into {@code settings}.
	 *
	 * @param reset put a saved setting with no stored value back to its default, instead of leaving it
	 */
	static void readSettings(JsonObject parent, String key, List<Setting<?>> settings, boolean reset) {
		JsonObject obj = object(parent, key);
		for (Setting<?> s : settings) {
			JsonElement value = obj == null ? null : s.storedIn(obj);
			if (value != null) s.fromJson(value);
			else if (reset && s.isPersistent()) s.reset();
		}
	}

	private static JsonObject object(JsonObject parent, String key) {
		JsonElement el = parent == null ? null : parent.get(key);
		return el != null && el.isJsonObject() ? el.getAsJsonObject() : null;
	}

	// ---- save ----

	private JsonObject serialize() {
		JsonObject root = new JsonObject();
		root.addProperty("version", VERSION);
		root.add("theme", writeSettings(CoffeeClient.theme().persistedSettings()));
		root.add("options", writeSettings(CoffeeClient.options().all()));
		JsonObject modules = new JsonObject();
		for (Module m : CoffeeClient.modules().all()) {
			JsonObject mj = new JsonObject();
			if (m.isToggleable()) mj.addProperty("enabled", m.isEnabled() && !(m.keybind().isBound() && m.keybind().hold()));
			if (m.favorite()) mj.addProperty("favorite", true);
			mj.add("keybind", m.keybind().toJson());
			if (m.keybind().hold()) mj.add("bindMode", m.bindMode().toJson());
			if (!m.shownInList().get()) mj.addProperty("hidden", true);
			List<Setting<?>> own = m.ownSettings();
			if (!own.isEmpty()) mj.add("settings", writeSettings(own));
			modules.add(m.name(), mj);
		}
		root.add("modules", modules);
		root.add("hud", CoffeeClient.hud().toJson());
		root.add("clickgui", ClickGuiLayout.toJson());
		return root;
	}

	static JsonObject writeSettings(List<Setting<?>> settings) {
		JsonObject obj = new JsonObject();
		for (Setting<?> s : settings) if (s.isPersistent()) obj.add(s.name(), s.toJson());
		return obj;
	}
}
