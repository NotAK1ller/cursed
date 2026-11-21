package com.example.cursedshenanigans.client;

import com.example.cursedshenanigans.AnimPose;
import com.example.cursedshenanigans.net.AnimPayload;

/**
 * The client's current first-person pose. {@link #sample} returns how far to move and turn the main arm at a given
 * moment; the hand-render mixin (when installed) applies that to the viewmodel's pose stack.
 */
public final class ClientAnim {
	/** x (right), y (up), z (forward, negative is away from the camera) in blocks; pitch, yaw, roll in degrees. */
	public record Transform(float x, float y, float z, float pitch, float yaw, float roll) {
		public static final Transform NONE = new Transform(0, 0, 0, 0, 0, 0);
	}

	private static AnimPose pose = null;
	private static int total = 0;
	private static int age = 0;
	private static long startNanos = 0;

	private ClientAnim() {
	}

	public static void apply(AnimPayload payload) {
		AnimPose[] poses = AnimPose.values();
		if (payload.pose() >= 0 && payload.pose() < poses.length) {
			pose = poses[payload.pose()];
			total = Math.max(1, payload.ticks());
			age = 0;
			startNanos = System.nanoTime();
		}
	}

	public static void tick() {
		if (pose != null && ++age > total) {
			pose = null;
		}
	}

	public static boolean active() {
		return pose != null;
	}

	/** The arm transform right now; {@code partialTick} smooths between client ticks. */
	public static Transform sample(float partialTick) {
		if (pose == null) {
			return Transform.NONE;
		}
		// Timed from the wall clock so the pose is smooth between client ticks (the mixin has no partial tick).
		float elapsedTicks = (System.nanoTime() - startNanos) / 50_000_000f;
		float t = Math.max(0f, Math.min(1f, elapsedTicks / total)); // 0..1 through the pose
		float bell = (float) Math.sin(Math.PI * t);          // 0 -> 1 -> 0
		return switch (pose) {
			case PUNCH -> new Transform(-0.1f * bell, 0.05f * bell, -0.9f * bell, -10f * bell, 8f * bell, 0f);
			case CHARGE -> {
				float shake = (float) Math.sin(elapsedTicks * 1.8f) * 0.01f * t;
				float raise = Math.min(1f, t * 3f);
				yield new Transform(-0.15f * raise + shake, 0.25f * raise + shake, -0.45f * raise, -55f * raise, 0f, 10f * raise);
			}
			case FIRE -> new Transform(-0.1f, 0.15f * (1 - t), -0.7f * (1 - t) - 0.1f, -45f * (1 - t), 0f, 0f);
			case SLAM -> new Transform(0f, -0.25f * bell, -0.5f * bell, 50f * bell, 0f, 0f);
		};
	}
}
