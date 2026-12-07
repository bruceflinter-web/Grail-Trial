package com.grailtrial.client.kit;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.grailtrial.GrailTrial;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** One form's extra 3D geometry, read from assets/grailtrial/kits/&lt;id&gt;.json (written by tools/gen_models.py). */
public record KitData(String id, Identifier texture, List<Piece> pieces) {
	public record Piece(String part, float x, float y, float z, float w, float h, float d, float rx, float ry, float rz,
						int tile, boolean glow, float sx, float sy, float sz, float orbit, float radius) {
		public boolean animated() {
			return sx != 0 || sy != 0 || sz != 0 || orbit != 0;
		}
	}

	public static KitData load(String id) {
		try {
			Identifier path = Identifier.fromNamespaceAndPath(GrailTrial.MOD_ID, "kits/" + id + ".json");
			var res = Minecraft.getInstance().getResourceManager().getResource(path);
			if (res.isEmpty()) return null;
			try (Reader r = res.get().openAsReader()) {
				JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
				List<Piece> pcs = new ArrayList<>();
				for (JsonElement el : o.getAsJsonArray("pieces")) {
					JsonObject p = el.getAsJsonObject();
					float sx = 0, sy = 0, sz = 0;
					if (p.has("spin")) {
						JsonArray sp = p.getAsJsonArray("spin");
						sx = sp.get(0).getAsFloat();
						sy = sp.get(1).getAsFloat();
						sz = sp.get(2).getAsFloat();
					}
					pcs.add(new Piece(p.get("p").getAsString(), p.get("x").getAsFloat(), p.get("y").getAsFloat(), p.get("z").getAsFloat(),
							p.get("w").getAsFloat(), p.get("h").getAsFloat(), p.get("d").getAsFloat(),
							p.get("rx").getAsFloat(), p.get("ry").getAsFloat(), p.get("rz").getAsFloat(), p.get("t").getAsInt(),
							p.has("g"), sx, sy, sz, p.has("orbit") ? p.get("orbit").getAsFloat() : 0f, p.has("r") ? p.get("r").getAsFloat() : 0f));
				}
				return new KitData(id, Identifier.parse(o.get("tex").getAsString()), pcs);
			}
		} catch (Exception e) {
			GrailTrial.LOGGER.warn("Could not load model kit {}", id, e);
			return null;
		}
	}
}
