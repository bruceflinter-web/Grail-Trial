package com.grailtrial.client.kit;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/**
 * A player-shaped model that draws NOTHING of the player's own body: every vanilla part is skipped and only the
 * Servant's extra cubes (children of head / body / arms / legs) are drawn. Because it is a real PlayerModel, all the
 * vanilla animation (walking, sneaking, swinging, bow poses ...) moves the extras with the body for free.
 */
public final class KitModel extends PlayerModel {
	private record Anim(ModelPart part, KitData.Piece piece) {}

	private final List<Anim> anims = new ArrayList<>();

	private KitModel(ModelPart root) {
		super(root, false);
		for (ModelPart p : new ModelPart[]{head, hat, body, rightArm, leftArm, rightLeg, leftLeg, jacket, leftSleeve, rightSleeve, leftPants, rightPants}) {
			p.skipDraw = true;
		}
	}

	private static String partName(String p) {
		return p;
	}

	/** Builds a model holding either the normal or the glowing pieces of a kit. */
	public static KitModel build(KitData kit, boolean glow) {
		MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
		PartDefinition root = mesh.getRoot();
		List<int[]> animIdx = new ArrayList<>();
		int n = 0;
		for (KitData.Piece pc : kit.pieces()) {
			if (pc.glow() != glow) continue;
			PartDefinition parent = root.getChild(partName(pc.part()));
			int u = (pc.tile() % 4) * 64;
			int v = (pc.tile() / 4) * 64;
			CubeListBuilder cube = CubeListBuilder.create().texOffs(u, v).addBox(-pc.w() / 2f, -pc.h() / 2f, -pc.d() / 2f, pc.w(), pc.h(), pc.d());
			if (pc.orbit() != 0) {
				PartDefinition pivot = parent.addOrReplaceChild("k" + n, CubeListBuilder.create(), PartPose.offsetAndRotation(pc.x(), pc.y(), pc.z(), 0, pc.ry(), 0));
				pivot.addOrReplaceChild("c", cube, PartPose.offsetAndRotation(pc.radius(), 0, 0, pc.rx(), 0, pc.rz()));
			} else {
				parent.addOrReplaceChild("k" + n, cube, PartPose.offsetAndRotation(pc.x(), pc.y(), pc.z(), pc.rx(), pc.ry(), pc.rz()));
			}
			n++;
		}
		KitModel model = new KitModel(LayerDefinition.create(mesh, 256, 256).bakeRoot());
		int i = 0;
		for (KitData.Piece pc : kit.pieces()) {
			if (pc.glow() != glow) continue;
			if (pc.animated()) {
				ModelPart parent = switch (pc.part()) {
					case "head" -> model.head;
					case "body" -> model.body;
					case "left_arm" -> model.leftArm;
					case "right_arm" -> model.rightArm;
					case "left_leg" -> model.leftLeg;
					default -> model.rightLeg;
				};
				model.anims.add(new Anim(parent.getChild("k" + i), pc));
			}
			i++;
		}
		return model;
	}

	@Override
	public void setupAnim(AvatarRenderState state) {
		resetPose();
		super.setupAnim(state);
		float t = state.ageInTicks;
		for (Anim a : anims) {
			KitData.Piece p = a.piece();
			if (p.orbit() != 0) a.part().yRot = p.ry() + t * p.orbit();
			else {
				a.part().xRot = p.rx() + t * p.sx();
				a.part().yRot = p.ry() + t * p.sy();
				a.part().zRot = p.rz() + t * p.sz();
			}
		}
	}
}
