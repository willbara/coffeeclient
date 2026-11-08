package dev.coffeeclient.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.zip.Deflater;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModuleCodeTest {
	private static JsonObject sample() {
		JsonObject o = new JsonObject();
		o.addProperty("Range", 4.5);
		o.addProperty("Mode", "Silent");
		o.addProperty("Rotate", false);
		JsonArray blocks = new JsonArray();
		for (int i = 0; i < 40; i++) blocks.add("minecraft:block_" + i);
		o.add("Blocks", blocks);
		return o;
	}

	@Test
	void roundTrip() throws Exception {
		String code = ModuleCode.encode("CrystalAura", sample());
		assertTrue(code.startsWith("coffee1:CrystalAura:"));
		ModuleCode.Decoded d = ModuleCode.decode("  " + code + "\n");
		assertEquals("CrystalAura", d.module());
		assertEquals(sample(), d.settings());
	}

	@Test
	void typicalCodesStaySmall() {
		JsonObject o = new JsonObject();
		for (int i = 0; i < 15; i++) o.addProperty("Setting number " + i, i * 1.5);
		assertTrue(ModuleCode.encode("CrystalAura", o).length() < 400);
	}

	@Test
	void moduleNamesMayHoldColons() throws Exception {
		assertEquals("Odd:Name", ModuleCode.decode(ModuleCode.encode("Odd:Name", new JsonObject())).module());
	}

	@Test
	void rejectsForeignAndDamagedText() {
		assertThrows(ModuleCode.BadCode.class, () -> ModuleCode.decode(null));
		assertThrows(ModuleCode.BadCode.class, () -> ModuleCode.decode("   "));
		assertThrows(ModuleCode.BadCode.class, () -> ModuleCode.decode("hello there"));
		assertThrows(ModuleCode.BadCode.class, () -> ModuleCode.decode("coffee1:KillAura"));
		assertThrows(ModuleCode.BadCode.class, () -> ModuleCode.decode("coffee1:KillAura:!!!not base64!!!"));
		String code = ModuleCode.encode("KillAura", sample());
		assertThrows(ModuleCode.BadCode.class, () -> ModuleCode.decode(code.substring(0, code.length() - 10)));
	}

	@Test
	void rejectsOverlongClipboard() {
		assertThrows(ModuleCode.BadCode.class, () -> ModuleCode.decode("coffee1:X:" + "A".repeat(ModuleCode.MAX_CODE_CHARS)));
	}

	@Test
	void rejectsCodesThatInflateTooFar() {
		// A few hundred bytes that would inflate to 10 MB of spaces.
		byte[] huge = " ".repeat(10 * 1024 * 1024).getBytes();
		Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
		deflater.setInput(huge);
		deflater.finish();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] buf = new byte[4096];
		while (!deflater.finished()) out.write(buf, 0, deflater.deflate(buf));
		deflater.end();
		String bomb = "coffee1:X:" + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
		assertTrue(bomb.length() < ModuleCode.MAX_CODE_CHARS);
		ModuleCode.BadCode e = assertThrows(ModuleCode.BadCode.class, () -> ModuleCode.decode(bomb));
		assertEquals("Settings code is too large", e.getMessage());
	}

	@Test
	void rejectsJsonThatIsNotAnObject() {
		String code = ModuleCode.encode("X", new JsonObject());
		String data = Base64.getUrlEncoder().withoutPadding().encodeToString(deflate("[1,2,3]"));
		assertThrows(ModuleCode.BadCode.class, () -> ModuleCode.decode("coffee1:X:" + data));
		assertTrue(code.startsWith("coffee1:X:"));
	}

	private static byte[] deflate(String s) {
		Deflater deflater = new Deflater();
		deflater.setInput(s.getBytes());
		deflater.finish();
		byte[] buf = new byte[256];
		int n = deflater.deflate(buf);
		deflater.end();
		return java.util.Arrays.copyOf(buf, n);
	}
}
