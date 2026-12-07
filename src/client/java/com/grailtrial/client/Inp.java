package com.grailtrial.client;

import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/**
 * Accessors for Minecraft's input event objects. Isolated here because these records changed shape in
 * 1.21.9 and SDL replaced GLFW in 26.3. If an input API shifts again, fix it in this one file.
 */
public final class Inp {
	private Inp() {}

	public static double x(MouseButtonEvent e) { return e.x(); }
	public static double y(MouseButtonEvent e) { return e.y(); }
	public static int button(MouseButtonEvent e) { return e.button(); }
	public static int key(KeyEvent e) { return e.key(); }
}
