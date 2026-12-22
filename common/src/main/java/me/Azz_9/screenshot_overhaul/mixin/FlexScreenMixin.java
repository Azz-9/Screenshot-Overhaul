package me.Azz_9.screenshot_overhaul.mixin;

import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import me.Azz_9.flex_lib.client.gui.screens.FlexScreen;
import me.Azz_9.screenshot_overhaul.client.preview.ScreenshotPreviewWidget;

/**
 * A {@link FlexScreen} only sends the clicks to its own tree and never to the vanilla children, where
 * {@link ScreenMixin} adds the screenshot preview: the preview gets them first here.
 */
@Mixin(value = FlexScreen.class, remap = false)
public abstract class FlexScreenMixin extends Screen {

	protected FlexScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void clickPreview(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		for (GuiEventListener child : this.children()) {
			if (child instanceof ScreenshotPreviewWidget preview) {
				// the most recent preview comes first, the older ones are no longer drawn
				if (preview.mouseClicked(event, doubleClick)) cir.setReturnValue(true);
				return;
			}
		}
	}
}
