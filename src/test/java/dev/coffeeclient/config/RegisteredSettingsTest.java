package dev.coffeeclient.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.coffeeclient.module.ModuleManager;
import dev.coffeeclient.module.modules.movement.ElytraFly;
import dev.coffeeclient.module.modules.movement.Jesus;
import dev.coffeeclient.module.modules.world.StashFinder;
import dev.coffeeclient.setting.Setting;
import dev.coffeeclient.util.JsonFiles;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RegisteredSettingsTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void allPersistentSettingsHaveUniqueKeysAndSurviveReload() {
		var source = new ModuleManager();
		var fresh = new ModuleManager();
		var flight = source.get(ElytraFly.class);
		flight.yaw.set(123.0);
		flight.pitch.set(35.0);
		flight.hudPitch.set(false);
		source.get(Jesus.class).dipOnSneakWater.set(false);
		source.get(Jesus.class).dipOnFallWater.set(false);
		Set<String> modules = new HashSet<>();
		for (var module : source.all()) {
			assertTrue(modules.add(Setting.key(module.name())), module.name());
			var settings = module.ownSettings();
			var saved = ConfigManager.writeSettings(settings);
			var parent = new JsonObject();
			parent.add("settings", JsonParser.parseString(JsonFiles.GSON.toJson(saved)));
			ConfigManager.migrateModuleSettings(module.name(), parent.getAsJsonObject("settings"));
			var restored = fresh.byName(module.name()).orElseThrow().ownSettings();
			ConfigManager.readSettings(parent, "settings", restored, true);
			Set<String> keys = new HashSet<>();
			for (int i = 0; i < settings.size(); i++) {
				var setting = settings.get(i);
				if (!setting.isPersistent()) continue;
				String message = module.name() + " / " + setting.name();
				assertTrue(keys.add(Setting.key(setting.name())), message);
				assertEquals(setting.toJson(), restored.get(i).toJson(), message);
			}
		}
	}

	@Test
	void oldSettingsKeepTheSurvivingValue() {
		var settings = JsonParser.parseString("""
			{"settings":{"Yaw":false,"Pitch":40,"Max Y":92,"Dip on fall":false}}
			""").getAsJsonObject();
		ConfigManager.migrateModuleSettings("ElytraFly", settings.getAsJsonObject("settings"));
		var flight = new ElytraFly();
		var stash = new StashFinder();
		var jesus = new Jesus();
		ConfigManager.readSettings(settings, "settings", flight.ownSettings(), true);
		ConfigManager.readSettings(settings, "settings", stash.ownSettings(), true);
		ConfigManager.readSettings(settings, "settings", jesus.ownSettings(), true);
		assertFalse(flight.hudYaw.get());
		assertEquals(40, flight.pitch.intValue());
		assertTrue(flight.hudPitch.get());
		assertEquals(92, stash.trailMaxY.intValue());
		assertEquals(320, stash.manMadeMaxY.intValue());
		assertTrue(jesus.dipOnFallWater.get());
		assertFalse(jesus.dipOnFallLava.get());
	}

	@Test
	void malformedVersionsAreDistinctFromLegacy() {
		var root = new JsonObject();
		assertEquals(1, ConfigManager.version(root));
		root.addProperty("version", "bad");
		assertEquals(-1, ConfigManager.version(root));
		root.addProperty("version", false);
		assertEquals(-1, ConfigManager.version(root));
		root.addProperty("version", 2);
		assertEquals(2, ConfigManager.version(root));
	}
}
