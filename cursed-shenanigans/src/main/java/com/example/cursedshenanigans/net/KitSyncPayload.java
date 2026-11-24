package com.example.cursedshenanigans.net;

import com.example.cursedshenanigans.CursedShenanigans;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: awakening bar (0 to 100), Six Eyes ticks remaining, ticks left in the Hollow Purple Nuke
 * combo window (0 when there is no lingering Blue orb), and the remaining cooldown ticks of every move
 * (indexed by {@code Move} ordinal).
 */
public record KitSyncPayload(float awakeningBar, int awakenedTicks, int comboTicks, List<Integer> cooldowns)
		implements CustomPacketPayload {
	public static final Type<KitSyncPayload> TYPE = new Type<>(CursedShenanigans.id("kit_sync"));

	public static final StreamCodec<RegistryFriendlyByteBuf, KitSyncPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, KitSyncPayload::awakeningBar,
			ByteBufCodecs.VAR_INT, KitSyncPayload::awakenedTicks,
			ByteBufCodecs.VAR_INT, KitSyncPayload::comboTicks,
			ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), KitSyncPayload::cooldowns,
			KitSyncPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
