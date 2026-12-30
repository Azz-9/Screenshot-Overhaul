package me.Azz_9.screenshot_overhaul.mixin;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;

import net.minecraft.TracingExecutor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;
import java.util.function.Consumer;

import me.Azz_9.screenshot_overhaul.CommonClass;
import me.Azz_9.screenshot_overhaul.client.Sounds;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.panorama.ScreenshotContext;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotCapture;

@Mixin(Screenshot.class)
public abstract class ScreenshotMixin {

	@WrapMethod(method = "grab(Ljava/io/File;Ljava/lang/String;Lcom/mojang/blaze3d/pipeline/RenderTarget;ILjava/util/function/Consumer;)V")
	private static void requestGrabIfNeeded(File workDir, @Nullable String forceName, RenderTarget target, int downscaleFactor, Consumer<Component> callback, Operation<Void> original) {
		ScreenshotCapture.request(() -> original.call(workDir, forceName, target, downscaleFactor, callback));
	}

	@Definition(id = "File", type = File.class)
	@Definition(id = "workDir", local = @Local(type = File.class))
	@Expression("new File(workDir, 'screenshots')")
	@ModifyExpressionValue(
			method = "lambda$grab$2",
			at = @At("MIXINEXTRAS:EXPRESSION")
	)
	private static File screenshotDir(File original) {
		return ScreenshotCapture.directory();
	}

	@WrapOperation(
			method = "grab(Ljava/io/File;Ljava/lang/String;Lcom/mojang/blaze3d/pipeline/RenderTarget;ILjava/util/function/Consumer;)V",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/Screenshot;takeScreenshot(Lcom/mojang/blaze3d/pipeline/RenderTarget;ILjava/util/function/Consumer;)V"
			)
	)
	private static void wrapTakeScreenshot(RenderTarget target, int downscaleFactor, Consumer<NativeImage> callback, Operation<Void> original) {
		if (ScreenshotCapture.shouldPlaySound()) {
			// play shutter sound
			MINECRAFT.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(Sounds.SHUTTER), 1, 1));
		}

		// the callback runs later: carry over to it what is being taken
		Consumer<NativeImage> callbackInContext = ScreenshotCapture.withCurrentContext(callback);

		if (ScreenshotContext.PANORAMA_FACE.get() != null) {
			original.call(target, downscaleFactor, callbackInContext);
			return;
		}

		CommonClass.SCREENSHOT_FLASH.start();

		Window window = MINECRAFT.getWindow();
		int originalWidth = window.getWidth();
		int originalHeight = window.getHeight();

		if (Config.allowCustomResolution()) {
			Config.Resolution2D resolution = Config.screenshotResolution.value();
			window.setWidth(resolution.width());
			window.setHeight(resolution.height());
			target.resize(resolution.width(), resolution.height());

			MINECRAFT.gameRenderer.update(DeltaTracker.ONE);
			MINECRAFT.gameRenderer.extract(DeltaTracker.ONE, true);
			MINECRAFT.gameRenderer.renderLevel();
		}

		original.call(target, downscaleFactor, callbackInContext);

		if (Config.allowCustomResolution()) {
			window.setWidth(originalWidth);
			window.setHeight(originalHeight);
			target.resize(originalWidth, originalHeight);
		}
	}

	@WrapOperation(
			method = "lambda$grab$2",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/TracingExecutor;execute(Ljava/lang/Runnable;)V"
			)
	)
	private static void wrapIoTask(TracingExecutor instance, Runnable command, Operation<Void> original) {
		original.call(instance, ScreenshotCapture.wrapFileTask(command));
	}

	@WrapOperation(
			method = "lambda$grab$3",
			at = @At(
					value = "INVOKE",
					target = "Lcom/mojang/blaze3d/platform/NativeImage;writeToFile(Ljava/io/File;)V"
			)
	)
	private static void writeToFile(NativeImage instance, File file, Operation<Void> original) throws Exception {
		ScreenshotCapture.write(instance, file);
	}

	@WrapWithCondition(
			method = "lambda$grab$3",
			at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V")
	)
	private static boolean shouldSendMessage(Consumer<Component> instance, Object component) {
		return Config.showChatMessage.value();
	}

	@Inject(method = "getFile", at = @At("HEAD"), cancellable = true)
	private static void getFile(File picDir, CallbackInfoReturnable<File> cir) {
		cir.setReturnValue(ScreenshotCapture.resolveFile(picDir.toPath()).toFile());
	}
}
