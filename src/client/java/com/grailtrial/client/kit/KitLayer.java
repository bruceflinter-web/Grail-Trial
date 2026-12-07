package com.grailtrial.client.kit;

import com.grailtrial.Config;
import com.grailtrial.client.ClientSkins;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;

/** Draws the worn Servant form's 3D kit (hair, capes, armour, gates, wings ...) on any avatar that has one. */
public class KitLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final int FULL_BRIGHT = 0xF000F0;

	private record Built(KitData data, KitModel solid, KitModel glow) {}

	private static final Map<String, Built> CACHE = new HashMap<>();
	private static final Built MISSING = new Built(null, null, null);

	public KitLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	public static void clearCache() {
		CACHE.clear();
	}

	private static Built get(String id) {
		Built b = CACHE.get(id);
		if (b == null) {
			KitData d = KitData.load(id);
			b = d == null ? MISSING : new Built(d, KitModel.build(d, false), KitModel.build(d, true));
			CACHE.put(id, b);
		}
		return b == MISSING ? null : b;
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
		if (broken) return;
		try {
			draw(pose, out, light, state);
		} catch (Throwable t) {
			broken = true; // never take the game down over a cosmetic layer
			com.grailtrial.GrailTrial.LOGGER.error("Servant 3D models disabled after an error", t);
		}
	}

	private static boolean broken;

	private void draw(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state) {
		if (!Config.get().servantModels || state.isInvisible || state.isSpectator) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		Entity e = mc.level.getEntity(state.id);
		if (e == null) return;
		String sid = ClientSkins.servantOf(e.getUUID());
		if (sid == null) return;
		Built b = get(sid);
		if (b == null) return;
		out.submitModel(b.solid(), state, pose, RenderTypes.entityCutout(b.data().texture()), light, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
		out.submitModel(b.glow(), state, pose, RenderTypes.entityCutout(b.data().texture()), FULL_BRIGHT, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
	}
}
