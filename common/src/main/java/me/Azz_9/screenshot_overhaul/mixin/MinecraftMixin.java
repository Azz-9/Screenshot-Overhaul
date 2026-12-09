package me.Azz_9.screenshot_overhaul.mixin;

import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;

import me.Azz_9.screenshot_overhaul.CommonClass;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.panorama.PanoramaCaptureContext;
import me.Azz_9.screenshot_overhaul.client.panorama.PanoramaFaceContext;
import me.Azz_9.screenshot_overhaul.client.panorama.ScreenshotContext;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotFileNameParser;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

	@Inject(method = "handleKeybinds", at = @At("HEAD"))
	private void onHandleKeybinds(CallbackInfo ci) {
		CommonClass.handleKeybindsHook();
	}

	@Inject(method = "handleGlobalKeyPress", at = @At("HEAD"), cancellable = true)
	private void onHandleGlobalKeyPress(InputConstants.Key key, boolean controlDown, CallbackInfoReturnable<Boolean> cir) {
		if (CommonClass.handleGlobalKeyPressHook(key, controlDown)) {
			cir.setReturnValue(true);
		}
	}

	// panorama

	@Expression("4096")
	@ModifyExpressionValue(method = "grabPanoramixScreenshot", at = @At("MIXINEXTRAS:EXPRESSION"))
	private int changeResolution(int height, @Local(name = "downscaleFactor") int downscaleFactor) {
		return Config.getInstance().panoramaResolution.getValue() * downscaleFactor;
	}

	@Inject(method = "grabPanoramixScreenshot", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;enablePanoramicMode()V"))
	private void setPanoramaContext(File folder, CallbackInfoReturnable<Component> cir) {
		ScreenshotContext.capturingPanorama = true;
		ScreenshotContext.PANORAMA.set(new PanoramaCaptureContext(screenshot_overhaul$getPanoramaFolder(folder)));
	}

	@Inject(
			method = "grabPanoramixScreenshot",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/Screenshot;grab(Ljava/io/File;Ljava/lang/String;Lcom/mojang/blaze3d/pipeline/RenderTarget;ILjava/util/function/Consumer;)V"
			)
	)
	private void setCurrentFace(File folder, CallbackInfoReturnable<Component> cir, @Local(name = "i", type = int.class) int i) {
		PanoramaCaptureContext ctx = ScreenshotContext.PANORAMA.get();

		if (ctx != null) {
			ScreenshotContext.PANORAMA_FACE.set(new PanoramaFaceContext(ctx, i));
		}
	}

	@ModifyReturnValue(method = "grabPanoramixScreenshot", at = @At("RETURN"))
	private Component panoramaSavedMessage(Component original) {
		PanoramaCaptureContext ctx = ScreenshotContext.PANORAMA.get();
		ScreenshotContext.PANORAMA.remove();

		if (ctx != null && original.getContents() instanceof TranslatableContents contents && contents.getKey().equals("screenshot.success")) {
			File folder = ctx.panoramaFolder();
			Component link = Component.literal(folder.getName()).withStyle(style -> style
					.withUnderlined(true)
					.withClickEvent(new ClickEvent.OpenFile(folder.getAbsoluteFile())));
			return Component.translatable("screenshot_overhaul.panorama.success", link);
		}
		return original;
	}

	@Unique
	private static @NonNull File screenshot_overhaul$getPanoramaFolder(final @NonNull File folder) {
		String pattern = Config.getInstance().panoramaFolderName.getValue();
		return ScreenshotFileNameParser.resolveDirectory(folder.toPath(), pattern).toFile();
	}
}
