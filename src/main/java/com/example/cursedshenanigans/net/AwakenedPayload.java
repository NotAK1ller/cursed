package com.example.cursedshenanigans.net;

import com.example.cursedshenanigans.CursedShenanigans;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to every client: which players are currently awakened (Six Eyes), as a comma separated list of UUIDs.
 * Clients use it to give those players glowing blue eyes.
 */
public record AwakenedPayload(String uuids) implements CustomPacketPayload {
	public static final Type<AwakenedPayload> TYPE = new Type<>(CursedShenanigans.id("awakened"));

	public static final StreamCodec<RegistryFriendlyByteBuf, AwakenedPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, AwakenedPayload::uuids,
			AwakenedPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
