package com.example.cursedshenanigans.client;

import com.example.cursedshenanigans.Curse;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.resources.Identifier;

/** Draws a curse with its grade's own model and texture. */
public class CurseRenderer extends HumanoidMobRenderer<Curse, ZombieRenderState, CurseModel> {
	private final Identifier texture;

	public CurseRenderer(EntityRendererProvider.Context context, CurseModel model, Identifier texture, float shadow) {
		super(context, model, shadow);
		this.texture = texture;
	}

	@Override
	public ZombieRenderState createRenderState() {
		return new ZombieRenderState();
	}

	@Override
	public Identifier getTextureLocation(ZombieRenderState state) {
		return texture;
	}

	@Override
	public void extractRenderState(Curse curse, ZombieRenderState state, float partialTick) {
		super.extractRenderState(curse, state, partialTick);
		state.isAggressive = curse.isAggressive(); // raises the arms like a zombie
	}
}
