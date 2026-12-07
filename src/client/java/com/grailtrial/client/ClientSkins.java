package com.grailtrial.client;

import com.grailtrial.GrailTrial;
import com.grailtrial.data.Servants;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/** Which players currently wear a Servant skin. The override is purely visual and local to this client. */
public final class ClientSkins {
	private ClientSkins() {}

	private static final Map<UUID, String> WORN = new HashMap<>();
	private static final Map<String, PlayerSkin.Patch> PATCHES = new HashMap<>();

	public static void set(String uuid, String servantId) {
		try {
			UUID id = UUID.fromString(uuid);
			if (servantId == null || servantId.isEmpty() || Servants.get(servantId) == null) WORN.remove(id);
			else WORN.put(id, servantId);
		} catch (IllegalArgumentException ignored) {
		}
	}

	/** The Servant form this player currently wears, or null. */
	public static String servantOf(UUID player) {
		return WORN.get(player);
	}

	public static void reset() {
		WORN.clear();
	}

	/** Returns the original skin, or a copy that uses the Servant's texture (and the classic arm model it was drawn for). */
	public static PlayerSkin apply(UUID player, PlayerSkin original) {
		String sid = WORN.get(player);
		if (sid == null) return original;
		PlayerSkin.Patch patch = PATCHES.computeIfAbsent(sid, k -> new PlayerSkin.Patch(
				Optional.of(new ClientAsset.ResourceTexture(
						Identifier.fromNamespaceAndPath(GrailTrial.MOD_ID, "skin/" + k),
						Identifier.fromNamespaceAndPath(GrailTrial.MOD_ID, "textures/skin/" + k + ".png"))),
				Optional.empty(), Optional.empty(), Optional.of(PlayerModelType.WIDE)));
		return original.with(patch);
	}
}
