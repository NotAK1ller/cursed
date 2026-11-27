package com.example.cursedshenanigans.mixin.client;

import com.example.cursedshenanigans.client.ClientAwakened;
import com.example.cursedshenanigans.client.EyeSkins;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * After the game has filled in a player's render state, swaps in the blue-eyed skin if that player is awakened.
 * Signature taken from the real 26.3 jar (javap): the generic entity parameter erases to Avatar.
 */
@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("RETURN"), require = 0)
	private void cursedshenanigans$blueEyes(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		if (state.skin != null && ClientAwakened.is(entity.getUUID())) {
			state.skin = EyeSkins.blueEyes(state.skin);
		}
	}
}
