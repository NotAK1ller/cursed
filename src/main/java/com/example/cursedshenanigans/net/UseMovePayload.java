package com.example.cursedshenanigans.net;

import com.example.cursedshenanigans.CursedShenanigans;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the player pressed a kit button. {@code input} is an {@code Input} ordinal. */
public record UseMovePayload(int input, boolean ultimate) implements CustomPacketPayload {
	public static final Type<UseMovePayload> TYPE = new Type<>(CursedShenanigans.id("use_move"));

	public static final StreamCodec<RegistryFriendlyByteBuf, UseMovePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, UseMovePayload::input,
			ByteBufCodecs.BOOL, UseMovePayload::ultimate,
			UseMovePayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
