package com.example.cursedshenanigans.net;

import com.example.cursedshenanigans.CursedShenanigans;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: dash. {@code forward} and {@code strafe} are -1, 0 or 1 (strafe +1 is right) from the held movement keys. */
public record DashPayload(int forward, int strafe) implements CustomPacketPayload {
	public static final Type<DashPayload> TYPE = new Type<>(CursedShenanigans.id("dash"));

	public static final StreamCodec<RegistryFriendlyByteBuf, DashPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.INT, DashPayload::forward,
			ByteBufCodecs.INT, DashPayload::strafe,
			DashPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
