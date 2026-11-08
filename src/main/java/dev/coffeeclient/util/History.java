package dev.coffeeclient.util;

import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Client notifications since startup: module chat lines, toasts, toggles, Notifier reports, macro lines
 * and {@link ErrorGuard} trips. In memory only, so it is gone when the game quits, and capped so a long
 * session cannot grow without bound. Thread-safe: errors arrive from the I/O and calc threads too.
 */
public final class History {
	/** What sent a line; the History screen filters by it. */
	public enum Kind {
		MESSAGE("Messages"), TOGGLE("Toggles"), NOTIFIER("Notifier"), MACRO("Macros"), ERROR("Errors");

		public final String label;

		Kind(String label) {
			this.label = label;
		}
	}

	/**
	 * {@code source} is the module (or Notifier, or macro) that sent the line. Error lines also carry
	 * their {@link ErrorGuard} key (for the live repeat count) and the stack trace.
	 */
	public record Entry(long at, Kind kind, String source, String text, @Nullable String key, @Nullable String detail) {
	}

	private static final int CAPACITY = 2000;
	/** Longest stack trace kept per error, in characters. */
	private static final int DETAIL_CAP = 8000;
	private static final Deque<Entry> ENTRIES = new ArrayDeque<>();
	private static volatile int version;

	private History() {
	}

	public static void add(Kind kind, String source, String text) {
		push(new Entry(System.currentTimeMillis(), kind, source, text, null, null));
	}

	/** An error line for the first trip of {@code key}: "failed in tick: NullPointerException ...". */
	public static void error(String key, String source, String where, Throwable t) {
		String text = "failed in " + where + ": " + summary(t);
		push(new Entry(System.currentTimeMillis(), Kind.ERROR, source, text, key, trace(t)));
	}

	private static void push(Entry entry) {
		synchronized (ENTRIES) {
			ENTRIES.addLast(entry);
			if (ENTRIES.size() > CAPACITY) ENTRIES.removeFirst();
			version++;
		}
	}

	static String summary(Throwable t) {
		String message = t.getMessage();
		String type = t.getClass().getSimpleName();
		if (message == null || message.isBlank()) return type;
		int nl = message.indexOf('\n');
		return type + ": " + (nl >= 0 ? message.substring(0, nl) : message);
	}

	static String trace(Throwable t) {
		java.io.StringWriter out = new java.io.StringWriter();
		t.printStackTrace(new java.io.PrintWriter(out));
		String s = out.toString().replace("\t", "    ").stripTrailing();
		return s.length() > DETAIL_CAP ? s.substring(0, DETAIL_CAP) + "\n    ..." : s;
	}

	/** Copy of every entry, newest first. */
	public static List<Entry> newestFirst() {
		List<Entry> list;
		synchronized (ENTRIES) {
			list = new ArrayList<>(ENTRIES);
		}
		Collections.reverse(list);
		return list;
	}

	public static int version() {
		return version;
	}
}
