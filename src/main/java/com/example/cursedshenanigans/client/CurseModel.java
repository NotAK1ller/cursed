package com.example.cursedshenanigans.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.monster.zombie.ZombieModel;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;

/**
 * The shapes of the five curse grades. They reuse the humanoid skeleton (so walking, looking and raised arms work)
 * but every grade has its own proportions and extra parts: horns, spikes, extra eyes and extra arms.
 * Index 0 = Special Grade, 1 to 4 (4 weakest). {@code Spec} sizes are in model pixels (16 per block);
 * {@code tools/curse_textures.py} paints the textures from the same numbers.
 */
public class CurseModel extends ZombieModel<ZombieRenderState> {
	public CurseModel(ModelPart root) {
		super(root);
	}

	/** headW, headH, headD, bodyW, bodyH, bodyD, armW, armLen, legW, legH */
	public static final int[][] SPECS = {
			{12, 14, 12, 16, 20, 8, 7, 22, 6, 20}, // special grade: colossus
			{7, 9, 7, 7, 12, 4, 3, 18, 3, 18},     // grade 1: tall and lanky, four arms
			{7, 7, 7, 12, 14, 6, 6, 14, 5, 10},    // grade 2: brute
			{8, 8, 8, 6, 10, 4, 3, 17, 3, 12},     // grade 3: wiry, very long arms
			{10, 10, 10, 6, 7, 4, 3, 7, 3, 6}      // grade 4: imp with a huge head
	};

