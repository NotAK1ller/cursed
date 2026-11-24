package com.example.cursedshenanigans.net;

import com.example.cursedshenanigans.CursedShenanigans;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: play a first-person arm pose. {@code pose} is an {@code AnimPose} ordinal. */
public record AnimPayload(int pose, int ticks) implements CustomPacketPayload {
	public static final Type<AnimPayload> TYPE = new Type<>(CursedShenanigans.id("anim"));

	public static final StreamCodec<RegistryFriendlyByteBuf, AnimPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, AnimPayload::pose,
			ByteBufCodecs.VAR_INT, AnimPayload::ticks,
			AnimPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
