package com.example.cursedshenanigans.net;

import com.example.cursedshenanigans.CursedShenanigans;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: cursed energy and its maximum, level, experience and experience needed for the next level,
 * whether Six Eyes is on, ticks left in the Max Purple combo window, and every move's remaining cooldown ticks
 * (indexed by {@code Move} ordinal).
 */
public record KitSyncPayload(float ce, float maxCe, int level, int xp, int xpToNext, boolean sixEyes,
		int comboTicks, List<Integer> cooldowns) implements CustomPacketPayload {
	public static final Type<KitSyncPayload> TYPE = new Type<>(CursedShenanigans.id("kit_sync"));

	public static final StreamCodec<RegistryFriendlyByteBuf, KitSyncPayload> CODEC = new StreamCodec<>() {
		@Override
		public KitSyncPayload decode(RegistryFriendlyByteBuf buf) {
			float ce = buf.readFloat();
			float maxCe = buf.readFloat();
			int level = buf.readVarInt();
			int xp = buf.readVarInt();
			int xpToNext = buf.readVarInt();
			boolean sixEyes = buf.readBoolean();
			int comboTicks = buf.readVarInt();
			int count = buf.readVarInt();
			List<Integer> cooldowns = new ArrayList<>(count);
			for (int i = 0; i < count; i++) {
				cooldowns.add(buf.readVarInt());
			}
			return new KitSyncPayload(ce, maxCe, level, xp, xpToNext, sixEyes, comboTicks, cooldowns);
		}

		@Override
		public void encode(RegistryFriendlyByteBuf buf, KitSyncPayload payload) {
			buf.writeFloat(payload.ce);
			buf.writeFloat(payload.maxCe);
			buf.writeVarInt(payload.level);
			buf.writeVarInt(payload.xp);
			buf.writeVarInt(payload.xpToNext);
			buf.writeBoolean(payload.sixEyes);
			buf.writeVarInt(payload.comboTicks);
			buf.writeVarInt(payload.cooldowns.size());
			for (int cooldown : payload.cooldowns) {
				buf.writeVarInt(cooldown);
			}
		}
	};

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
