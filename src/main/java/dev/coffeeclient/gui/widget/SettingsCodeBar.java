package dev.coffeeclient.gui.widget;

import dev.coffeeclient.config.ModuleCode;
import dev.coffeeclient.gui.Draw;
import dev.coffeeclient.gui.Ui;
import dev.coffeeclient.gui.theme.Theme;
import dev.coffeeclient.module.Module;
import dev.coffeeclient.util.Colors;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Copy / Paste (and Undo after a paste) for a module's settings code ({@link ModuleCode}), shown at the end
 * of its settings. What the last click did shows on the right for a few seconds.
 */
public class SettingsCodeBar extends Widget {
	public static final int HEIGHT = 12;
	private static final int GAP = 3;
	private static final long STATUS_MS = 3500;

	private record Action(String label, Supplier<ModuleCode.Result> run, String tip) {
	}

	private final Module module;
	/** Rebuilds what the bar shows after a paste (the inline rows read their settings live, so most callers need none). */
	private final Runnable afterChange;
	private ModuleCode.Result status;
	private long statusAt;

	public SettingsCodeBar(Module module, Runnable afterChange) {
		this.module = module;
		this.afterChange = afterChange;
		this.height = HEIGHT;
	}

	private List<Action> actions() {
		List<Action> list = new ArrayList<>(3);
		list.add(new Action("Copy", () -> ModuleCode.copy(module), "Copy this module's settings as a code to share"));
		list.add(new Action("Paste", () -> ModuleCode.paste(module), "Set this module from a code on the clipboard (settings not in it go back to default)"));
		if (ModuleCode.canUndo(module)) list.add(new Action("Undo", () -> ModuleCode.undo(module), "Put the settings back as they were before the paste"));
		return list;
	}

	private static int buttonWidth(Action a) {
		return Draw.width(a.label()) + 8;
	}

	@Override
	protected void draw(Ui ui) {
		Theme t = ui.theme;
		int bx = x + 6;
		int by = y + 1;
		int bh = height - 2;
		for (Action a : actions()) {
			int w = buttonWidth(a);
			boolean over = ui.hoverAllowed && ui.mouseX >= bx && ui.mouseX < bx + w && ui.mouseY >= y && ui.mouseY < y + height;
			Draw.box(ui.g, bx, by, w, bh, over ? t.accent(0x30) : Colors.withAlpha(t.control, 0x90), over ? t.accent : t.border);
			Draw.text(ui.g, a.label(), bx + 4, by + (bh - 8) / 2, over ? t.strongText() : t.text);
			if (over) ui.tooltip(a.tip());
			bx += w + GAP;
		}
		if (status != null && ui.timeMs - statusAt < STATUS_MS) {
			int room = x + width - bx - 4;
			if (room > 12) Draw.text(ui.g, Draw.trim(status.message(), room), bx + 2, by + (bh - 8) / 2, status.ok() ? t.dimText : t.error);
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button != LEFT || my < y || my >= y + height) return false;
		int bx = x + 6;
		for (Action a : actions()) {
			int w = buttonWidth(a);
			if (mx >= bx && mx < bx + w) {
				status = a.run().get();
				statusAt = System.currentTimeMillis();
				if (status.ok() && !a.label().equals("Copy")) afterChange.run();
				return true;
			}
			bx += w + GAP;
		}
		return true;
	}
}
