package com.example.cursedshenanigans.client;

import com.example.cursedshenanigans.CursedShenanigans;
import com.example.cursedshenanigans.Fx;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Skin variants for the kit. Everyone wears a black bandana across the eyes (two pixels thick, wrapped round the head).
 * When a player awakens, the bandana drops to their neck (the top of the torso) and every black pixel inside the face
 * (the 6 by 6 centre, not the outer ring of pixels) turns Lapse Blue, so their eyes glow. Both layers of the head and
 * the torso are edited.
 *
 * The copy is built once per skin, in the background; until it is ready the normal skin is shown.
 * Downloaded skins are fetched again from their URL (the game does not keep a readable copy), default skins are read
 * from the resources.
 */
public final class EyeSkins {
	/** Pixels with every colour channel at or below this (out of 255) count as black. */
	private static final int BLACK_LIMIT = 38;

	/** Where the bandana sits on the head: the two pixel rows of the eyes in the usual skin layout (face rows start at y 8). */
	private static final int EYE_ROW = 12;
	/** Bandana thickness in pixels. */
	private static final int BAND = 2;
	/** Top rows of the torso, where the dropped bandana sits (the base torso starts at y 20, the jacket layer at y 36). */
	private static final int NECK_ROW = 20;
	private static final int JACKET_NECK_ROW = 36;
	private static final int BANDANA_COLOR = 0xFF101010; // opaque near-black (alpha, blue, green, red)

	private record Variants(ClientAsset.ResourceTexture up, ClientAsset.ResourceTexture down) {
	}

	private static final Map<Identifier, Variants> READY = new ConcurrentHashMap<>();
	private static final Set<Identifier> STARTED = ConcurrentHashMap.newKeySet();

	private EyeSkins() {
	}

	/**
	 * The skin with the bandana over the eyes ({@code awakened} false) or dropped round the neck with glowing blue eyes
	 * ({@code awakened} true). The original skin is returned while the copies are still being made (or if they could not be).
	 */
	public static PlayerSkin forState(PlayerSkin skin, boolean awakened) {
		ClientAsset.Texture body = skin.body();
		if (body == null) {
			return skin;
		}
		Identifier key = body.texturePath();
		Variants ready = READY.get(key);
		if (ready != null) {
			return new PlayerSkin(awakened ? ready.down() : ready.up(), skin.cape(), skin.elytra(), skin.model(), skin.secure());
		}
		if (STARTED.add(key)) {
			start(body, key);
		}
		return skin;
	}

	private static void start(ClientAsset.Texture body, Identifier key) {
		if (body instanceof ClientAsset.DownloadedTexture downloaded) {
			String url = downloaded.url();
			CompletableFuture.runAsync(() -> {
				try {
					URLConnection connection = URI.create(url).toURL().openConnection();
					connection.setConnectTimeout(8000);
					connection.setReadTimeout(8000);
					try (InputStream in = connection.getInputStream()) {
						finish(key, NativeImage.read(in.readAllBytes()));
					}
				} catch (Exception e) {
					CursedShenanigans.LOGGER.warn("Could not make blue eyes for skin {}: {}", key, e.toString());
				}
			});
		} else {
			try {
				var resource = Minecraft.getInstance().getResourceManager().getResource(key);
				if (resource.isPresent()) {
					try (InputStream in = resource.get().open()) {
						finish(key, NativeImage.read(in));
					}
				}
			} catch (Exception e) {
				CursedShenanigans.LOGGER.warn("Could not make blue eyes for skin {}: {}", key, e.toString());
			}
		}
	}

	/** Builds the recoloured copy of {@code source} and registers it as a texture on the main thread. */
	private static void finish(Identifier key, NativeImage source) {
		if (source.getWidth() != 64 || source.getHeight() != 64) {
			source.close(); // old 64x32 skins are left alone
			return;
		}
		int[] pixels = source.getPixelsABGR(); // alpha, blue, green, red from the top byte down
		source.close();
		int blue = 0xFF000000 | ((Fx.BLUE & 0xFF) << 16) | (Fx.BLUE & 0xFF00) | ((Fx.BLUE >> 16) & 0xFF);

		// Bandana over the eyes: base and hat layers of the whole head (right, front, left, back), two rows.
		int[] up = pixels.clone();
		band(up, 0, 31, EYE_ROW);
		band(up, 32, 63, EYE_ROW);

		// Awake: black pixels in the middle of the face turn blue, and the bandana hangs round the neck.
		int[] down = pixels.clone();
		recolor(down, 9, blue);   // base layer face: x 8-15, so the inner 6 pixels are 9-14
		recolor(down, 41, blue);  // hat layer face: x 40-47
		band(down, 16, 39, NECK_ROW);        // torso: right side, front, left side, back
		band(down, 16, 39, JACKET_NECK_ROW); // and the same on the jacket layer so clothes do not hide it

		NativeImage upImage = toImage(up);
		NativeImage downImage = toImage(down);
		Minecraft.getInstance().execute(() -> {
			String name = Integer.toHexString(key.hashCode()) + Integer.toHexString(key.getPath().hashCode());
			READY.put(key, new Variants(register("eyes/up_" + name, upImage), register("eyes/down_" + name, downImage)));
		});
	}

	private static NativeImage toImage(int[] pixels) {
		NativeImage image = new NativeImage(NativeImage.Format.RGBA, 64, 64, false);
		for (int y = 0; y < 64; y++) {
			for (int x = 0; x < 64; x++) {
				image.setPixelABGR(x, y, pixels[y * 64 + x]);
			}
		}
		return image;
	}

	private static ClientAsset.ResourceTexture register(String path, NativeImage image) {
		Identifier id = CursedShenanigans.id(path);
		DynamicTexture texture = new DynamicTexture(() -> "cursed skin " + id, image);
		Minecraft.getInstance().getTextureManager().register(id, texture);
		texture.upload();
		return new ClientAsset.ResourceTexture(id, id);
	}

	/** Fills {@code BAND} rows of pixels starting at {@code firstRow}, from column {@code fromX} to {@code toX}, with the bandana colour. */
	private static void band(int[] pixels, int fromX, int toX, int firstRow) {
		for (int y = firstRow; y < firstRow + BAND; y++) {
			for (int x = fromX; x <= toX; x++) {
				pixels[y * 64 + x] = BANDANA_COLOR;
			}
		}
	}

	/** Turns black pixels in the 6 by 6 square starting at (faceX, 9) blue. */
	private static void recolor(int[] pixels, int faceX, int blue) {
		for (int y = 9; y <= 14; y++) {
			for (int x = faceX; x < faceX + 6; x++) {
				int p = pixels[y * 64 + x];
				int alpha = p >>> 24;
				int r = p & 0xFF;
				int g = (p >> 8) & 0xFF;
				int b = (p >> 16) & 0xFF;
				if (alpha != 0 && r <= BLACK_LIMIT && g <= BLACK_LIMIT && b <= BLACK_LIMIT) {
					pixels[y * 64 + x] = blue;
				}
			}
		}
	}
}
