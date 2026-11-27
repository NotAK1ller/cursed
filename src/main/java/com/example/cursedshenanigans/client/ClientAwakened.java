package com.example.cursedshenanigans.client;

import com.example.cursedshenanigans.net.AwakenedPayload;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Which players are awakened right now, as last reported by the server. */
public final class ClientAwakened {
	private static volatile Set<UUID> awakened = Set.of();

	private ClientAwakened() {
	}

	public static void apply(AwakenedPayload payload) {
		Set<UUID> ids = new HashSet<>();
		for (String part : payload.uuids().split(",")) {
			if (part.isBlank()) {
				continue;
			}
			try {
				ids.add(UUID.fromString(part.trim()));
			} catch (IllegalArgumentException ignored) {
				// skip anything that is not a UUID
			}
		}
		awakened = ids;
	}

	public static boolean is(UUID id) {
		return awakened.contains(id);
	}
}
