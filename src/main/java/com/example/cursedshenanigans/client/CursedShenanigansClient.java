package com.example.cursedshenanigans.client;

import com.example.cursedshenanigans.Balance;
import com.example.cursedshenanigans.CursedShenanigans;
import com.example.cursedshenanigans.Input;
import com.example.cursedshenanigans.Move;
import com.example.cursedshenanigans.net.AnimPayload;
import com.example.cursedshenanigans.net.BlockPayload;
import com.example.cursedshenanigans.net.DashPayload;
import com.example.cursedshenanigans.net.HintPayload;
import com.example.cursedshenanigans.net.KitSyncPayload;
import com.example.cursedshenanigans.net.UseMovePayload;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.particle.EndRodParticle;
import com.example.cursedshenanigans.ModParticles;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class CursedShenanigansClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(CursedShenanigans.id("jujutsu_kaisen"));

	/**
	 * Default keys, in the same order as {@link Input#ALL}. The Roblox game uses 1 to 4 for skills, but those are the
	 * hotbar here, so Z X C V are used instead. Everything is rebindable in Options > Controls > Key Binds.
	 */
	private static final int[] DEFAULT_KEYS = {
			InputConstants.KEY_Z, // slot 1
			InputConstants.KEY_X, // slot 2
			InputConstants.KEY_C, // slot 3
			InputConstants.KEY_V, // slot 4
			InputConstants.KEY_R, // special (Limitless)
			InputConstants.KEY_G, // Six Eyes toggle
			InputConstants.KEY_H  // 0.2 Second Domain
	};

	private static final KeyMapping[] KEYS = new KeyMapping[Input.ALL.length];
	private static KeyMapping dashKey;
	private static KeyMapping blockKey;
	private static KeyMapping ultimateKey;
	private static boolean blockHeld = false;

	// ---- HUD layout, in GUI pixels. The awakening bar sits HUD_BOTTOM_OFFSET above the bottom of the screen and the
	// ability slots stack on top of it. 62 clears the hotbar, XP bar, hearts and hunger (and one extra row of armor
	// or absorption). Raise it if your status bars stack higher.
	private static final int HUD_BOTTOM_OFFSET = 50;
	private static final int SLOT_COUNT = 7;
	private static final int SLOT_MAX_WIDTH = 54;
	/** Slot height depends on how many lines the longest move name needs; recomputed every frame. */
	private static int slotHeight = 30;
	private static final int SLOT_GAP = 2;
	private static final int BAR_HEIGHT = 4;

	private static final int COLOR_READY = 0xFFB08CFF;
	private static final int COLOR_AWAKENED = 0xFF7FD4FF;
	private static final int COLOR_COMBO = 0xFFFF5CF0;
	private static final int COLOR_COOLDOWN = 0xFF3A3A3A;

	@Override
	public void onInitializeClient() {
		ParticleProviderRegistry.getInstance().register(ModParticles.BLUE_GLOW, EndRodParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(ModParticles.RED_GLOW, EndRodParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(ModParticles.PURPLE_GLOW, EndRodParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(ModParticles.VOID_WISP, EndRodParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(ModParticles.BLACK_SPARK, EndRodParticle.Provider::new);
		// Tiny blue eye sparks: a fraction of the normal size, gone after about half a second.
		ParticleProviderRegistry.getInstance().register(ModParticles.EYE_SPARK, sprites -> {
			EndRodParticle.Provider inner = new EndRodParticle.Provider(sprites);
			return (options, level, x, y, z, xa, ya, za, random) -> {
				var particle = inner.createParticle(options, level, x, y, z, xa, ya, za, random);
				particle.scale(0.45f);
				particle.setLifetime(8 + random.nextInt(6));
				return particle;
			};
		});
		// Short-lived Blue and Red for the Hollow Purple charge: gone four ticks after they appear.
		for (var shortLived : new net.minecraft.core.particles.SimpleParticleType[] {ModParticles.BLUE_SHORT, ModParticles.RED_SHORT}) {
			ParticleProviderRegistry.getInstance().register(shortLived, sprites -> {
				EndRodParticle.Provider inner = new EndRodParticle.Provider(sprites);
				return (options, level, x, y, z, xa, ya, za, random) -> {
					var particle = inner.createParticle(options, level, x, y, z, xa, ya, za, random);
					particle.setLifetime(4);
					return particle;
				};
			});
		}
		// The splotches are the same kind of particle as the others but drawn 8 to 16 times bigger, in random sizes.
		for (var splotch : ModParticles.SPLOTCHES) {
			ParticleProviderRegistry.getInstance().register(splotch, sprites -> {
				EndRodParticle.Provider inner = new EndRodParticle.Provider(sprites);
				return (options, level, x, y, z, xa, ya, za, random) -> {
					var particle = inner.createParticle(options, level, x, y, z, xa, ya, za, random);
					particle.scale(8.0f + random.nextFloat() * 8.0f); // every splotch a different size
					return particle;
				};
			});
		}

		for (int grade = 0; grade < com.example.cursedshenanigans.ModEntities.TYPES.length; grade++) {
			final int g = grade;
			Identifier texture = CursedShenanigans.id("textures/entity/" + com.example.cursedshenanigans.ModEntities.IDS[g] + ".png");
			net.minecraft.client.model.geom.ModelLayerLocation layer = new net.minecraft.client.model.geom.ModelLayerLocation(
					CursedShenanigans.id(com.example.cursedshenanigans.ModEntities.IDS[g]), "main");
			net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(layer, () -> CurseModel.createLayer(g));
			float shadow = com.example.cursedshenanigans.ModEntities.WIDTH[g] * 0.5f;
			net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(
					com.example.cursedshenanigans.ModEntities.TYPES[g],
					context -> new CurseRenderer(context, new CurseModel(context.bakeLayer(layer)), texture, shadow));
		}

		for (Input input : Input.ALL) {
			KEYS[input.id()] = KeyMappingHelper.registerKeyMapping(new KeyMapping(
					"key." + CursedShenanigans.MOD_ID + "." + input.key,
					InputConstants.Type.KEYBOARD,
					DEFAULT_KEYS[input.id()],
					CATEGORY
			));
		}

		// Dash (Q, like the game) and Block (F, like the game). Both clash with vanilla keys (drop item, swap hands):
		// rebind one side under Options > Controls > Key Binds.
		dashKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key." + CursedShenanigans.MOD_ID + ".dash", InputConstants.Type.KEYBOARD, InputConstants.KEY_Q, CATEGORY));
		blockKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key." + CursedShenanigans.MOD_ID + ".block", InputConstants.Type.KEYBOARD, InputConstants.KEY_F, CATEGORY));

		// Hold this with Z X C V to use the ultimate version of that slot.
		ultimateKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key." + CursedShenanigans.MOD_ID + ".ultimate", InputConstants.Type.KEYBOARD, InputConstants.KEY_LALT, CATEGORY));

		ClientPlayNetworking.registerGlobalReceiver(HintPayload.TYPE,
				(payload, context) -> ClientKitState.showHint(payload.message()));
		ClientPlayNetworking.registerGlobalReceiver(com.example.cursedshenanigans.net.AwakenedPayload.TYPE,
				(payload, context) -> ClientAwakened.apply(payload));
		ClientPlayNetworking.registerGlobalReceiver(AnimPayload.TYPE,
				(payload, context) -> ClientAnim.apply(payload));
		ClientPlayNetworking.registerGlobalReceiver(KitSyncPayload.TYPE,
				(payload, context) -> ClientKitState.apply(payload));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ClientKitState.tick();
			EyeParticles.tick(client);
			ClientAnim.tick();
			updateFovEffects(client);
			if (client.player == null) {
				return;
			}
			for (Input input : Input.ALL) {
				while (KEYS[input.id()].consumeClick()) {
					ClientPlayNetworking.send(new UseMovePayload(input.id(), ultimateKey.isDown()));
				}
			}
			while (dashKey.consumeClick()) {
				int forward = (client.options.keyUp.isDown() ? 1 : 0) - (client.options.keyDown.isDown() ? 1 : 0);
				int strafe = (client.options.keyRight.isDown() ? 1 : 0) - (client.options.keyLeft.isDown() ? 1 : 0);
				ClientPlayNetworking.send(new DashPayload(forward, strafe));
			}
			while (blockKey.consumeClick()) {
				// presses are tracked through isDown below; this only drains the queue
			}
			boolean down = blockKey.isDown();
			if (down != blockHeld) {
				blockHeld = down;
				ClientPlayNetworking.send(new BlockPayload(down));
			}
		});

		HudElementRegistry.addLast(CursedShenanigans.id("jujutsu_kaisen_hud"), CursedShenanigansClient::renderHud);
	}

	/**
	 * Draws, centred above the hotbar: a status line, seven ability slots (Z X C V, Teleport, Six Eyes, 0.2 Second
	 * Domain), the level and experience line, and the cursed energy bar underneath. While the ultimate key is held,
	 * the four skill slots show their ultimate moves. Every slot shows its cursed energy cost, or the level it unlocks at.
	 */
	private static void renderHud(GuiGraphicsExtractor graphics, DeltaTracker tickCounter) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}

		int screenW = mc.getWindow().getGuiScaledWidth();
		int screenH = mc.getWindow().getGuiScaledHeight();
		boolean ultimate = ultimateKey.isDown();
		boolean combo = ClientKitState.comboActive();

		int slotW = Math.min(SLOT_MAX_WIDTH, (screenW - 24 - SLOT_GAP * (SLOT_COUNT - 1)) / SLOT_COUNT);
		slotW = Math.max(34, slotW);
		int totalW = slotW * SLOT_COUNT + SLOT_GAP * (SLOT_COUNT - 1);
		int left = (screenW - totalW) / 2;

		Input[] slots = {
				Input.SLOT_1, Input.SLOT_2, Input.SLOT_3, Input.SLOT_4, Input.SPECIAL,
				Input.AWAKEN, Input.ZERO_POINT_TWO
		};
		int maxLines = 1;
		for (Input in : slots) {
			Move named = displayMove(in, ultimate, combo);
			maxLines = Math.max(maxLines, Math.min(3, wrap(mc, named.shortName, slotW - 4).size()));
		}
		slotHeight = 12 + maxLines * 9 + 11;

		int barY = screenH - HUD_BOTTOM_OFFSET;
		int slotsY = barY - 14 - slotHeight;
		int labelY = slotsY - 10;

		if (ClientKitState.hintTicks > 0 && !ClientKitState.hint.isEmpty()) {
			drawCentered(graphics, mc, ClientKitState.hint, screenW / 2, labelY - 12, 0xFFFFE8A0);
		}

		// Status line above the slots
		String label;
		int labelColor;
		if (combo && ClientKitState.level >= Move.HOLLOW_PURPLE_NUKE.unlockLevel) {
			label = "[" + keyName(Input.SLOT_2) + "] with ultimate: Max Purple  " + ((ClientKitState.comboTicks + 19) / 20) + "s";
			labelColor = COLOR_COMBO;
		} else if (ClientKitState.sixEyes) {
			label = "Six Eyes active";
			labelColor = 0xFFBFE6FF;
		} else {
			label = "Hold [" + ultimateKey.getTranslatedKeyMessage().getString() + "] for ultimates";
			labelColor = 0xFFE6D5FF;
		}
		drawCentered(graphics, mc, label, screenW / 2, labelY, labelColor);

		for (int i = 0; i < slots.length; i++) {
			drawSlot(graphics, mc, slots[i], left + i * (slotW + SLOT_GAP), slotsY, slotW, ultimate, combo);
		}

		// Level and experience line
		String xpText = ClientKitState.xpToNext > 0
				? "Lv " + ClientKitState.level + "   XP " + ClientKitState.xp + "/" + ClientKitState.xpToNext
				: "Lv " + ClientKitState.level + " (MAX)";
		drawCentered(graphics, mc, xpText, screenW / 2, barY - 11, 0xFFE6D5FF);

		// Cursed energy bar
		float fraction = ClientKitState.maxCe <= 0 ? 0f : ClientKitState.ce / ClientKitState.maxCe;
		int filled = (int) (totalW * Math.max(0f, Math.min(1f, fraction)));
		graphics.fill(left - 1, barY - 1, left + totalW + 1, barY + BAR_HEIGHT + 1, 0xFF000000);
		graphics.fill(left, barY, left + totalW, barY + BAR_HEIGHT, 0xFF101830);
		graphics.fill(left, barY, left + filled, barY + BAR_HEIGHT, ClientKitState.sixEyes ? COLOR_AWAKENED : 0xFF3A7BFF);
		String ceText = "CE " + (int) ClientKitState.ce + "/" + (int) ClientKitState.maxCe;
		drawCentered(graphics, mc, ceText, screenW / 2, barY + BAR_HEIGHT + 2, 0xFFBFD8FF);
	}

	private static Move displayMove(Input input, boolean ultimate, boolean combo) {
		if (input == Input.SLOT_2 && ultimate && combo && ClientKitState.level >= Move.HOLLOW_PURPLE_NUKE.unlockLevel) {
			return Move.HOLLOW_PURPLE_NUKE;
		}
		return input.move(ultimate);
	}

	private static void drawSlot(GuiGraphicsExtractor graphics, Minecraft mc, Input input, int x, int y, int w,
			boolean ultimate, boolean combo) {
		Move move = displayMove(input, ultimate, combo);
		boolean nuke = move == Move.HOLLOW_PURPLE_NUKE;
		// The nuke has no cooldown of its own; it uses Red MAX's.
		Move cooldownMove = nuke ? Move.REVERSAL_RED_MAX : move;

		boolean locked = ClientKitState.level < move.unlockLevel;
		int cost = Math.round(move.ceCost * (ClientKitState.sixEyes ? Balance.SIX_EYES_COST_MULT : 1f));
		boolean affordable = ClientKitState.ce >= cost;
		int cooldown = ClientKitState.COOLDOWNS[cooldownMove.ordinal()];
		int total = Math.max(1, cooldownMove.cooldownTicks);
		boolean usable = !locked && cooldown <= 0 && affordable;
		boolean sixEyesOn = input == Input.AWAKEN && ClientKitState.sixEyes;

		int border;
		if (locked) {
			border = 0xFF2A2A2A;
		} else if (!usable) {
			border = COLOR_COOLDOWN;
		} else if (nuke) {
			border = COLOR_COMBO;
		} else if (sixEyesOn || (ultimate && input.move(true) != input.move(false))) {
			border = COLOR_AWAKENED;
		} else {
			border = COLOR_READY;
		}

		graphics.fill(x - 1, y - 1, x + w + 1, y + slotHeight + 1, border);
		graphics.fill(x, y, x + w, y + slotHeight, 0xE0101018);

		if (!locked && cooldown > 0) {
			int cover = (int) (slotHeight * Math.min(1f, cooldown / (float) total));
			graphics.fill(x, y, x + w, y + cover, 0xB0000000);
		}

		int dim = 0xFF8A8A96;
		int textColor = usable ? 0xFFE6D5FF : dim;
		drawCentered(graphics, mc, "[" + keyName(input) + "]", x + w / 2, y + 2, textColor);
		List<String> nameLines = wrap(mc, move.shortName, w - 4);
		for (int line = 0; line < Math.min(3, nameLines.size()); line++) {
			drawCentered(graphics, mc, nameLines.get(line), x + w / 2, y + 12 + line * 9, usable ? 0xFFFFFFFF : dim);
		}
		String bottom = locked ? "Lv " + move.unlockLevel
				: input == Input.AWAKEN ? (sixEyesOn ? "ON" : "OFF") : cost + " CE";
		int bottomColor = locked ? 0xFFFF7070 : (!affordable ? 0xFFFF9A5A : 0xFF9CC8FF);
		drawCentered(graphics, mc, bottom, x + w / 2, y + slotHeight - 10, bottomColor);
		if (!locked && cooldown > 0) {
			String seconds = ((cooldown + 19) / 20) + "s";
			graphics.text(mc.font, seconds, x + w - mc.font.width(seconds) - 2, y + 2, 0xFFFFFFFF, true);
		}
	}

	private static boolean fovSaved = false;
	private static double savedFovScale = 1.0;

	/** While the 0.2 Domain's Speed XV is active the FOV effect scale is set to 0 (so the screen does not stretch), then restored. */
	private static void updateFovEffects(Minecraft client) {
		boolean rushing = false;
		if (client.player != null) {
			net.minecraft.world.effect.MobEffectInstance speed = client.player.getEffect(net.minecraft.world.effect.MobEffects.SPEED);
			rushing = speed != null && speed.getAmplifier() >= 10;
		}
		if (rushing && !fovSaved) {
			savedFovScale = client.options.fovEffectScale().get();
			client.options.fovEffectScale().set(0.0);
			fovSaved = true;
		} else if (!rushing && fovSaved) {
			client.options.fovEffectScale().set(savedFovScale);
			fovSaved = false;
		}
	}

	/** Greedy word wrap using the real font widths. */
	private static List<String> wrap(Minecraft mc, String text, int maxWidth) {
		List<String> lines = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		for (String word : text.split(" ")) {
			String candidate = current.length() == 0 ? word : current + " " + word;
			if (current.length() > 0 && mc.font.width(candidate) > maxWidth) {
				lines.add(current.toString());
				current = new StringBuilder(word);
			} else {
				current = new StringBuilder(candidate);
			}
		}
		if (current.length() > 0) {
			lines.add(current.toString());
		}
		return lines;
	}

	private static void drawCentered(GuiGraphicsExtractor graphics, Minecraft mc, String text, int centerX, int y, int color) {
		graphics.text(mc.font, text, centerX - mc.font.width(text) / 2, y, color, true);
	}

	private static String keyName(Input input) {
		return KEYS[input.id()].getTranslatedKeyMessage().getString();
	}
}
