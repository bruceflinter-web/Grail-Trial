package com.grailtrial.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** CI only: boots a real client under a software GL driver, wears each form and takes screenshots. */
public class GrailClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext ctx) {
		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getServer().runCommand("gamemode creative @a");
			sp.getServer().runCommand("tp @a 0 120 0");
			ctx.waitTicks(200);
			ctx.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			String[] ids = {"artoria", "gilgamesh", "jeanne_alter", "nero_caster", "artoria_alter", "scathach_skadi"};
			for (String id : ids) {
				sp.getServer().runCommand("execute as @a run servant " + id);
				ctx.waitTicks(60);
				ctx.takeScreenshot("kit_" + id);
			}
		}
	}
}
