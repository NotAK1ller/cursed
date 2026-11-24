package com.example.cursedshenanigans.mixin.client;

import com.example.cursedshenanigans.client.ClientAnim;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the kit's first-person arm poses on top of the vanilla main-hand arm/item rendering. The pose stack is
 * pushed before the vanilla method runs and popped after it, so the extra movement only affects that one hand.
 * Signature taken from the real 26.3 jar (javap).
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class FirstPersonHandsAndItemsRendererMixin {
	/** Roughly where the main hand sits in view space; poses rotate around this point so the arm swings naturally. */
	private static final float HAND_X = 0.55f;
	private static final float HAND_Y = -0.45f;
	private static final float HAND_Z = -0.7f;

	@Inject(method = "submitArmWithItem", at = @At("HEAD"), require = 0)
	private void cursedshenanigans$pushPose(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState handsState,
			float f1, float f2, InteractionHand hand, float f3, ItemStack stack, float f4, PoseStack poseStack,
			SubmitNodeCollector collector, int light, CallbackInfo ci) {
		poseStack.pushPose();
		if (hand == InteractionHand.MAIN_HAND && ClientAnim.active()) {
			ClientAnim.Transform t = ClientAnim.sample(0f);
			poseStack.translate(t.x() + HAND_X, t.y() + HAND_Y, t.z() + HAND_Z);
			poseStack.rotateDegrees(Axis.XP, t.pitch());
			poseStack.rotateDegrees(Axis.YP, t.yaw());
			poseStack.rotateDegrees(Axis.ZP, t.roll());
			poseStack.translate(-HAND_X, -HAND_Y, -HAND_Z);
		}
	}

	@Inject(method = "submitArmWithItem", at = @At("RETURN"), require = 0)
	private void cursedshenanigans$popPose(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState handsState,
			float f1, float f2, InteractionHand hand, float f3, ItemStack stack, float f4, PoseStack poseStack,
			SubmitNodeCollector collector, int light, CallbackInfo ci) {
		poseStack.popPose();
	}
}
