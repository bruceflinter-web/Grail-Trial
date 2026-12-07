package com.grailtrial.client.ui;

import com.grailtrial.client.CastHelper;
import com.grailtrial.client.ClientState;
import com.grailtrial.client.Keys;
import com.grailtrial.client.Inp;
import com.grailtrial.data.Ability;
import com.grailtrial.data.Servant;
import com.grailtrial.data.ServantClass;
import com.grailtrial.data.Servants;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The Holy Grail screen. Left: class tabs. Middle: scrollable Servant list. Right: details and the full ability
 * list of whoever is highlighted. Everything is drawn by hand (no vanilla widgets) so it can be fully animated.
 */
public class ServantSelectScreen extends Screen {
	private static final int CARD_H = 34;
	private static final int CARD_GAP = 4;

	private final long openMs = System.currentTimeMillis();
	private long lastFrameMs = openMs;

	private ServantClass filter = null; // null = all
	private Servant selected;
	private int listScroll = 0;
	private int detailScroll = 0;
	private int listContentH = 0;
	private int detailContentH = 0;
	private long lastClickMs = 0;
	private String lastClickId = "";

	private final float[] cardHover = new float[Servants.ALL.size()];
	/** Class tabs: only classes that have a base Servant in the picker. */
	private static final ServantClass[] TABS = java.util.Arrays.stream(ServantClass.values()).filter(c -> c != ServantClass.AVENGER).toArray(ServantClass[]::new);

	private final float[] tabHover = new float[TABS.length + 1];
	private float bindHover = 0f;
	private float closeHover = 0f;

	// layout (recomputed every frame)
	private int px, py, pw, ph, tabX, tabW, listX, listW, detX, detW, bodyY, bodyH;
	private int bindX, bindY, bindW, btnH, closeX, closeW;

