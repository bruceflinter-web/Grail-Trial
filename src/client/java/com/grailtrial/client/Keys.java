package com.grailtrial.client;

import com.grailtrial.GrailTrial;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

/**
 * Every key is a normal Minecraft key mapping, so all of them are rebindable in
 * Options > Controls > Key Binds under "Grail Trial". Unbound slots simply do nothing.
 */
public final class Keys {
	private Keys() {}

	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(GrailTrial.id("main"));

	public static KeyMapping WHEEL;
	public static KeyMapping SELECT;
	public static KeyMapping VARIANT_CYCLE;
	public static KeyMapping VARIANT_WHEEL;
	public static final KeyMapping[] CAST = new KeyMapping[8];

	/** Number keys used inside the wheel (slot 1..8). */
	public static final int[] WHEEL_NUMBERS = {
			InputConstants.KEY_1, InputConstants.KEY_2, InputConstants.KEY_3, InputConstants.KEY_4,
			InputConstants.KEY_5, InputConstants.KEY_6, InputConstants.KEY_7, InputConstants.KEY_8
	};

	public static void register() {
		WHEEL = reg("wheel", InputConstants.KEY_R);
		SELECT = reg("select", InputConstants.KEY_G);
		VARIANT_CYCLE = reg("variant_cycle", InputConstants.KEY_Y);
		VARIANT_WHEEL = reg("variant_wheel", InputConstants.KEY_H);
		int[] defaults = {
				InputConstants.KEY_Z, InputConstants.KEY_X, InputConstants.KEY_C,
				InputConstants.KEY_V, InputConstants.KEY_B, InputConstants.KEY_N,
				-1, -1
		};
		for (int i = 0; i < 8; i++) {
			CAST[i] = reg("cast_" + (i + 1), defaults[i]);
		}
	}

	private static KeyMapping reg(String name, int key) {
		return KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.grailtrial." + name, InputConstants.Type.KEYSYM, key, CATEGORY));
	}

	/** Short label for the HUD, e.g. "Z", or "-" when unbound. */
	public static String label(int slot) {
		if (slot < 0 || slot >= 8) return "-";
		KeyMapping k = CAST[slot];
		if (k.isUnbound()) return "-";
		String s = k.getTranslatedKeyMessage().getString();
		return s.length() > 3 ? s.substring(0, 3) : s;
	}
}
