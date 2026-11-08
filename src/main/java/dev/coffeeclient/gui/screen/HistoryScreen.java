package dev.coffeeclient.gui.screen;

import dev.coffeeclient.core.CoffeeClient;
import dev.coffeeclient.gui.CoffeeScreen;
import dev.coffeeclient.gui.Draw;
import dev.coffeeclient.gui.Ui;
import dev.coffeeclient.gui.theme.Theme;
import dev.coffeeclient.gui.widget.TextField;
import dev.coffeeclient.gui.widget.Widget;
import dev.coffeeclient.util.Colors;
import dev.coffeeclient.util.ErrorGuard;
import dev.coffeeclient.util.History;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Client notifications since startup, newest first, with the time each was sent. Kept in memory only.
 * Chips filter by kind (messages, toggles, Notifier, macros, errors), the search box by text, and
 * clicking a line's sender shows only that sender. Clicking a line copies it (an error with its trace).
 */
public class HistoryScreen extends CoffeeScreen {
	private static final int BAR_H = 12;

	/** What the list shows; kept across openings. */
	private static final class Filter {
		/** null = every kind. */
		History.@Nullable Kind kind;
		@Nullable String source;
		String search = "";
		int revision;

		void changed() {
			revision++;
		}

		boolean accepts(History.Entry e, String query) {
			if (kind != null && e.kind() != kind) return false;
			if (source != null && !e.source().equals(source)) return false;
			return query.isEmpty() || e.text().toLowerCase(Locale.ROOT).contains(query)
				|| e.source().toLowerCase(Locale.ROOT).contains(query);
		}
	}

	private static final Filter FILTER = new Filter();

	/** The filtered lines and the per-kind counts, rebuilt only when the history or the filter changes. */
	private static final class View {
		private List<History.Entry> shown = List.of();
		private final Map<History.Kind, Integer> counts = new EnumMap<>(History.Kind.class);
		private int total;
		private int seenVersion = -1, seenFilter = -1;

		void refresh() {
			int v = History.version();
			if (v == seenVersion && FILTER.revision == seenFilter) return;
			seenVersion = v;
			seenFilter = FILTER.revision;
			List<History.Entry> all = History.newestFirst();
			String query = FILTER.search.trim().toLowerCase(Locale.ROOT);
			List<History.Entry> out = new ArrayList<>();
			counts.clear();
			for (History.Entry e : all) {
				counts.merge(e.kind(), 1, Integer::sum);
				if (FILTER.accepts(e, query)) out.add(e);
			}
			total = all.size();
			shown = out;
		}

		int count(History.Kind kind) {
			return counts.getOrDefault(kind, 0);
		}
	}

	private final View view = new View();

	public HistoryScreen(@Nullable Screen parent) {
		super("History", parent);
	}

	@Override
	protected @Nullable KeyMapping toggleKey() {
		return CoffeeClient.keybinds().history;
	}

	@Override
	protected void build() {
		int[] frame = centred43(680);
		int x0 = frame[0] + 4, y0 = frame[1], contentW = frame[2] - 8;
		int top = addHeader(x0, y0 + 4, contentW, "History");
		int searchW = Math.min(140, contentW / 4);
		root.add(new FilterBar()).setBounds(x0, top, contentW - searchW - 4, BAR_H);
		root.add(new TextField().placeholder("Search history").maxLength(64).text(FILTER.search).onChange(s -> {
			FILTER.search = s;
			FILTER.changed();
		})).setBounds(x0 + contentW - searchW, top - 1, searchW, BAR_H + 2);
		int listTop = top + BAR_H + 4;
		root.add(new LineList()).setBounds(x0, listTop, contentW, y0 + frame[3] - listTop - 4);
	}

	/** Kind chips with counts on the left; the sender chip, when one is picked, after them. */
	private final class FilterBar extends Widget {
		private static final int GAP = 3;

		private record Chip(String label, History.@Nullable Kind kind) {
		}

		private List<Chip> chips() {
			List<Chip> list = new ArrayList<>();
			list.add(new Chip("All " + view.total, null));
			for (History.Kind k : History.Kind.values()) list.add(new Chip(k.label + " " + view.count(k), k));
			return list;
		}

