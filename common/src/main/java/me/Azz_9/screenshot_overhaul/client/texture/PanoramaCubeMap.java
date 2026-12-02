package me.Azz_9.screenshot_overhaul.client.texture;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;

import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.OptionalDouble;

import me.Azz_9.screenshot_overhaul.client.panorama.PanoramaHolder;

// MC_COPY Class partially copied from net.minecraft.client.renderer.CubeMap
public class PanoramaCubeMap implements AutoCloseable {

	private static final float Z_NEAR = 0.05F;
	private static final float Z_FAR = 10.0F;
	private static final float FOV = 85.0F;

	private final @NonNull Identifier location;
	private final @NonNull GpuBuffer vertexBuffer;
	private final @NonNull ProjectionMatrixBuffer projectionMatrixBuffer;
	private boolean textureReady = false;

	private @Nullable TextureTarget offscreenTarget;

	public PanoramaCubeMap(final @NonNull Identifier location) {
		this.location = location;
		this.vertexBuffer = initializeVertices();
		this.projectionMatrixBuffer = new ProjectionMatrixBuffer("panorama_widget");
	}

	/**
	 * Charge les images et enregistre la DynamicCubeMapTexture.
	 * Doit être appelé sur le main thread après le chargement async des images.
	 */
	public void uploadTexture(@NonNull NativeImage[] images) {
		RenderSystem.assertOnRenderThread();
		PanoramaHolder.register(images, location);
		this.textureReady = true;
	}

	/**
	 * Rend la cubemap dans une zone précise du main render target.
	 *
	 * @param width, height  Zone en pixels écran (coordonnées GUI)
	 * @param rotX, rotY           Rotation en degrés
	 */
	public void renderToArea(int width, int height, float rotX, float rotY) {
		if (!textureReady) return;

		RenderSystem.assertOnRenderThread();

		double scale = MINECRAFT.getWindow().getGuiScale();
		int physicalWidth = (int)(width * scale);
		int physicalHeight = (int)(height * scale);

		if (offscreenTarget == null
				|| offscreenTarget.width != physicalWidth
				|| offscreenTarget.height != physicalHeight) {
			if (offscreenTarget != null) offscreenTarget.destroyBuffers();
			offscreenTarget = new TextureTarget("Panorama Widget Offscreen", physicalWidth, physicalHeight, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
		}

		// Projection adaptée aux dimensions de la zone, pas de la fenêtre
		Matrix4f projectionMatrix = new Matrix4f().perspective(
				(float) Math.toRadians(FOV),
				(float) width / height,
				Z_NEAR,
				Z_FAR
		);

		if (offscreenTarget.getColorTextureView() == null) return;

		RenderSystem.backupProjectionMatrix();
		RenderSystem.setProjectionMatrix(
				projectionMatrixBuffer.getBuffer(projectionMatrix),
				ProjectionType.PERSPECTIVE
		);

		RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
		GpuBuffer indexBuffer = indices.getBuffer(36);

		Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
		modelViewStack.pushMatrix();
		modelViewStack.rotationX((float) Math.PI);
		modelViewStack.rotateX(rotX * (float) (Math.PI / 180.0));
		modelViewStack.rotateY(rotY * (float) (Math.PI / 180.0));

		GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms().writeTransform(
				new Matrix4f(modelViewStack),
				new Vector4f(1f, 1f, 1f, 1f),
				new Vector3f(),
				new Matrix4f()
		);
		modelViewStack.popMatrix();

		try (RenderPass renderPass = RenderSystem.getDevice()
				.createCommandEncoder()
				.createRenderPass(
						() -> "Panorama Widget",
						RenderPassLayouts.COLOR_DEPTH,
						offscreenTarget.getColorTextureView(),
						Optional.of(new Vector4f(255, 0, 0, 0)), // clear noir
						offscreenTarget.getDepthTextureView(),
						OptionalDouble.of(1.0)
				)) {

			renderPass.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.PANORAMA, renderPass.activeSubpass()));
			RenderSystem.bindDefaultUniforms(renderPass);
			renderPass.setVertexBuffer(0, vertexBuffer.slice());
			renderPass.setIndexBuffer(indexBuffer, indices.type());
			renderPass.setUniform("DynamicTransforms", dynamicTransforms);

			TextureHandle texture = MINECRAFT.getTextureManager().getTexture(this.location);
			renderPass.setUniform("Sampler0", texture.textureView(), texture.sampler());
			renderPass.drawIndexed(36, 1, 0, 0, 0);
		}

		RenderSystem.restoreProjectionMatrix();
	}

	@Override
	public void close() {
		this.vertexBuffer.close();
		this.projectionMatrixBuffer.close();
		if (offscreenTarget != null) offscreenTarget.destroyBuffers();
		PanoramaHolder.release(this.location);
		this.textureReady = false;
	}

	private static @NonNull GpuBuffer initializeVertices() {
		try (ByteBufferBuilder byteBufferBuilder = ByteBufferBuilder.exactlySized(DefaultVertexFormat.POSITION.getVertexSize() * 4 * 6)) {
			BufferBuilder bufferBuilder = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION);
			bufferBuilder.addVertex(-1.0f, -1.0f, 1.0f);
			bufferBuilder.addVertex(-1.0f, 1.0f, 1.0f);
			bufferBuilder.addVertex(1.0f, 1.0f, 1.0f);
			bufferBuilder.addVertex(1.0f, -1.0f, 1.0f);
			bufferBuilder.addVertex(1.0f, -1.0f, 1.0f);
			bufferBuilder.addVertex(1.0f, 1.0f, 1.0f);
			bufferBuilder.addVertex(1.0f, 1.0f, -1.0f);
			bufferBuilder.addVertex(1.0f, -1.0f, -1.0f);
			bufferBuilder.addVertex(1.0f, -1.0f, -1.0f);
			bufferBuilder.addVertex(1.0f, 1.0f, -1.0f);
			bufferBuilder.addVertex(-1.0f, 1.0f, -1.0f);
			bufferBuilder.addVertex(-1.0f, -1.0f, -1.0f);
			bufferBuilder.addVertex(-1.0f, -1.0f, -1.0f);
			bufferBuilder.addVertex(-1.0f, 1.0f, -1.0f);
			bufferBuilder.addVertex(-1.0f, 1.0f, 1.0f);
			bufferBuilder.addVertex(-1.0f, -1.0f, 1.0f);
			bufferBuilder.addVertex(-1.0f, -1.0f, -1.0f);
			bufferBuilder.addVertex(-1.0f, -1.0f, 1.0f);
			bufferBuilder.addVertex(1.0f, -1.0f, 1.0f);
			bufferBuilder.addVertex(1.0f, -1.0f, -1.0f);
			bufferBuilder.addVertex(-1.0f, 1.0f, 1.0f);
			bufferBuilder.addVertex(-1.0f, 1.0f, -1.0f);
			bufferBuilder.addVertex(1.0f, 1.0f, -1.0f);
			bufferBuilder.addVertex(1.0f, 1.0f, 1.0f);
			MeshData meshData = bufferBuilder.buildOrThrow();
			try {
				GpuBuffer gpuBuffer = RenderSystem.getDevice().createBuffer(() -> "Cube map vertex buffer", 32, meshData.vertexBuffer());
				meshData.close();
				return gpuBuffer;
			} catch (Throwable throwable) {
				try {
					meshData.close();
				} catch (Throwable throwable2) {
					throwable.addSuppressed(throwable2);
				}
				throw throwable;
			}
		}
	}

	public @Nullable TextureTarget getOffscreenTarget() {
		return offscreenTarget;
	}
}
