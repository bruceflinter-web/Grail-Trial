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

			// ---- model kits: front and back view of a few forms
			String[] ids = {"artoria", "gilgamesh", "jeanne_alter", "nero_caster", "artoria_alter", "scathach_skadi", "merlin", "emiya_alter"};
			for (String id : ids) {
				as(sp, "servant " + id);
				ctx.waitTicks(40);
				cam(ctx, CameraType.THIRD_PERSON_FRONT);
				ctx.waitTicks(10);
				ctx.takeScreenshot("kit_front_" + id);
				cam(ctx, CameraType.THIRD_PERSON_BACK);
				ctx.waitTicks(10);
				ctx.takeScreenshot("kit_back_" + id);
			}

			// ---- effects, from behind the caster
			sp.getServer().runCommand("tp @a 0 120 0 0 8");
			as(sp, "servant artoria");
			ctx.waitTicks(20);
			as(sp, "grail cast 5");   // Excalibur
			for (int i = 1; i <= 4; i++) {
				ctx.waitTicks(i == 1 ? 24 : 14);
				ctx.takeScreenshot("fx_excalibur_" + i);
			}
			ctx.waitTicks(80);
			as(sp, "grail cast 6");   // Excalibur Morgan
			for (int i = 1; i <= 4; i++) {
				ctx.waitTicks(i == 1 ? 30 : 14);
				ctx.takeScreenshot("fx_morgan_" + i);
			}
			ctx.waitTicks(100);

			// ---- form change cinematic
			as(sp, "grail form");
			for (int i = 1; i <= 5; i++) {
				ctx.waitTicks(i == 1 ? 6 : 5);
				ctx.takeScreenshot("fx_transform_" + i);
			}
			ctx.waitTicks(60);
			cam(ctx, CameraType.THIRD_PERSON_FRONT);
			ctx.takeScreenshot("kit_after_transform");

			// ---- a few more signature moves
			cam(ctx, CameraType.THIRD_PERSON_BACK);
			as(sp, "servant merlin");
			ctx.waitTicks(30);
			as(sp, "grail cast 4");
			for (int i = 1; i <= 3; i++) {
				ctx.waitTicks(i == 1 ? 30 : 16);
				ctx.takeScreenshot("fx_merlin_" + i);
			}
		}
	}
}
