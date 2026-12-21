package me.Azz_9.screenshot_overhaul.mixin;

import static me.Azz_9.screenshot_overhaul.client.config.ConfigFlexLib.RotationDirection.TO_RIGHT;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.CubeMap;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.Azz_9.screenshot_overhaul.client.config.ConfigFlexLib;
import me.Azz_9.screenshot_overhaul.client.renderState.PanoramaThumbnailRenderQueue;
import me.Azz_9.screenshot_overhaul.client.renderState.PanoramaThumbnailRenderState;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {

	@Inject(method = "render", at = @At("HEAD"))
	private void onRenderHead(CallbackInfo ci) {
		for (PanoramaThumbnailRenderState state : PanoramaThumbnailRenderQueue.drain()) {
			state.cubeMap().renderToArea(
					state.width(), state.height(),
					state.pitch(), state.yaw()
			);
		}
	}

	@WrapOperation(
			method = "render",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/renderer/CubeMap;render(FF)V"
			)
	)
	private void wrapCubeMapRender(CubeMap instance, float rotXInDegrees, float rotYInDegrees, Operation<Void> original) {
		original.call(
				instance,
				(float) ConfigFlexLib.verticalAngle.getValue(),
				ConfigFlexLib.startingHorizontalAngle.getValue() + rotYInDegrees *
						ConfigFlexLib.rotationSpeed.getValue() *
						(ConfigFlexLib.rotationDirection.getValue() == TO_RIGHT ? -0.1f : 0.1f)
		);
	}
}
