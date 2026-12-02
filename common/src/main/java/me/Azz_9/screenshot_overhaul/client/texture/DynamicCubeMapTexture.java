package me.Azz_9.screenshot_overhaul.client.texture;

import static me.Azz_9.screenshot_overhaul.Constants.MOD_ID;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import net.minecraft.client.renderer.texture.TextureResources;

import org.jspecify.annotations.NonNull;

public final class DynamicCubeMapTexture {

	private DynamicCubeMapTexture() {
	}

	// MC_COPY Partially copied from net.minecraft.client.renderer.texture.CubemapTextureProvider.createTexture()
	public static @NonNull TextureResources upload(@NonNull NativeImage[] images) {
		GpuDevice device = RenderSystem.getDevice();

		int width = images[0].getWidth();
		int height = images[0].getHeight();

		GpuTexture texture = device.createTexture(
				() -> MOD_ID + "_panorama",
				21,
				GpuFormat.RGBA8_UNORM,
				width,
				height,
				6,
				1
		);

		GpuTextureView textureView = device.createTextureView(texture);

		for (int face = 0; face < 6; face++) {
			device.createCommandEncoder().writeToTexture(
					texture,
					images[face].getPixelBytes(),
					0,
					face,
					0,
					0,
					width,
					height
			);
		}

		// Same sampler as the former AbstractTexture default
		return new TextureResources(
				texture,
				textureView,
				RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.NEAREST, FilterMode.LINEAR, false)
		);
	}
}
