package me.azz_9.screenshot_overhaul.mixin;


import static me.azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.multiplayer.ClientAdvancements;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import me.azz_9.screenshot_overhaul.client.screenshot.ScreenshotCapture;

@Mixin(ClientAdvancements.class)
public abstract class ClientAdvancementsMixin {

	@WrapOperation(
			method = "update",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/gui/components/toasts/ToastManager;addToast(Lnet/minecraft/client/gui/components/toasts/Toast;)V"
			)
	)
	private void update(ToastManager instance, Toast toast, Operation<Void> original, @Local AdvancementNode node) {
		original.call(instance, toast);

		ScreenshotCapture.onAdvancement(node.holder().id(), () -> Screenshot.grab(
				MINECRAFT.gameDirectory,
				MINECRAFT.getMainRenderTarget(),
				message -> {
					MINECRAFT.gui.getChat().addClientSystemMessage(message);
					MINECRAFT.getNarrator().saySystemQueued(message);
				}
		));
	}
}
