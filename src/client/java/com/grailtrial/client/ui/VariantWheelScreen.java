package com.grailtrial.client.ui;

import com.grailtrial.client.CastHelper;
import com.grailtrial.client.ClientState;
import com.grailtrial.client.Inp;
import com.grailtrial.client.Keys;
import com.grailtrial.data.Servant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * The form wheel. Hold the form-wheel key (default H) to show it, move the mouse towards a form and let go to
 * transform. Clicking a slice works too, and Esc / right-click cancels.
 */
public class VariantWheelScreen extends Screen {
	private static final int R_IN = 40;
	private static final int R_OUT = 100;
	private static final double GAP = 0.05;

	private final List<Servant> forms;
	private final Servant current;
	private final long openMs = System.currentTimeMillis();
	private final int n;
	private final int[][][] slices;
	private final int[][] disc;
	private final int[][] rimOuter;
	private final float[] hoverLerp;
	private long lastFrameMs = System.currentTimeMillis();
	private int hovered = -1;

	public VariantWheelScreen(List<Servant> forms, Servant current) {
		super(Component.literal("Form Wheel"));
		this.forms = forms;
		this.current = current;
		this.n = forms.size();
		this.slices = new int[n][][];
		this.hoverLerp = new float[n];
		double step = Math.PI * 2 / n;
		for (int i = 0; i < n; i++) slices[i] = Gfx.ring(R_IN, R_OUT, -Math.PI / 2 + i * step, step / 2 - GAP);
		this.disc = Gfx.ring(0, R_IN - 7, 0, Math.PI + 1);
		this.rimOuter = Gfx.ring(R_OUT + 7, R_OUT + 8, 0, Math.PI + 1);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private int centerY() {
		return height / 2 - 4;
	}

	private int sliceAt(double mx, double my) {
		double dx = mx - width / 2.0;
		double dy = my - centerY();
		double r = Math.sqrt(dx * dx + dy * dy);
		if (r < R_IN - 6) return -1;
		double a = Math.atan2(dy, dx) + Math.PI / 2;
		a = ((a % (Math.PI * 2)) + Math.PI * 2) % (Math.PI * 2);
		return (int) Math.round(a / (Math.PI * 2 / n)) % n;
	}

	private void choose(int idx) {
		if (idx >= 0 && idx < n && !forms.get(idx).id().equals(current.id())) CastHelper.pickForm(forms.get(idx).id());
		onClose();
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		if (Keys.VARIANT_WHEEL.matches(event)) {
			choose(hovered);
			return true;
		}
		return super.keyReleased(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int btn = Inp.button(event);
		if (btn == 0) {
			int idx = sliceAt(Inp.x(event), Inp.y(event));
			if (idx >= 0) {
				choose(idx);
				return true;
			}
		} else if (btn == 1) {
			onClose();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().gui.setScreen(null);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		long now = System.currentTimeMillis();
		float dt = Math.min(0.1f, (now - lastFrameMs) / 1000f);
		lastFrameMs = now;
		float open = Gfx.ease((now - openMs) / 200f);
		int cx = width / 2;
		int cy = centerY();
		int alpha = (int) (255 * open);
		int theme = current.abilities().get(current.abilities().size() - 1).color();

		g.fill(0, 0, width, height, Gfx.argb((int) (130 * open), 0x04050C));
		g.fillGradient(0, 0, width, height / 3, Gfx.argb((int) (70 * open), theme), 0x00000000);
		g.fillGradient(0, height * 2 / 3, width, height, 0x00000000, Gfx.argb((int) (70 * open), theme));

		hovered = sliceAt(mouseX, mouseY);

		Gfx.runs(g, rimOuter, cx, cy, 0, 0, Gfx.argb((int) (120 * open), Gfx.GOLD));
		double spin = -now * 0.0005;
		for (int i = 0; i < 40; i++) {
			double a = spin + i * Math.PI * 2 / 40;
			int px = cx + (int) Math.round(Math.cos(a) * (R_OUT + 13));
			int py = cy + (int) Math.round(Math.sin(a) * (R_OUT + 13));
			g.fill(px, py, px + 2, py + 2, Gfx.argb((int) ((i % 4 == 0 ? 220 : 80) * open), i % 4 == 0 ? Gfx.GOLD : theme));
		}

		double step = Math.PI * 2 / n;
		for (int i = 0; i < n; i++) {
			Servant f = forms.get(i);
			int col = f.abilities().get(f.abilities().size() - 1).color();
			boolean isCur = f.id().equals(current.id());
			hoverLerp[i] += ((i == hovered ? 1f : 0f) - hoverLerp[i]) * Math.min(1f, dt * 14f);
			double mid = -Math.PI / 2 + i * step;
			float push = (1 - open) * -24f + hoverLerp[i] * 8f;
			int ox = (int) Math.round(Math.cos(mid) * push);
			int oy = (int) Math.round(Math.sin(mid) * push);
			int base = Gfx.mix(0x141A2C, col, 0.12f + 0.52f * hoverLerp[i] + (isCur ? 0.12f : 0f));
			Gfx.runs(g, slices[i], cx, cy, ox, oy, Gfx.argb((int) ((190 + 45 * hoverLerp[i]) * open), base));

			double mr = (R_IN + R_OUT) / 2.0;
			int ix = cx + ox + (int) Math.round(Math.cos(mid) * mr);
			int iy = cy + oy + (int) Math.round(Math.sin(mid) * mr) - 5;
			int half = 16;
			g.fill(ix - half - 1, iy - half - 1, ix + half + 1, iy + half + 1, Gfx.argb((int) (230 * open), 0x0A0D18));
			Gfx.tex(g, Gfx.servantIcon(f.id(), false), ix - half, iy - half, 32);
			if (i == hovered || isCur) g.outline(ix - half - 2, iy - half - 2, half * 2 + 4, half * 2 + 4, Gfx.argb(alpha, isCur ? Gfx.GOLD : 0xFFFFFF));
			Gfx.centered(g, font, Gfx.fit(font, f.form(), 54), ix, iy + half + 4, Gfx.argb(alpha, 0xFFFFFF), true);
		}

		Gfx.runs(g, disc, cx, cy, 0, 0, Gfx.argb((int) (235 * open), 0x0A0D18));
		Servant shown = hovered >= 0 ? forms.get(hovered) : current;
		Gfx.centered(g, font, "FORM", cx, cy - 11, Gfx.argb(alpha, Gfx.GOLD), false);
		Gfx.centered(g, font, Gfx.fit(font, shown.form(), R_IN * 2 - 18), cx, cy + 1, Gfx.argb(alpha, 0xFFFFFF), true);

		int cardW = 270;
		int cardH = 46;
		int cardX = cx - cardW / 2;
		int cardY = Math.min(cy + R_OUT + 26, height - cardH - 4);
		Gfx.panel(g, cardX, cardY, cardW, cardH, Gfx.argb((int) (235 * open), Gfx.PANEL), Gfx.argb(alpha, theme));
		Gfx.centered(g, font, shown.name() + "  -  " + shown.title(), cx, cardY + 6, Gfx.argb(alpha, 0xFFFFFF), true);
		Gfx.centered(g, font, shown.cls().label + "  |  " + shown.abilities().size() + " abilities", cx, cardY + 19, Gfx.argb(alpha, shown.color()), false);
		Gfx.centered(g, font, Keys.VARIANT_WHEEL.getTranslatedKeyMessage().getString() + ": release to transform   |   click a slice   |   right-click cancel",
				cx, cardY + 32, Gfx.argb(alpha, Gfx.MUTED), false);
	}
}
