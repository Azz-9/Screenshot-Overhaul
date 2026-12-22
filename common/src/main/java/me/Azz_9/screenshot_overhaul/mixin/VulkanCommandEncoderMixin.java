package me.Azz_9.screenshot_overhaul.mixin;

import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import me.Azz_9.screenshot_overhaul.client.panorama.ScreenshotContext;
import me.Azz_9.screenshot_overhaul.platform.Services;

@Mixin(VulkanCommandEncoder.class)
public abstract class VulkanCommandEncoderMixin {

	@Shadow @Final private VulkanDevice device;

	@Shadow private long completedSubmitIndex;

	@Shadow private long currentSubmitIndex;

	@Inject(method = "awaitSubmitCompletion", at = @At("HEAD"), cancellable = true)
	private void awaitSubmitCompletion(long submitIndex, long timeoutNS, CallbackInfoReturnable<Boolean> cir) {
		if (ScreenshotContext.capturingPanorama && Services.PLATFORM.isModLoaded("sodium")) {
			// a non-blocking poll on the current submit must stay false: its commands are not submitted yet,
			// so running the screenshot readback now would give a black image
			if (submitIndex >= this.currentSubmitIndex && timeoutNS == 0) return;

			this.device.graphicsQueue().waitIdle();
			// waitIdle only covers what has been submitted, not the current submit
			this.completedSubmitIndex = this.currentSubmitIndex - 1;
			cir.setReturnValue(true);
		}
	}
}
