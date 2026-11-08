package dev.coffeeclient.util;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ErrorGuardTest {
	/** Knows one module, KillAura, also reachable by its alias "ka". */
	private static final Function<String, Optional<String>> MODULES = part ->
		part.equalsIgnoreCase("KillAura") || part.equalsIgnoreCase("ka") ? Optional.of("KillAura") : Optional.empty();

	@Test
	void moduleKeys() {
		assertEquals(new ErrorGuard.Source("KillAura", "tick"), ErrorGuard.describe("tick:KillAura", MODULES));
		assertEquals(new ErrorGuard.Source("KillAura", "event Render"), ErrorGuard.describe("event:Render:KillAura", MODULES));
		assertEquals(new ErrorGuard.Source("KillAura", "tick"), ErrorGuard.describe("tick:ka", MODULES));
	}

	@Test
	void clientKeys() {
		assertEquals(new ErrorGuard.Source("Coffee", "io-task"), ErrorGuard.describe("io-task", MODULES));
		assertEquals(new ErrorGuard.Source("Coffee", "newchunks:mesh"), ErrorGuard.describe("newchunks:mesh", MODULES));
		assertEquals(new ErrorGuard.Source("Coffee", "render:"), ErrorGuard.describe("render:", MODULES));
	}
}
