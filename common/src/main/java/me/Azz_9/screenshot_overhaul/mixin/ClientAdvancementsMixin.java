package me.Azz_9.screenshot_overhaul.mixin;


import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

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

import me.Azz_9.screenshot_overhaul.CommonClass;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.panorama.ScreenshotContext;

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

		if (Config.getInstance().grabScreenshotOnAdvancement.getValue()) {
			// last segment of the id (e.g. "story/mine_diamond" -> "mine_diamond"), independent of the game language
			String path = node.holder().id().getPath();
			String advancement = path.substring(path.lastIndexOf('/') + 1);

			CommonClass.runLater(() -> ScreenshotContext.runWithAdvancement(advancement, () -> Screenshot.grab(
					MINECRAFT.gameDirectory,
					MINECRAFT.getMainRenderTarget(),
					message -> {
						MINECRAFT.gui.getChat().addClientSystemMessage(message);
						MINECRAFT.getNarrator().saySystemQueued(message);
					}
			)), Config.getInstance().advancementScreenshotDelay.getValue());
		}
	}
}
