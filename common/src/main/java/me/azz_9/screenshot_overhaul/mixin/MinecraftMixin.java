package me.azz_9.screenshot_overhaul.mixin;

import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;

import me.azz_9.screenshot_overhaul.CommonClass;
import me.azz_9.screenshot_overhaul.client.config.Config;
import me.azz_9.screenshot_overhaul.client.panorama.PanoramaCapture;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

	@Inject(method = "handleGlobalKeyPress", at = @At("HEAD"), cancellable = true)
	private void onHandleGlobalKeyPress(InputConstants.Key key, boolean controlDown, CallbackInfoReturnable<Boolean> cir) {
		if (CommonClass.handleGlobalKeyPressHook(key)) {
			cir.setReturnValue(true);
		}
	}

	// panorama

	@Expression("4096")
	@ModifyExpressionValue(method = "grabPanoramixScreenshot", at = @At("MIXINEXTRAS:EXPRESSION"))
	private int changeResolution(int height, @Local(name = "downscaleFactor") int downscaleFactor) {
		return Config.panoramaResolution.value() * downscaleFactor;
	}

	@Inject(method = "grabPanoramixScreenshot", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;enablePanoramicMode()V"))
	private void setPanoramaContext(File folder, CallbackInfoReturnable<Component> cir) {
		PanoramaCapture.begin(folder);
	}

	@Inject(
			method = "grabPanoramixScreenshot",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/Screenshot;grab(Ljava/io/File;Ljava/lang/String;Lcom/mojang/blaze3d/pipeline/RenderTarget;ILjava/util/function/Consumer;)V"
			)
	)
	private void setCurrentFace(File folder, CallbackInfoReturnable<Component> cir, @Local(name = "i", type = int.class) int i) {
		PanoramaCapture.beginFace(i);
	}

	@ModifyReturnValue(method = "grabPanoramixScreenshot", at = @At("RETURN"))
	private Component panoramaSavedMessage(Component original) {
		return PanoramaCapture.end(original);
	}
}