		private String sourceLabel() {
			return FILTER.source == null ? null : FILTER.source + " ×";
		}

		@Override
		protected void draw(Ui ui) {
			view.refresh();
			Theme t = ui.theme;
			int cx = x;
			ui.g.enableScissor(x, y, x + width, y + height);
			for (Chip chip : chips()) {
				int w = Draw.width(chip.label()) + 8;
				int color = chip.kind() == History.Kind.ERROR && view.count(History.Kind.ERROR) > 0 ? t.error : t.text;
				chip(ui, cx, w, chip.label(), FILTER.kind == chip.kind(), color);
				cx += w + GAP;
			}
			String src = sourceLabel();
			if (src != null) {
				int w = Draw.width(src) + 8;
				chip(ui, cx + GAP, w, src, true, t.text);
				if (over(ui, cx + GAP, w)) ui.tooltip("Showing only " + FILTER.source, "Click: show every sender");
			}
			ui.g.disableScissor();
		}

		private boolean over(Ui ui, int cx, int w) {
			return ui.hoverAllowed && ui.mouseX >= cx && ui.mouseX < cx + w && ui.mouseY >= y && ui.mouseY < y + height;
		}

		private void chip(Ui ui, int cx, int w, String label, boolean active, int color) {
			Theme t = ui.theme;
			int fill = active ? t.accent(0x50) : over(ui, cx, w) ? t.accent(0x20) : Colors.withAlpha(t.control, 0x90);
			Draw.box(ui.g, cx, y, w, height, fill, active ? t.accent : t.border);
			Draw.text(ui.g, label, cx + 4, y + (height - 8) / 2, active ? t.strongText() : color);
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != LEFT) return false;
			int cx = x;
			for (Chip chip : chips()) {
				int w = Draw.width(chip.label()) + 8;
				if (mx >= cx && mx < cx + w) {
					FILTER.kind = chip.kind();
					FILTER.changed();
					return true;
				}
				cx += w + GAP;
			}
			String src = sourceLabel();
			if (src != null && mx >= cx + GAP && mx < cx + GAP + Draw.width(src) + 8) {
				FILTER.source = null;
				FILTER.changed();
				return true;
			}
			return false;
		}
	}

	/** Draws only the rows on screen, so a full history costs no more to draw than a short one. */
	private final class LineList extends Widget {
		private static final int ROW_H = 12;
		private static final int WHEEL_ROWS = 3;
		private static final int TRACE_TIP_LINES = 10;
		private static final long FLASH_MS = 700;
		private static final String TAG = "[Coffee] ";

		private int first;
		private History.@Nullable Entry flashed;
		private long flashAt;
		private String flashText = "";

		private int rows() {
			return Math.max(1, (height - 4) / ROW_H);
		}

		/** x where the sender's name starts and ends on a row, for hover and clicks. */
		private int sourceX(History.Entry e) {
			return x + 6 + Draw.width(time(e)) + 6 + Draw.width(TAG);
		}

		private static String time(History.Entry e) {
			return String.format(Locale.ROOT, "%tT", e.at());
		}

		@Override
		protected void draw(Ui ui) {
			view.refresh();
			Theme t = ui.theme;
			List<History.Entry> lines = view.shown;
			Draw.panel(ui.g, t, x, y, width, height);
			if (lines.isEmpty()) {
				String empty = view.total == 0 ? "Nothing yet. Module messages, Notifier reports and errors show up here."
					: "No lines match the filter";
				Draw.textCentered(ui.g, empty, x + width / 2, y + height / 2 - 4, t.dimText);
				return;
			}
			int rows = rows();
			first = Math.max(0, Math.min(first, lines.size() - rows));
			for (int i = 0; i < rows && first + i < lines.size(); i++) {
				History.Entry e = lines.get(first + i);
				int ry = y + 4 + i * ROW_H;
				boolean over = ui.hoverAllowed && ui.mouseX >= x && ui.mouseX < x + width && ui.mouseY >= ry - 2 && ui.mouseY < ry + ROW_H - 2;
				long sinceFlash = ui.timeMs - flashAt;
				if (e == flashed && sinceFlash < FLASH_MS) {
					Draw.rect(ui.g, x + 1, ry - 2, width - 2, ROW_H, t.accent((int) (0x50 * (1 - sinceFlash / (float) FLASH_MS))));
				} else if (over) {
					Draw.rect(ui.g, x + 1, ry - 2, width - 2, ROW_H, t.accent(0x1C));
				}
				boolean error = e.kind() == History.Kind.ERROR;
				if (error) Draw.rect(ui.g, x + 1, ry - 2, 1, ROW_H, Colors.withAlpha(t.error, 0xB0));
				int tx = x + 6;
				String time = time(e);
				Draw.text(ui.g, time, tx, ry, t.dimText);
				tx += Draw.width(time) + 6;
				Draw.text(ui.g, TAG, tx, ry, t.lightAccent());
				tx += Draw.width(TAG);
				String source = e.source();
				boolean overSource = over && ui.mouseX >= tx && ui.mouseX < tx + Draw.width(source);
				Draw.text(ui.g, source, tx, ry, overSource ? t.lightAccent() : 0xFFFFFFFF);
				if (overSource) Draw.rect(ui.g, tx, ry + 9, Draw.width(source), 1, t.lightAccent());
				tx += Draw.width(source + " ");
				String text = e.text();
				int repeats = error && e.key() != null ? ErrorGuard.count(e.key()) : 0;
				String suffix = repeats > 1 ? " ×" + repeats : "";
				int textW = x + width - tx - 6 - Draw.width(suffix);
				String shown = Draw.trim(text, textW);
				Draw.text(ui.g, shown, tx, ry, error ? t.error : t.text);
				if (!suffix.isEmpty()) Draw.text(ui.g, suffix, tx + Draw.width(shown), ry, t.dimText);
				if (over) ui.tooltip(tooltip(e, overSource, !shown.equals(text), repeats, ui.timeMs - flashAt < FLASH_MS && e == flashed));
			}
		}

		private List<String> tooltip(History.Entry e, boolean overSource, boolean trimmed, int repeats, boolean flashing) {
			List<String> tip = new ArrayList<>();
			if (overSource) {
				tip.add(FILTER.source == null ? "Click: show only " + e.source() : "Already showing only " + e.source());
				return tip;
			}
			if (trimmed) tip.addAll(wrap(e.text(), 300));
			if (e.detail() != null) {
				String[] trace = e.detail().split("\n");
				for (int i = 0; i < Math.min(TRACE_TIP_LINES, trace.length); i++) tip.add(Draw.trim(trace[i], 360));
				if (trace.length > TRACE_TIP_LINES) tip.add("... " + (trace.length - TRACE_TIP_LINES) + " more lines");
				if (repeats > 1) tip.add("Failed " + repeats + " times; only the first is logged");
			}
			tip.add(flashing ? flashText : e.detail() != null ? "Click: copy line and stack trace" : "Click: copy line");
			return tip;
		}

		private static List<String> wrap(String s, int width) {
			List<String> out = new ArrayList<>();
			String rest = s;
			while (!rest.isEmpty() && out.size() < 12) {
				String part = Draw.substringByWidth(rest, width);
				if (part.isEmpty()) break;
				out.add(part);
				rest = rest.substring(part.length());
			}
			return out;
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != LEFT || !contains(mx, my)) return false;
			int row = (int) ((my - y - 2) / ROW_H);
			int index = first + row;
			if (row < 0 || row >= rows() || index >= view.shown.size()) return true;
			History.Entry e = view.shown.get(index);
			int sx = sourceX(e);
			if (mx >= sx && mx < sx + Draw.width(e.source())) {
				FILTER.source = e.source();
				FILTER.changed();
				first = 0;
				return true;
			}
			String line = time(e) + " " + TAG + e.source() + " " + e.text();
			if (e.detail() != null) line += "\n" + e.detail();
			Minecraft.getInstance().keyboardHandler.setClipboard(line);
			flashed = e;
			flashAt = System.currentTimeMillis();
			flashText = e.detail() != null ? "Copied line and stack trace" : "Copied";
			return true;
		}

		@Override
		public boolean mouseScrolled(double mx, double my, double amount) {
			if (!contains(mx, my)) return false;
			first = Math.max(0, first - (int) Math.signum(amount) * WHEEL_ROWS);
			return true;
		}
	}
}
