package com.example.cursedshenanigans.net;

import com.example.cursedshenanigans.CursedShenanigans;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: a short hint or status message, drawn by the kit HUD above the ability bar (instead of the vanilla action bar). */
public record HintPayload(String message) implements CustomPacketPayload {
	public static final Type<HintPayload> TYPE = new Type<>(CursedShenanigans.id("hint"));

	public static final StreamCodec<RegistryFriendlyByteBuf, HintPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, HintPayload::message,
			HintPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
