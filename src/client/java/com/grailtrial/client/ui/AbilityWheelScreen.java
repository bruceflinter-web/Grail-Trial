package com.grailtrial.client.ui;

import com.grailtrial.client.ClientState;
import com.grailtrial.client.CastHelper;
import com.grailtrial.client.Inp;
import com.grailtrial.client.Keys;
import com.grailtrial.data.Ability;
import com.grailtrial.data.Servant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * The ability wheel. Press the wheel key (default R) to open it, then either click a slice,
 * press the slice's number key, or press the wheel key again / Esc to cancel.
 * The ring segments are precomputed pixel runs, so this only uses basic fill() calls.
 */
public class AbilityWheelScreen extends Screen {
	private static final int R_IN = 44;
	private static final int R_OUT = 104;
	private static final double GAP = 0.04;

	private final Servant servant;
	private final long openMs = System.currentTimeMillis();
	private final int n;
	private final int[][][] slices;
	private final int[][] disc;
	private final int[][] rimInner;
	private final int[][] rimOuter;
	private final float[] hoverLerp;
	private long lastFrameMs = System.currentTimeMillis();
	private int hovered = -1;

	public AbilityWheelScreen(Servant servant) {
		super(Component.literal("Ability Wheel"));
		this.servant = servant;
		this.n = servant.abilities().size();
		this.slices = new int[n][][];
		this.hoverLerp = new float[n];
		double step = Math.PI * 2 / n;
		for (int i = 0; i < n; i++) {
			double center = -Math.PI / 2 + i * step;
			slices[i] = Gfx.ring(R_IN, R_OUT, center, step / 2 - GAP);
		}
		this.disc = Gfx.ring(0, R_IN - 7, 0, Math.PI + 1);
		this.rimInner = Gfx.ring(R_IN - 4, R_IN - 3, 0, Math.PI + 1);
		this.rimOuter = Gfx.ring(R_OUT + 7, R_OUT + 8, 0, Math.PI + 1);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/* ------------------------------------ input ------------------------------------ */

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int btn = Inp.button(event);
		if (btn == 0) {
			int idx = sliceAt(Inp.x(event), Inp.y(event));
			if (idx >= 0) {
				fire(idx);
				return true;
			}
		} else if (btn == 1) {
			onClose();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (Keys.WHEEL.matches(event)) {
			onClose();
			return true;
		}
		int key = Inp.key(event);
		for (int i = 0; i < n && i < Keys.WHEEL_NUMBERS.length; i++) {
			if (key == Keys.WHEEL_NUMBERS[i]) {
				fire(i);
				return true;
			}
		}
		return super.keyPressed(event);
	}

	private void fire(int slot) {
		if (ClientState.cdFraction(slot) > 0f) return; // still cooling down; stay open
		CastHelper.cast(slot);
		Minecraft.getInstance().gui.setScreen(null);
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().gui.setScreen(null);
	}

	private int centerY() {
		return height / 2 - 6;
	}

	private int sliceAt(double mx, double my) {
		double dx = mx - width / 2.0;
		double dy = my - centerY();
		double r = Math.sqrt(dx * dx + dy * dy);
		if (r < R_IN - 4 || r > R_OUT + 16) return -1;
		double a = Math.atan2(dy, dx) + Math.PI / 2;
		a = ((a % (Math.PI * 2)) + Math.PI * 2) % (Math.PI * 2);
		double step = Math.PI * 2 / n;
		return (int) Math.round(a / step) % n;
	}

	/* ----------------------------------- rendering ----------------------------------- */

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		long now = System.currentTimeMillis();
		float dt = Math.min(0.1f, (now - lastFrameMs) / 1000f);
		lastFrameMs = now;
		float open = Gfx.ease((now - openMs) / 240f);
		int cx = width / 2;
		int cy = centerY();
		int alphaBase = (int) (255 * open);

		// soft dim with a coloured vignette from the servant's class colour
		g.fill(0, 0, width, height, Gfx.argb((int) (120 * open), 0x04050C));
		g.fillGradient(0, 0, width, height / 3, Gfx.argb((int) (60 * open), servant.color()), 0x00000000);
		g.fillGradient(0, height * 2 / 3, width, height, 0x00000000, Gfx.argb((int) (60 * open), servant.color()));

		hovered = sliceAt(mouseX, mouseY);

		// rim: static rings plus a ring of rotating dots
		Gfx.runs(g, rimInner, cx, cy, 0, 0, Gfx.argb((int) (140 * open), servant.color()));
		Gfx.runs(g, rimOuter, cx, cy, 0, 0, Gfx.argb((int) (110 * open), Gfx.GOLD));
		double spin = now * 0.0006;
		for (int i = 0; i < 36; i++) {
			double a = spin + i * Math.PI * 2 / 36;
			int px = cx + (int) Math.round(Math.cos(a) * (R_OUT + 13));
			int py = cy + (int) Math.round(Math.sin(a) * (R_OUT + 13));
			int al = (int) ((i % 3 == 0 ? 220 : 90) * open);
			g.fill(px, py, px + 2, py + 2, Gfx.argb(al, i % 3 == 0 ? Gfx.GOLD : servant.color()));
		}

		// slices
		double step = Math.PI * 2 / n;
		for (int i = 0; i < n; i++) {
			Ability ab = servant.abilities().get(i);
			float target = i == hovered ? 1f : 0f;
			hoverLerp[i] += (target - hoverLerp[i]) * Math.min(1f, dt * 14f);
			double mid = -Math.PI / 2 + i * step;
			float push = (1 - open) * -26f + hoverLerp[i] * 7f;
			int ox = (int) Math.round(Math.cos(mid) * push);
			int oy = (int) Math.round(Math.sin(mid) * push);

			float cd = ClientState.cdFraction(i);
			int base = Gfx.mix(0x141A2C, ab.color(), 0.10f + 0.50f * hoverLerp[i]);
			int fillA = (int) ((190 + 45 * hoverLerp[i]) * open);
			Gfx.runs(g, slices[i], cx, cy, ox, oy, Gfx.argb(fillA, base));
			if (cd > 0f) Gfx.runs(g, slices[i], cx, cy, ox, oy, Gfx.argb((int) (120 * open), 0x000000));

			// icon plate at mid radius
			double mr = (R_IN + R_OUT) / 2.0;
			int ix = cx + ox + (int) Math.round(Math.cos(mid) * mr);
			int iy = cy + oy + (int) Math.round(Math.sin(mid) * mr);
			int half = 16;
			g.fill(ix - half - 1, iy - half - 1, ix + half + 1, iy + half + 1, Gfx.argb((int) (230 * open), 0x0A0D18));
			Gfx.tex(g, Gfx.abilityIcon(ab.id(), false), ix - half, iy - half, 32);
			if (cd > 0f) {
				g.fill(ix - half, iy - half, ix + half, iy + half, Gfx.argb((int) (140 * open), 0x000000));
				Gfx.centered(g, font, Gfx.secs(ClientState.cdSeconds(i)), ix, iy - font.lineHeight / 2 + 1,
						Gfx.argb(alphaBase, 0xFFFFFF), true);
			}
			if (i == hovered) g.outline(ix - half - 2, iy - half - 2, half * 2 + 4, half * 2 + 4, Gfx.argb(alphaBase, 0xFFFFFF));

			// slot number near the outer edge
			double nr = R_OUT - 8;
			int nx = cx + ox + (int) Math.round(Math.cos(mid) * nr);
			int ny = cy + oy + (int) Math.round(Math.sin(mid) * nr);
			Gfx.centered(g, font, String.valueOf(i + 1), nx, ny - font.lineHeight / 2 + 1,
					Gfx.argb((int) (170 * open), 0xE9D7A0), false);
		}

		// centre disc
		Gfx.runs(g, disc, cx, cy, 0, 0, Gfx.argb((int) (235 * open), 0x0A0D18));
		String cls = servant.cls().label.toUpperCase() + (servant.isBase() ? "" : " - " + servant.form().toUpperCase());
		cls = Gfx.fit(font, cls, R_IN * 2 - 14);
		String first = servant.name().split(" ")[0];
		if (hovered >= 0) {
			Ability h = servant.abilities().get(hovered);
			Gfx.centered(g, font, "[" + (hovered + 1) + "]", cx, cy - 12, Gfx.argb(alphaBase, h.color()), true);
			double cd = ClientState.cdSeconds(hovered);
			String sub = cd > 0 ? Gfx.secs(cd) + "s" : "READY";
			Gfx.centered(g, font, sub, cx, cy + 2, Gfx.argb(alphaBase, cd > 0 ? 0xFF9A9A : 0x9CFFB0), false);
		} else {
			Gfx.centered(g, font, Gfx.fit(font, first, R_IN * 2 - 18), cx, cy - 12, Gfx.argb(alphaBase, 0xFFFFFF), true);
			Gfx.centered(g, font, cls, cx, cy + 2, Gfx.argb(alphaBase, servant.color()), false);
		}

		// description card under the wheel
		int cardW = 260;
		int cardH = 56;
		int cardX = cx - cardW / 2;
		int cardY = cy + R_OUT + 24;
		if (cardY + cardH > height - 4) cardY = height - cardH - 4;
		int slide = (int) ((1 - open) * 14);
		if (hovered >= 0) {
			Ability h = servant.abilities().get(hovered);
			Gfx.panel(g, cardX, cardY + slide, cardW, cardH, Gfx.argb((int) (235 * open), Gfx.PANEL), Gfx.argb(alphaBase, h.color()));
			Gfx.rect(g, cardX + 1, cardY + slide + 1, 3, cardH - 2, Gfx.argb(alphaBase, h.color()));
			Gfx.text(g, font, h.name(), cardX + 10, cardY + slide + 6, Gfx.argb(alphaBase, 0xFFFFFF), true);
			Gfx.right(g, font, "CD " + (h.cooldownTicks() / 20) + "s", cardX + cardW - 8, cardY + slide + 6,
					Gfx.argb(alphaBase, Gfx.MUTED), false);
			List<String> lines = Gfx.wrap(font, h.desc(), cardW - 20);
			for (int i = 0; i < Math.min(3, lines.size()); i++) {
				Gfx.text(g, font, lines.get(i), cardX + 10, cardY + slide + 20 + i * 10,
						Gfx.argb(alphaBase, 0xC9D0E0), false);
			}
		} else {
			Gfx.centered(g, font, servant.name() + "  -  " + servant.title(), cx, cardY + slide + 6,
					Gfx.argb(alphaBase, 0xFFFFFF), true);
			Gfx.centered(g, font, "Click a slice or press its number", cx, cardY + slide + 22,
					Gfx.argb(alphaBase, Gfx.MUTED), false);
		}
	}
}
