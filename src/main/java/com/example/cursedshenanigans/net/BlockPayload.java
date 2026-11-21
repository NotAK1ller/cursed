package com.example.cursedshenanigans.net;

import com.example.cursedshenanigans.CursedShenanigans;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the block key was pressed ({@code holding} true) or released (false). */
public record BlockPayload(boolean holding) implements CustomPacketPayload {
	public static final Type<BlockPayload> TYPE = new Type<>(CursedShenanigans.id("block"));

	public static final StreamCodec<RegistryFriendlyByteBuf, BlockPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, BlockPayload::holding,
			BlockPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
