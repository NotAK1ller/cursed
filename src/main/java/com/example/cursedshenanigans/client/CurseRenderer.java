package com.example.cursedshenanigans.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.resources.Identifier;

/** Draws a curse with the humanoid model, its own dark texture, and a grade-dependent size. */
public class CurseRenderer extends ZombieRenderer {
	private final Identifier texture;
	private final float size;

	public CurseRenderer(EntityRendererProvider.Context context, Identifier texture, float size) {
		super(context);
		this.texture = texture;
		this.size = size;
	}

	@Override
	public Identifier getTextureLocation(ZombieRenderState state) {
		return texture;
	}

	@Override
	protected void scale(ZombieRenderState state, PoseStack poseStack) {
		super.scale(state, poseStack);
		poseStack.scale(size, size, size);
	}
}
