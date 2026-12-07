package com.grailtrial.client.ui;

import com.grailtrial.client.ClientState;
import com.grailtrial.client.Keys;
import com.grailtrial.data.Ability;
import com.grailtrial.data.Servant;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** In-game overlay: ability slots with cooldown sweeps, servant badge, and the cast banner + screen flash. */
public final class AbilityHud {
	private AbilityHud() {}

	private static final int SLOT = 22;
	private static final int GAP = 3;
	private static final boolean[] WAS_COOLING = new boolean[8];

	public static void extract(GuiGraphicsExtractor g, DeltaTracker tracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui) return;
		Servant s = ClientState.servant();
		if (s == null) return;

		Font font = mc.font;
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		long now = Util.getMillis();

		drawFlash(g, s, w, h, now);
		drawSlots(g, font, s, w, h, now);
		drawBanner(g, font, s, w, h, now);
	}

	private static void drawSlots(GuiGraphicsExtractor g, Font font, Servant s, int w, int h, long now) {
		int n = s.abilities().size();
		int total = n * (SLOT + GAP) - GAP;
		int x0 = w - total - 8;
		int y0 = h - SLOT - 8;

		// servant badge above the slots
		String tag = s.name() + "  " + s.cls().abbr;
		Gfx.right(g, font, tag, x0 + total, y0 - 12, Gfx.argb(235, s.color()), true);
		Gfx.rect(g, x0 + total - font.width(tag), y0 - 3, font.width(tag), 1, Gfx.argb(110, s.color()));

		for (int i = 0; i < n; i++) {
			Ability a = s.abilities().get(i);
			int x = x0 + i * (SLOT + GAP);
			float cd = ClientState.cdFraction(i);
			boolean cooling = cd > 0f;
			if (WAS_COOLING[i] && !cooling) ClientState.READY_PULSE[i] = now;
			WAS_COOLING[i] = cooling;

			Gfx.rect(g, x, y0, SLOT, SLOT, Gfx.argb(200, 0x0A0D18));
			Gfx.frame(g, x, y0, SLOT, SLOT, Gfx.argb(cooling ? 120 : 230, cooling ? 0x666C80 : a.color()));
			if (!cooling) Gfx.rect(g, x + 1, y0 + SLOT - 3, SLOT - 2, 2, Gfx.argb(210, a.color()));

			String label = cooling ? Gfx.secs(ClientState.cdSeconds(i)) : a.initials();
			Gfx.centered(g, font, label, x + SLOT / 2, y0 + SLOT / 2 - font.lineHeight / 2 + 1,
					Gfx.argb(255, cooling ? 0xB0B6C8 : 0xFFFFFF), true);

			if (cooling) {
				int cover = Math.round((SLOT - 2) * cd);
				Gfx.rect(g, x + 1, y0 + 1, SLOT - 2, cover, Gfx.argb(150, 0x000000));
			}

			long since = now - ClientState.READY_PULSE[i];
			if (since >= 0 && since < 450) {
				float p = 1f - since / 450f;
				Gfx.frame(g, x - 1, y0 - 1, SLOT + 2, SLOT + 2, Gfx.argb((int) (255 * p), 0xFFFFFF));
			}

			Gfx.centered(g, font, Keys.label(i), x + SLOT / 2, y0 - 10, Gfx.argb(150, 0xE9D7A0), false);
		}
	}

	private static void drawFlash(GuiGraphicsExtractor g, Servant s, int w, int h, long now) {
		long t = now - ClientState.bannerMs;
		if (ClientState.bannerSlot < 0 || t < 0 || t > 380) return;
		Ability a = s.abilities().get(Math.min(ClientState.bannerSlot, s.abilities().size() - 1));
		float p = 1f - t / 380f;
		int al = (int) (95 * p * p);
		g.fillGradient(0, 0, w, h / 4, Gfx.argb(al, a.color()), 0x00000000);
		g.fillGradient(0, h * 3 / 4, w, h, 0x00000000, Gfx.argb(al, a.color()));
	}

	private static void drawBanner(GuiGraphicsExtractor g, Font font, Servant s, int w, int h, long now) {
		int slot = ClientState.bannerSlot;
		if (slot < 0 || slot >= s.abilities().size()) return;
		long t = now - ClientState.bannerMs;
		final long life = 1500;
		if (t < 0 || t > life) return;
		Ability a = s.abilities().get(slot);

		float in = Gfx.ease(t / 220f);
		float out = t > life - 380 ? (life - t) / 380f : 1f;
		float vis = Gfx.clamp01(in * out);

		String name = a.name().toUpperCase();
		int gap = 3;
		int textW = Gfx.spacedWidth(font, name, gap);
		int barW = (int) ((textW + 70) * in);
		int cx = w / 2;
		int y = (int) (h * 0.2);

		// expanding bar behind the name, with bright end caps
		Gfx.rect(g, cx - barW / 2, y - 6, barW, 24, Gfx.argb((int) (150 * vis), 0x05070F));
		Gfx.rect(g, cx - barW / 2, y - 6, barW, 1, Gfx.argb((int) (230 * vis), a.color()));
		Gfx.rect(g, cx - barW / 2, y + 17, barW, 1, Gfx.argb((int) (230 * vis), a.color()));
		Gfx.rect(g, cx - barW / 2 - 3, y - 6, 3, 24, Gfx.argb((int) (255 * vis), a.color()));
		Gfx.rect(g, cx + barW / 2, y - 6, 3, 24, Gfx.argb((int) (255 * vis), a.color()));

		if (in > 0.55f) {
			int tx = cx - textW / 2 + (int) ((1f - in) * 14);
			Gfx.spaced(g, font, name, tx, y + 2, Gfx.argb((int) (255 * vis), 0xFFFFFF), gap, true);
			String sub = s.name();
			Gfx.centered(g, font, sub, cx, y + 20, Gfx.argb((int) (200 * vis), s.color()), true);
		}
	}
}
