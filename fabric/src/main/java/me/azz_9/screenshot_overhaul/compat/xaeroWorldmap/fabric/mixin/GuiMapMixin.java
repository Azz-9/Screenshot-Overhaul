package me.azz_9.screenshot_overhaul.compat.xaeroWorldmap.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import me.azz_9.screenshot_overhaul.compat.xaeroWorldmap.ScreenshotViewer;
import xaero.lib.client.gui.ScreenBase;
import xaero.map.element.HoveredMapElementHolder;
import xaero.map.gui.GuiMap;

@Mixin(GuiMap.class)
public abstract class GuiMapMixin extends ScreenBase {
	@Shadow
	private @Nullable HoveredMapElementHolder<?, ?> viewed;

	@Unique
	private final ScreenshotViewer screenshot_overhaul$viewer = new ScreenshotViewer();

	protected GuiMapMixin(Screen parent, Screen escape, Component titleIn) {
		super(parent, escape, titleIn);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void onInit(CallbackInfo ci) {
		screenshot_overhaul$viewer.init(this.width, this.height);
	}

	@Inject(method = "mapClicked", at = @At("HEAD"))
	private void onMapClicked(int button, int x, int y, CallbackInfo ci) {
		if (button != InputConstants.MOUSE_BUTTON_LEFT) return;

		screenshot_overhaul$viewer.onElementClicked(screenshot_overhaul$getViewedElement());
	}

	@WrapMethod(method = "extractRenderState")
	private void wrapExtractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks,
	                                    Operation<Void> original) {
		// hide the mouse from the map while a screenshot is opened, so nothing under the overlay gets hovered
		boolean open = screenshot_overhaul$viewer.isOpen();
		original.call(guiGraphics, open ? -1 : mouseX, open ? -1 : mouseY, partialTicks);

		screenshot_overhaul$viewer.extractRenderState(guiGraphics, screenshot_overhaul$getViewedElement(), mouseX, mouseY, partialTicks);
	}

	@Unique
	private @Nullable Object screenshot_overhaul$getViewedElement() {
		HoveredMapElementHolder<?, ?> viewed = this.viewed;
		return viewed == null ? null : viewed.getElement();
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void mouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (screenshot_overhaul$viewer.isOpen()) {
			cir.setReturnValue(screenshot_overhaul$viewer.mouseClicked(event, doubleClick));
		}
	}

	@Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
	private void mouseReleased(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (screenshot_overhaul$viewer.isOpen())
			cir.setReturnValue(false);
	}

	@Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
	private void mouseScrolled(double par1, double par2, double g, double wheel, CallbackInfoReturnable<Boolean> cir) {
		if (screenshot_overhaul$viewer.isOpen())
			cir.setReturnValue(false);
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void keyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (screenshot_overhaul$viewer.isOpen()) {
			screenshot_overhaul$viewer.keyPressed(event);
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "keyReleased", at = @At("HEAD"), cancellable = true)
	private void keyReleased(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (screenshot_overhaul$viewer.isOpen())
			cir.setReturnValue(false);
	}

	@Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
	private void charTyped(CharacterEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (screenshot_overhaul$viewer.isOpen())
			cir.setReturnValue(false);
	}
}
