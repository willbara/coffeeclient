package dev.coffeeclient.util;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.WeakHashMap;

/** Per-save storage identity shared by local chunk and stash histories. Display names can repeat. */
public final class WorldStorage {
	private static final WeakHashMap<MinecraftServer, String> KEYS = new WeakHashMap<>();

	private WorldStorage() {
	}

	public static synchronized String singleplayer(MinecraftServer server) {
		return KEYS.computeIfAbsent(server, s -> key(s.getWorldPath(LevelResource.ROOT).normalize().getFileName().toString()));
	}

	static String key(String folder) {
		return "singleplayer_" + UUID.nameUUIDFromBytes(folder.getBytes(StandardCharsets.UTF_8));
	}
}
