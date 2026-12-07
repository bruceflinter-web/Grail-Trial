package com.grailtrial.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** CI only: boots a real client under a software GL driver, wears forms, casts abilities and takes screenshots. */
public class GrailClientTest implements FabricClientGameTest {
	private static void cam(ClientGameTestContext ctx, CameraType t) {
		ctx.runOnClient(c -> c.options.setCameraType(t));
	}

	private static void as(TestSingleplayerContext sp, String cmd) {
		sp.getServer().runCommand("execute as @a run " + cmd);
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getServer().runCommand("gamemode creative @a");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("tp @a 0 120 0 0 8");
			ctx.waitTicks(200);

			// ---- finisher cutscenes: one per camera rig
			String[] ults = {"artoria", "artoria_alter", "merlin", "emiya"};
			int n = 0;
			for (String id : ults) {
				sp.getServer().runCommand("tp @a " + (n++ * 160) + " 120 0 0 8");
				ctx.waitTicks(80);
				sp.getServer().runCommand("gamemode survival @a");
				sp.getServer().runCommand("execute as @a at @s positioned over motion_blocking run tp @s ~ ~ ~ 0 8");
				ctx.waitTicks(20);
				as(sp, "servant " + id);
				ctx.waitTicks(60);
				cam(ctx, CameraType.FIRST_PERSON);
				as(sp, "grail ult");
				for (int i = 1; i <= 12; i++) {
					ctx.waitTicks(i == 1 ? 4 : 11);
					ctx.takeScreenshot("cine_" + id + "_" + (i < 10 ? "0" : "") + i);
				}
				ctx.waitTicks(80);
			}
		}
	}
}
