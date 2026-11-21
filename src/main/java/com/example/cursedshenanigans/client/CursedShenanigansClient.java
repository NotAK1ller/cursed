package com.example.cursedshenanigans.client;

import com.example.cursedshenanigans.Balance;
import com.example.cursedshenanigans.CursedShenanigans;
import com.example.cursedshenanigans.Input;
import com.example.cursedshenanigans.Move;
import com.example.cursedshenanigans.net.KitSyncPayload;
import com.example.cursedshenanigans.net.UseMovePayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class CursedShenanigansClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(CursedShenanigans.id("honoured_one"));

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
			InputConstants.KEY_G, // awaken (Six Eyes)
			InputConstants.KEY_H  // 0.2 Domain
	};

	private static final KeyMapping[] KEYS = new KeyMapping[Input.ALL.length];

	// ---- HUD layout, in GUI pixels. The awakening bar sits HUD_BOTTOM_OFFSET above the bottom of the screen and the
	// ability slots stack on top of it. 62 clears the hotbar, XP bar, hearts and hunger (and one extra row of armor
	// or absorption). Raise it if your status bars stack higher.
	private static final int HUD_BOTTOM_OFFSET = 62;
	private static final int SLOT_COUNT = 6;
	private static final int SLOT_MAX_WIDTH = 60;
	private static final int SLOT_HEIGHT = 26;
	private static final int SLOT_GAP = 3;
	private static final int BAR_HEIGHT = 5;

	private static final int COLOR_READY = 0xFFB08CFF;
	private static final int COLOR_AWAKENED = 0xFF7FD4FF;
	private static final int COLOR_COMBO = 0xFFFF5CF0;
	private static final int COLOR_COOLDOWN = 0xFF3A3A3A;

	@Override
	public void onInitializeClient() {
		for (Input input : Input.ALL) {
			KEYS[input.id()] = KeyMappingHelper.registerKeyMapping(new KeyMapping(
					"key." + CursedShenanigans.MOD_ID + "." + input.key,
					InputConstants.Type.KEYBOARD,
					DEFAULT_KEYS[input.id()],
					CATEGORY
			));
		}

		ClientPlayNetworking.registerGlobalReceiver(KitSyncPayload.TYPE,
				(payload, context) -> ClientKitState.apply(payload));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ClientKitState.tick();
			if (client.player == null) {
				return;
			}
			for (Input input : Input.ALL) {
				while (KEYS[input.id()].consumeClick()) {
					ClientPlayNetworking.send(new UseMovePayload(input.id()));
				}
			}
		});

		HudElementRegistry.addLast(CursedShenanigans.id("honoured_one_hud"), CursedShenanigansClient::renderHud);
	}

	/**
	 * Draws, centred above the hotbar: a status line, six ability slots (the four skills, the special, and the
	 * awaken key which becomes 0.2 Domain during Six Eyes), and the awakening bar underneath them.
	 */
	private static void renderHud(GuiGraphicsExtractor graphics, DeltaTracker tickCounter) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}

		int screenW = mc.getWindow().getGuiScaledWidth();
		int screenH = mc.getWindow().getGuiScaledHeight();
		boolean awakened = ClientKitState.awakened();
		boolean combo = ClientKitState.comboActive();

		int slotW = Math.min(SLOT_MAX_WIDTH, (screenW - 20 - SLOT_GAP * (SLOT_COUNT - 1)) / SLOT_COUNT);
		int totalW = slotW * SLOT_COUNT + SLOT_GAP * (SLOT_COUNT - 1);
		int left = (screenW - totalW) / 2;

		int barY = screenH - HUD_BOTTOM_OFFSET;
		int slotsY = barY - 3 - SLOT_HEIGHT;
		int labelY = slotsY - 11;

		// Status line above the slots
		String label;
		int labelColor;
		if (combo) {
			label = "[" + keyName(Input.SLOT_2) + "] Hollow Purple Nuke  " + ((ClientKitState.comboTicks + 19) / 20) + "s";
			labelColor = COLOR_COMBO;
		} else if (awakened) {
			label = "Six Eyes  " + ((ClientKitState.awakenedTicks + 19) / 20) + "s";
			labelColor = 0xFFBFE6FF;
		} else if (ClientKitState.awakeningBar >= 100f) {
			label = "[" + keyName(Input.AWAKEN) + "] Awaken";
			labelColor = 0xFFBFE6FF;
		} else {
			label = "Awakening  " + (int) ClientKitState.awakeningBar + "%";
			labelColor = 0xFFE6D5FF;
		}
		drawCentered(graphics, mc, label, screenW / 2, labelY, labelColor);

		// Ability slots
		Input[] slots = {
				Input.SLOT_1, Input.SLOT_2, Input.SLOT_3, Input.SLOT_4, Input.SPECIAL,
				awakened ? Input.ZERO_POINT_TWO : Input.AWAKEN
		};
		for (int i = 0; i < slots.length; i++) {
			drawSlot(graphics, mc, slots[i], left + i * (slotW + SLOT_GAP), slotsY, slotW, awakened, combo);
		}

		// Awakening bar: fills as you deal damage, drains while Six Eyes lasts
		float fraction = awakened
				? (float) ClientKitState.awakenedTicks / Balance.AWAKENED_DURATION_TICKS
				: ClientKitState.awakeningBar / Balance.MAX_AWAKENING;
		int filled = (int) (totalW * Math.max(0f, Math.min(1f, fraction)));
		graphics.fill(left - 1, barY - 1, left + totalW + 1, barY + BAR_HEIGHT + 1, 0xFF000000);
		graphics.fill(left, barY, left + totalW, barY + BAR_HEIGHT, 0xFF101830);
		graphics.fill(left, barY, left + filled, barY + BAR_HEIGHT, awakened ? COLOR_AWAKENED : 0xFF3A7BFF);
	}

	private static void drawSlot(GuiGraphicsExtractor graphics, Minecraft mc, Input input, int x, int y, int w,
			boolean awakened, boolean combo) {
		Move move = input.move(awakened);
		boolean nuke = input == Input.SLOT_2 && awakened && combo;
		if (nuke) {
			move = Move.HOLLOW_PURPLE_NUKE;
		}
		// The nuke has no cooldown of its own; it uses Red MAX's.
		Move cooldownMove = nuke ? Move.REVERSAL_RED_MAX : move;

		int cooldown = 0;
		int total = 1;
		boolean usable;
		if (input == Input.AWAKEN) {
			usable = ClientKitState.awakeningBar >= 100f;
		} else {
			cooldown = ClientKitState.COOLDOWNS[cooldownMove.ordinal()];
			total = Math.max(1, cooldownMove.cooldownTicks);
			usable = cooldown <= 0;
		}

		int border;
		if (!usable) {
			border = COLOR_COOLDOWN;
		} else if (nuke) {
			border = COLOR_COMBO;
		} else if (awakened || input == Input.AWAKEN) {
			border = COLOR_AWAKENED;
		} else {
			border = COLOR_READY;
		}

		graphics.fill(x - 1, y - 1, x + w + 1, y + SLOT_HEIGHT + 1, border);
		graphics.fill(x, y, x + w, y + SLOT_HEIGHT, 0xE0101018);

		if (input == Input.AWAKEN && !usable) {
			// Rises from the bottom as the awakening bar fills
			int rise = (int) (SLOT_HEIGHT * Math.min(1f, ClientKitState.awakeningBar / Balance.MAX_AWAKENING));
			graphics.fill(x, y + SLOT_HEIGHT - rise, x + w, y + SLOT_HEIGHT, 0x503A7BFF);
		}
		if (cooldown > 0) {
			// Dark cover that shrinks as the cooldown runs out
			int cover = (int) (SLOT_HEIGHT * Math.min(1f, cooldown / (float) total));
			graphics.fill(x, y, x + w, y + cover, 0xB0000000);
		}

		int textColor = usable ? 0xFFE6D5FF : 0xFF8A8A96;
		drawCentered(graphics, mc, "[" + keyName(input) + "]", x + w / 2, y + 3, textColor);
		drawCentered(graphics, mc, move.shortName, x + w / 2, y + 14, usable ? 0xFFFFFFFF : 0xFF8A8A96);
		if (cooldown > 0) {
			String seconds = ((cooldown + 19) / 20) + "s";
			graphics.text(mc.font, seconds, x + w - mc.font.width(seconds) - 2, y + 3, 0xFFFFFFFF, true);
		}
	}

	private static void drawCentered(GuiGraphicsExtractor graphics, Minecraft mc, String text, int centerX, int y, int color) {
		graphics.text(mc.font, text, centerX - mc.font.width(text) / 2, y, color, true);
	}

	private static String keyName(Input input) {
		return KEYS[input.id()].getTranslatedKeyMessage().getString();
	}
}
