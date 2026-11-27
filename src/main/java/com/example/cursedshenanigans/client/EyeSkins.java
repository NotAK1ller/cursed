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
 * Awakened players get glowing blue eyes: a copy of their skin in which every black pixel inside the face (the 6 by 6
 * centre, not the outer ring of pixels) is Lapse Blue. Done for both the base face layer and the hat layer.
 *
 * The copy is built once per skin, in the background; until it is ready the normal skin is shown.
 * Downloaded skins are fetched again from their URL (the game does not keep a readable copy), default skins are read
 * from the resources.
 */
public final class EyeSkins {
	/** Pixels with every colour channel at or below this (out of 255) count as black. */
	private static final int BLACK_LIMIT = 38;

	private static final Map<Identifier, ClientAsset.ResourceTexture> READY = new ConcurrentHashMap<>();
	private static final Set<Identifier> STARTED = ConcurrentHashMap.newKeySet();

	private EyeSkins() {
	}

	/** The skin with blue eyes, or the original while the copy is still being made (or if it could not be made). */
	public static PlayerSkin blueEyes(PlayerSkin skin) {
		ClientAsset.Texture body = skin.body();
		if (body == null) {
			return skin;
		}
		Identifier key = body.texturePath();
		ClientAsset.ResourceTexture ready = READY.get(key);
		if (ready != null) {
			return new PlayerSkin(ready, skin.cape(), skin.elytra(), skin.model(), skin.secure());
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
		recolor(pixels, 9, blue);   // base layer face: x 8-15, so the inner 6 pixels are 9-14
		recolor(pixels, 41, blue);  // hat layer face: x 40-47
		NativeImage copy = new NativeImage(NativeImage.Format.RGBA, 64, 64, false);
		for (int y = 0; y < 64; y++) {
			for (int x = 0; x < 64; x++) {
				copy.setPixelABGR(x, y, pixels[y * 64 + x]);
			}
		}
		Minecraft.getInstance().execute(() -> {
			Identifier id = CursedShenanigans.id("eyes/" + Integer.toHexString(key.hashCode()) + Integer.toHexString(key.getPath().hashCode()));
			DynamicTexture texture = new DynamicTexture(() -> "cursed eyes " + id, copy);
			Minecraft.getInstance().getTextureManager().register(id, texture);
			texture.upload();
			READY.put(key, new ClientAsset.ResourceTexture(id, id));
		});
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
