package dev.coffeeclient.util;

import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.module.Module;
import dev.coffeeclient.module.ModuleManager;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

/**
 * Runs per-frame / per-tick code defensively: the first failure for a given key is logged with its stack
 * trace and recorded in {@link History} as an error line, later failures for the same key are only
 * counted. This keeps a broken draw call (or an incompatibility with another mod) from crashing the game
 * or flooding the log every frame.
 */
public final class ErrorGuard {
	private static final Map<String, AtomicInteger> FAILURES = new ConcurrentHashMap<>();

	private ErrorGuard() {
	}

	public static void run(String key, Runnable action) {
		try {
			action.run();
		} catch (Throwable t) {
			report(key, t);
		}
	}

	public static void report(String key, Throwable t) {
		AtomicInteger count = FAILURES.computeIfAbsent(key, k -> new AtomicInteger());
		if (count.getAndIncrement() == 0) {
			CoffeeClient.LOG.error("[{}] failed; further errors from here are suppressed", key, t);
			try {
				Source s = describe(key, ErrorGuard::moduleName);
				History.error(key, s.source(), s.where(), t);
			} catch (Throwable ignored) {
				// the log line above already has it
			}
		}
	}

	public static int failureCount() {
		return FAILURES.values().stream().mapToInt(AtomicInteger::get).sum();
	}

	/** How many times {@code key} has failed so far (0 = never). */
	public static int count(String key) {
		AtomicInteger n = FAILURES.get(key);
		return n == null ? 0 : n.get();
	}

	/** Who failed and in which phase, read from a guard key. */
	record Source(String source, String where) {
	}

	/**
	 * Splits a guard key such as {@code tick:KillAura} or {@code event:Render:StorageESP} into the module
	 * (its last part, when that names a module) and the phase (the rest). Keys that name no module, such as
	 * {@code io-task} or {@code newchunks:mesh}, are reported as Coffee's own, with the whole key as phase.
	 *
	 * @param module the canonical module name for a part, or empty when it names none
	 */
	static Source describe(String key, Function<String, Optional<String>> module) {
		int colon = key.lastIndexOf(':');
		if (colon > 0 && colon < key.length() - 1) {
			Optional<String> name = module.apply(key.substring(colon + 1));
			if (name.isPresent()) return new Source(name.get(), key.substring(0, colon).replace(':', ' '));
		}
		return new Source("Coffee", key);
	}

	private static Optional<String> moduleName(String part) {
		ModuleManager modules = CoffeeClient.modules();
		return modules == null ? Optional.empty() : modules.byName(part).map(Module::name);
	}
}