	public ServantSelectScreen() {
		super(Component.literal("Holy Grail"));
		Servant current = ClientState.servant();
		this.selected = current != null ? Servants.get(current.group()) : Servants.PICKABLE.get(0);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/* ------------------------------------ layout ------------------------------------ */

	private void layout() {
		pw = Math.min(width - 16, 580);
		ph = Math.min(height - 16, 330);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		tabX = px + 8;
		tabW = 72;
		listX = tabX + tabW + 8;
		listW = 158;
		detX = listX + listW + 8;
		detW = px + pw - 8 - detX;
		bodyY = py + 34;
		bodyH = ph - 34 - 34;
		btnH = 20;
		bindW = 118;
		closeW = 64;
		closeX = px + pw - 8 - closeW;
		bindX = closeX - 6 - bindW;
		bindY = py + ph - 8 - btnH;
	}

	private List<Servant> visible() {
		List<Servant> out = new ArrayList<>();
		for (Servant s : Servants.PICKABLE) if (filter == null || s.cls() == filter) out.add(s);
		return out;
	}

	private static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	/* ------------------------------------- input ------------------------------------- */

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		layout();
		double mx = Inp.x(event);
		double my = Inp.y(event);
		if (Inp.button(event) != 0) return super.mouseClicked(event, doubleClick);

		// class tabs
		for (int i = 0; i <= TABS.length; i++) {
			if (in(mx, my, tabX, bodyY + i * 22, tabW, 20)) {
				filter = i == 0 ? null : TABS[i - 1];
				listScroll = 0;
				List<Servant> vis = visible();
				if (!vis.contains(selected) && !vis.isEmpty()) {
					selected = vis.get(0);
					detailScroll = 0;
				}
				return true;
			}
		}

		// cards
		if (in(mx, my, listX, bodyY, listW, bodyH)) {
			List<Servant> vis = visible();
			int idx = (int) ((my - bodyY - 4 + listScroll) / (CARD_H + CARD_GAP));
			if (idx >= 0 && idx < vis.size()) {
				Servant s = vis.get(idx);
				long now = System.currentTimeMillis();
				boolean dbl = s.id().equals(lastClickId) && now - lastClickMs < 380;
				lastClickId = s.id();
				lastClickMs = now;
				if (selected != s) detailScroll = 0;
				selected = s;
				if (dbl) bind();
				return true;
			}
		}

		if (in(mx, my, bindX, bindY, bindW, btnH)) {
			bind();
			return true;
		}
		if (in(mx, my, closeX, bindY, closeW, btnH)) {
			onClose();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		layout();
		int delta = (int) Math.round(-scrollY * 22);
		if (in(mouseX, mouseY, listX, bodyY, listW, bodyH)) {
			listScroll = clampScroll(listScroll + delta, listContentH, bodyH);
			return true;
		}
		if (in(mouseX, mouseY, detX, bodyY, detW, bodyH)) {
			detailScroll = clampScroll(detailScroll + delta, detailContentH, bodyH);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private static int clampScroll(int v, int content, int view) {
		return Math.max(0, Math.min(v, Math.max(0, content - view)));
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = Inp.key(event);
		if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
			bind();
			return true;
		}
		List<Servant> vis = visible();
		int idx = vis.indexOf(selected);
		if (key == InputConstants.KEY_DOWN && idx >= 0 && idx < vis.size() - 1) {
			selected = vis.get(idx + 1);
			detailScroll = 0;
			return true;
		}
		if (key == InputConstants.KEY_UP && idx > 0) {
			selected = vis.get(idx - 1);
			detailScroll = 0;
			return true;
		}
		return super.keyPressed(event);
	}

	private void bind() {
		if (selected == null) return;
		CastHelper.bind(selected.id());
		Minecraft.getInstance().gui.setScreen(null);
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().gui.setScreen(null);
	}

	/* ----------------------------------- rendering ----------------------------------- */

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		layout();
		long now = System.currentTimeMillis();
		float dt = Math.min(0.1f, (now - lastFrameMs) / 1000f);
		lastFrameMs = now;
		float open = Gfx.ease((now - openMs) / 300f);
		int a255 = (int) (255 * open);
		int slide = (int) ((1 - open) * 18);

		int accent = selected.color();

		// backdrop
		g.fill(0, 0, width, height, Gfx.argb((int) (170 * open), 0x03040A));
		g.fillGradient(0, 0, width, height / 2, Gfx.argb((int) (70 * open), accent), 0x00000000);
		drawMotes(g, now, open, accent);

		int y0 = py + slide;
		Gfx.panel(g, px, y0, pw, ph, Gfx.argb((int) (238 * open), 0x0E1220), Gfx.argb(a255, 0x8A7A3C));
		Gfx.frame(g, px + 3, y0 + 3, pw - 6, ph - 6, Gfx.argb((int) (70 * open), Gfx.GOLD));

		// header with shimmering title
		String title = "THE  HOLY  GRAIL";
		int tw = Gfx.spacedWidth(font, title, 2);
		int tx = px + pw / 2 - tw / 2;
		int cursor = tx;
		for (int i = 0; i < title.length(); i++) {
			String ch = String.valueOf(title.charAt(i));
			double wave = 0.5 + 0.5 * Math.sin(now * 0.004 - i * 0.55);
			int col = Gfx.mix(0xB8962E, 0xFFF3C4, (float) wave);
			g.text(font, ch, cursor, y0 + 8, Gfx.argb(a255, col), true);
			cursor += font.width(ch) + 2;
		}
		Gfx.centered(g, font, "Choose a Servant", px + pw / 2, y0 + 20, Gfx.argb((int) (170 * open), Gfx.MUTED), false);
		Gfx.rect(g, px + 10, y0 + 31, pw - 20, 1, Gfx.argb((int) (90 * open), Gfx.GOLD));

		int by = bodyY + slide;

		drawTabs(g, mouseX, mouseY, dt, open, by);
		drawList(g, mouseX, mouseY, dt, open, by, now);
		drawDetails(g, open, by, now);
		drawFooter(g, mouseX, mouseY, dt, open, y0);
	}

	private void drawTabs(GuiGraphicsExtractor g, int mx, int my, float dt, float open, int by) {
		ServantClass[] cls = TABS;
		for (int i = 0; i <= cls.length; i++) {
			int y = by + i * 22;
			boolean active = i == 0 ? filter == null : filter == cls[i - 1];
			int color = i == 0 ? Gfx.GOLD : cls[i - 1].color;
			boolean hov = in(mx, my, tabX, y - (by - bodyY), tabW, 20);
			tabHover[i] += ((hov ? 1f : 0f) - tabHover[i]) * Math.min(1f, dt * 14f);
			int bg = Gfx.mix(0x161B2E, color, active ? 0.30f : 0.14f * tabHover[i]);
			Gfx.rect(g, tabX, y, tabW, 20, Gfx.argb((int) (230 * open), bg));
			Gfx.rect(g, tabX, y, active ? 4 : 2, 20, Gfx.argb((int) (255 * open), color));
			String label = i == 0 ? "All" : cls[i - 1].label;
			Gfx.text(g, font, label, tabX + 10, y + 6, Gfx.argb((int) (255 * open), active ? 0xFFFFFF : 0xC0C7D8), active);
		}
	}

	private void drawList(GuiGraphicsExtractor g, int mx, int my, float dt, float open, int by, long now) {
		List<Servant> vis = visible();
		listContentH = vis.size() * (CARD_H + CARD_GAP) + 4;
		listScroll = clampScroll(listScroll, listContentH, bodyH);

		Gfx.rect(g, listX, by, listW, bodyH, Gfx.argb((int) (140 * open), 0x080A14));
		g.enableScissor(listX, by, listX + listW, by + bodyH);
		for (int i = 0; i < vis.size(); i++) {
			Servant s = vis.get(i);
			int y = by + 4 + i * (CARD_H + CARD_GAP) - listScroll;
			if (y + CARD_H < by || y > by + bodyH) continue;
			int gi = Servants.ALL.indexOf(s);
			boolean hov = in(mx, my, listX, y, listW, CARD_H) && in(mx, my, listX, bodyY, listW, bodyH);
			cardHover[gi] += ((hov ? 1f : 0f) - cardHover[gi]) * Math.min(1f, dt * 14f);
			boolean sel = s == selected;

			int bg = Gfx.mix(0x151A2C, s.color(), sel ? 0.30f : 0.16f * cardHover[gi]);
			int cx = listX + 4 + (int) (cardHover[gi] * 3);
			int cw = listW - 8 - (int) (cardHover[gi] * 3);
			Gfx.rect(g, cx, y, cw, CARD_H, Gfx.argb((int) (235 * open), bg));
			float pulse = sel ? (float) (0.7 + 0.3 * Math.sin(now * 0.006)) : 0.6f;
			Gfx.rect(g, cx, y, 4, CARD_H, Gfx.argb((int) (255 * pulse * open), s.color()));
			if (sel) Gfx.frame(g, cx, y, cw, CARD_H, Gfx.argb((int) (170 * open), s.color()));

			Gfx.tex(g, Gfx.servantIcon(s.id(), false), cx + 8, y + 1, 32);
			Gfx.text(g, font, Gfx.fit(font, s.name(), cw - 80), cx + 46, y + 6, Gfx.argb((int) (255 * open), 0xFFFFFF), true);
			Gfx.text(g, font, Gfx.fit(font, s.title(), cw - 54), cx + 46, y + 19, Gfx.argb((int) (255 * open), Gfx.MUTED), false);
			Gfx.right(g, font, s.cls().abbr, cx + cw - 6, y + 6, Gfx.argb((int) (230 * open), s.color()), false);
			if (s.id().equals(ClientState.servantId)) {
				Gfx.right(g, font, "BOUND", cx + cw - 6, y + 19, Gfx.argb((int) (230 * open), 0x9CFFB0), false);
			}
		}
		g.disableScissor();
		drawScrollbar(g, listX + listW - 3, by, bodyH, listScroll, listContentH, open);
	}

	private void drawDetails(GuiGraphicsExtractor g, float open, int by, long now) {
		Servant s = selected;
		Gfx.rect(g, detX, by, detW, bodyH, Gfx.argb((int) (140 * open), 0x080A14));
		g.enableScissor(detX, by, detX + detW, by + bodyH);

		int x = detX + 10;
		int w = detW - 20;
		int y = by + 8 - detailScroll;
		int a = (int) (255 * open);

		Gfx.text(g, font, s.name(), x, y, Gfx.argb(a, s.color()), true);
		y += 12;
		Gfx.text(g, font, s.title(), x, y, Gfx.argb(a, 0xE0E4F0), false);
		y += 14;

		String chip = s.cls().label.toUpperCase();
		int chipW = font.width(chip) + 12;
		Gfx.rect(g, x, y, chipW, 12, Gfx.argb((int) (70 * open), s.color()));
		Gfx.frame(g, x, y, chipW, 12, Gfx.argb(a, s.color()));
		Gfx.text(g, font, chip, x + 6, y + 2, Gfx.argb(a, 0xFFFFFF), false);
		y += 20;

		for (String line : Gfx.wrap(font, s.flavor(), w)) {
			Gfx.text(g, font, line, x, y, Gfx.argb(a, 0x8E97AD), false);
			y += 10;
		}
		java.util.List<Servant> forms = Servants.formsOf(s.group());
		if (forms.size() > 1) {
			StringBuilder sb = new StringBuilder("FORMS: ");
			for (int fi = 0; fi < forms.size(); fi++) sb.append(fi == 0 ? "" : " / ").append(forms.get(fi).form());
			for (String line : Gfx.wrap(font, sb.toString(), w)) {
				Gfx.text(g, font, line, x, y, Gfx.argb(a, Gfx.GOLD), false);
				y += 10;
			}
			Gfx.text(g, font, "Cycle in-game with " + Keys.VARIANT_CYCLE.getTranslatedKeyMessage().getString() + ", hold "
					+ Keys.VARIANT_WHEEL.getTranslatedKeyMessage().getString() + " for the form wheel.", x, y, Gfx.argb(a, 0x8E97AD), false);
			y += 10;
		}
		y += 6;
		Gfx.rect(g, x, y, w, 1, Gfx.argb((int) (100 * open), Gfx.GOLD));
		y += 7;
		Gfx.text(g, font, "ABILITIES  (" + s.abilities().size() + ")", x, y, Gfx.argb(a, Gfx.GOLD), false);
		y += 14;

		for (int i = 0; i < s.abilities().size(); i++) {
			Ability ab = s.abilities().get(i);
			Gfx.tex(g, Gfx.abilityIcon(ab.id(), false), x, y, 32);
			int tx = x + 38;
			Gfx.text(g, font, (i + 1) + ". " + ab.name(), tx, y + 1, Gfx.argb(a, 0xFFFFFF), true);
			Gfx.right(g, font, (ab.cooldownTicks() / 20) + "s", x + w, y + 1, Gfx.argb(a, Gfx.MUTED), false);
			int ly = y + 12;
			for (String line : Gfx.wrap(font, ab.desc(), w - 44)) {
				Gfx.text(g, font, line, tx, ly, Gfx.argb(a, 0xA9B1C6), false);
				ly += 10;
			}
			y = Math.max(y + 34, ly) + 6;
		}
		Gfx.text(g, font, "Rebind keys in Options > Controls.", x, y + 2, Gfx.argb((int) (160 * open), 0x7E879C), false);
		y += 18;

		detailContentH = y + detailScroll - by;
		g.disableScissor();
		detailScroll = clampScroll(detailScroll, detailContentH, bodyH);
		drawScrollbar(g, detX + detW - 3, by, bodyH, detailScroll, detailContentH, open);
	}

	private void drawScrollbar(GuiGraphicsExtractor g, int x, int y, int h, int scroll, int content, float open) {
		if (content <= h) return;
		int barH = Math.max(16, h * h / content);
		int barY = y + (int) ((h - barH) * (scroll / (float) (content - h)));
		Gfx.rect(g, x, y, 2, h, Gfx.argb((int) (40 * open), 0xFFFFFF));
		Gfx.rect(g, x, barY, 2, barH, Gfx.argb((int) (200 * open), Gfx.GOLD));
	}

	private void drawFooter(GuiGraphicsExtractor g, int mx, int my, float dt, float open, int y0) {
		int slide = y0 - py;
		int by = bindY + slide;
		boolean bHov = in(mx, my, bindX, bindY, bindW, btnH);
		boolean cHov = in(mx, my, closeX, bindY, closeW, btnH);
		bindHover += ((bHov ? 1f : 0f) - bindHover) * Math.min(1f, dt * 14f);
		closeHover += ((cHov ? 1f : 0f) - closeHover) * Math.min(1f, dt * 14f);

		int a = (int) (255 * open);
		int bg = Gfx.mix(0x2A2410, selected.color(), 0.20f + 0.45f * bindHover);
		Gfx.rect(g, bindX, by, bindW, btnH, Gfx.argb((int) (240 * open), bg));
		Gfx.frame(g, bindX, by, bindW, btnH, Gfx.argb(a, Gfx.GOLD));
		Gfx.centered(g, font, "Bind " + Gfx.fit(font, selected.name().split(" ")[0], bindW - 40),
				bindX + bindW / 2, by + 6, Gfx.argb(a, 0xFFFFFF), true);

		int cbg = Gfx.mix(0x1A1D2C, 0x555B70, closeHover);
		Gfx.rect(g, closeX, by, closeW, btnH, Gfx.argb((int) (240 * open), cbg));
		Gfx.frame(g, closeX, by, closeW, btnH, Gfx.argb((int) (200 * open), 0x6C738A));
		Gfx.centered(g, font, "Close", closeX + closeW / 2, by + 6, Gfx.argb(a, 0xD5DAE8), false);

		Gfx.text(g, font, "Double-click or Enter to bind", px + 10, by + 6, Gfx.argb((int) (150 * open), 0x7E879C), false);
	}

	/** Slow golden motes drifting upward behind the panel. */
	private void drawMotes(GuiGraphicsExtractor g, long now, float open, int accent) {
		for (int i = 0; i < 34; i++) {
			double seed = i * 12.9898;
			double fx = frac(Math.sin(seed) * 43758.5453);
			double speed = 0.012 + 0.02 * frac(Math.sin(seed * 1.7) * 9631.1);
			double fy = 1.0 - frac(frac(Math.sin(seed * 2.3) * 7919.7) + now * speed * 0.001);
			int x = (int) (fx * width + Math.sin(now * 0.001 + i) * 8);
			int y = (int) (fy * height);
			double tw = 0.5 + 0.5 * Math.sin(now * 0.004 + i * 1.3);
			int size = i % 5 == 0 ? 2 : 1;
			int col = i % 3 == 0 ? accent : Gfx.GOLD;
			g.fill(x, y, x + size, y + size, Gfx.argb((int) ((40 + 140 * tw) * open), col));
		}
	}

	private static double frac(double v) {
		return v - Math.floor(v);
	}
}
