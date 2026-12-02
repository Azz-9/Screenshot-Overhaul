package me.Azz_9.screenshot_overhaul.mixin;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;
import static me.Azz_9.screenshot_overhaul.client.CommonSprites.SCREENSHOT_SPRITE;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.gui.screen.ScreenshotGalleryScreen;

@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {

	@Unique
	private static final int screenshot_overhaul$SIZE = 20;
	@Unique
	private static final int screenshot_overhaul$CLASSIC_WIDTH = 200;

	protected PauseScreenMixin(Component title) {
		super(title);
	}

	// Just before the icon row is added to the grid: the icon goes at the end of the row, the classic button right above it
	@Definition(id = "helper", local = @Local(type = GridLayout.RowHelper.class, name = "helper"))
	@Definition(id = "iconButtonRow", local = @Local(type = LinearLayout.class, name = "iconButtonRow"))
	@Definition(id = "addChild", method = "Lnet/minecraft/client/gui/layouts/GridLayout$RowHelper;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;ILnet/minecraft/client/gui/layouts/LayoutSettings;)Lnet/minecraft/client/gui/layouts/LayoutElement;")
	@Expression("helper.addChild(iconButtonRow, 2, ?)")
	@Inject(method = "createPauseMenu", at = @At("MIXINEXTRAS:EXPRESSION"))
	private void insertButton(CallbackInfo ci, @Local(name = "iconButtonRow") LinearLayout iconButtonRow, @Local(name = "helper") GridLayout.RowHelper helper) {
		switch (Config.getInstance().pauseScreenButtonStyle.getValue()) {
			case ICON -> iconButtonRow.addChild(SpriteIconButton.builder(
							Component.translatable("screenshot_overhaul.options.screenshots_toolitp"),
							_ -> MINECRAFT.gui.setScreen(new ScreenshotGalleryScreen(this)),
							true
					)
					.withTootip()
					.size(screenshot_overhaul$SIZE, screenshot_overhaul$SIZE)
					.sprite(SCREENSHOT_SPRITE, 15, 15)
					.build());
			case CLASSIC -> helper.addChild(Button.builder(
							Component.translatable("screenshot_overhaul.options.screenshots"),
							_ -> MINECRAFT.gui.setScreen(new ScreenshotGalleryScreen(this))
					)
					.size(screenshot_overhaul$CLASSIC_WIDTH, screenshot_overhaul$SIZE)
					.build(), 2);
		}
	}
}
