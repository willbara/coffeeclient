package dev.coffeeclient.util;

import dev.coffeeclient.core.CoffeeClient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** The client's own chat lines: "[Coffee] ..." with the tag in the light accent. Never sent to the server. */
public final class ChatOut {
	private static final int BODY = 0xAAAAAA;

	private ChatOut() {
	}

	/** "[Coffee] " in the theme's light accent. */
	public static MutableComponent tag() {
		return Component.literal("[Coffee] ").withColor(CoffeeClient.theme().lightAccent() & 0xFFFFFF);
	}

	/** {@code text} in grey unless it already has a colour of its own. */
	public static Component body(Component text) {
		return text.getStyle().getColor() == null ? text.copy().withStyle(st -> st.withColor(BODY)) : text;
	}

	/** Prints "[Coffee] text" in the player's own chat. No-op outside a world. */
	public static void line(Component text) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		mc.gui.hud.getChat().addClientSystemMessage(tag().append(body(text)));
	}
}
