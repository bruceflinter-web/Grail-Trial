package com.grailtrial;

import com.grailtrial.logic.ServerLogic;
import com.grailtrial.net.Net;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entrypoint: runs on the client (integrated server / Essential-hosted worlds) and on dedicated servers. */
public class GrailTrial implements ModInitializer {
	public static final String MOD_ID = "grailtrial";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		Config.load();
		ModItems.init();
		Net.registerCommon();
		ServerLogic.registerEvents();
		LOGGER.info("Grail Trial loaded. Right-click the Holy Grail to bind a Servant.");
	}
}