	private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
		return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
	}

	public static LayerDefinition createLayer(int grade) {
		int[] s = SPECS[grade];
		float headW = s[0], headH = s[1], headD = s[2];
		float bodyW = s[3], bodyH = s[4], bodyD = s[5];
		float armW = s[6], armLen = s[7], legW = s[8], legH = s[9];
		float legTop = 24 - legH;
		float bodyTop = legTop - bodyH;

		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition head = root.addOrReplaceChild("head",
				box(0, 0, -headW / 2, -headH, -headD / 2, headW, headH, headD), PartPose.offset(0, bodyTop, 0));
		root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.offset(0, bodyTop, 0));
		PartDefinition body = root.addOrReplaceChild("body",
				box(16, 16, -bodyW / 2, 0, -bodyD / 2, bodyW, bodyH, bodyD), PartPose.offset(0, bodyTop, 0));
		root.addOrReplaceChild("right_arm",
				box(40, 16, -armW / 2, -2, -armW / 2, armW, armLen, armW),
				PartPose.offset(-(bodyW / 2 + armW / 2), bodyTop + 2, 0));
		root.addOrReplaceChild("left_arm",
				CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-armW / 2, -2, -armW / 2, armW, armLen, armW),
				PartPose.offset(bodyW / 2 + armW / 2, bodyTop + 2, 0));
		root.addOrReplaceChild("right_leg",
				box(0, 16, -legW / 2, 0, -legW / 2, legW, legH, legW), PartPose.offset(-(legW / 2 + 0.2f), legTop, 0));
		root.addOrReplaceChild("left_leg",
				CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-legW / 2, 0, -legW / 2, legW, legH, legW),
				PartPose.offset(legW / 2 + 0.2f, legTop, 0));

		float eyeZ = -headD / 2 - 0.4f;
		switch (grade) {
			case 4 -> {
				// imp: two small horns and a pair of extra side eyes
				head.addOrReplaceChild("horn_r", box(0, 40, -1, -4, -1, 2, 4, 2),
						PartPose.offsetAndRotation(-3, -headH + 1, 0, 0, 0, -0.35f));
				head.addOrReplaceChild("horn_l", box(0, 40, -1, -4, -1, 2, 4, 2),
						PartPose.offsetAndRotation(3, -headH + 1, 0, 0, 0, 0.35f));
			}
			case 3 -> {
				// wiry: a hanging jaw, a row of back spikes, one extra eye on the forehead
				head.addOrReplaceChild("jaw", box(0, 40, -3, 0, -headD / 2 - 1, 6, 3, 2), PartPose.offset(0, 0, 0));
				for (int i = 0; i < 4; i++) {
					body.addOrReplaceChild("spike_" + i, box(0, 40, -1, 0, 0, 2, 4, 2),
							PartPose.offsetAndRotation(0, 1 + i * 2.5f, bodyD / 2, 0.9f, 0, 0));
				}
				head.addOrReplaceChild("eye_top", box(60, 0, -0.5f, -headH + 1, eyeZ, 1, 1, 1), PartPose.offset(0, 0, 0));
			}
			case 2 -> {
				// brute: shoulder spikes and a pair of curved horns
				head.addOrReplaceChild("horn_r", box(0, 40, -1, -4, -1, 2, 5, 2),
						PartPose.offsetAndRotation(-3, -headH + 1, 0, 0, 0, -0.6f));
				head.addOrReplaceChild("horn_l", box(0, 40, -1, -4, -1, 2, 5, 2),
						PartPose.offsetAndRotation(3, -headH + 1, 0, 0, 0, 0.6f));
				body.addOrReplaceChild("shoulder_r", box(0, 40, -1, -4, -1, 2, 5, 2),
						PartPose.offsetAndRotation(-bodyW / 2 - 1, 1, 0, 0, 0, -0.9f));
				body.addOrReplaceChild("shoulder_l", box(0, 40, -1, -4, -1, 2, 5, 2),
						PartPose.offsetAndRotation(bodyW / 2 + 1, 1, 0, 0, 0, 0.9f));
			}
			case 1 -> {
				// lanky: a second, shorter pair of arms and tall horns
				body.addOrReplaceChild("extra_arm_r", box(40, 16, -1.5f, 0, -1.5f, 3, 12, 3),
						PartPose.offsetAndRotation(-bodyW / 2 - 1, 5, 0, 0.5f, 0, 0.5f));
				body.addOrReplaceChild("extra_arm_l", box(40, 16, -1.5f, 0, -1.5f, 3, 12, 3),
						PartPose.offsetAndRotation(bodyW / 2 + 1, 5, 0, 0.5f, 0, -0.5f));
				head.addOrReplaceChild("horn_r", box(0, 40, -1, -7, -1, 2, 7, 2),
						PartPose.offsetAndRotation(-2, -headH + 1, 0, 0, 0, -0.2f));
				head.addOrReplaceChild("horn_l", box(0, 40, -1, -7, -1, 2, 7, 2),
						PartPose.offsetAndRotation(2, -headH + 1, 0, 0, 0, 0.2f));
			}
			default -> {
				// special grade: a crown of horns, a row of extra eyes, a second pair of arms and a spiked back
				for (int i = 0; i < 5; i++) {
					float spread = (i - 2) * 0.35f;
					head.addOrReplaceChild("crown_" + i, box(0, 40, -1.5f, -9, -1.5f, 3, 9, 3),
							PartPose.offsetAndRotation((i - 2) * 2.4f, -headH + 1, 0, 0, 0, spread));
				}
				for (int i = 0; i < 4; i++) {
					head.addOrReplaceChild("eye_row_" + i, box(60, 0, -0.5f, 0, eyeZ, 1, 1, 1),
							PartPose.offset(-4.5f + i * 3, -headH + 3, 0));
				}
				body.addOrReplaceChild("extra_arm_r", box(40, 16, -2, 0, -2, 4, 16, 4),
						PartPose.offsetAndRotation(-bodyW / 2 - 1, 6, 0, 0.3f, 0, 0.6f));
				body.addOrReplaceChild("extra_arm_l", box(40, 16, -2, 0, -2, 4, 16, 4),
						PartPose.offsetAndRotation(bodyW / 2 + 1, 6, 0, 0.3f, 0, -0.6f));
				for (int i = 0; i < 5; i++) {
					body.addOrReplaceChild("spike_" + i, box(0, 40, -1.5f, 0, 0, 3, 6, 3),
							PartPose.offsetAndRotation(0, 1 + i * 3.5f, bodyD / 2, 0.8f, 0, 0));
				}
			}
		}
		return LayerDefinition.create(mesh, 64, 64);
	}
}
