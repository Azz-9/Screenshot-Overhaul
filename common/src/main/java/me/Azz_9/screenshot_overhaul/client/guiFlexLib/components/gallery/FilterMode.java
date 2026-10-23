package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery;

import org.jetbrains.annotations.NotNull;

import me.Azz_9.flex_lib.client.ITranslatable;

public enum FilterMode implements ITranslatable {
	ALL("screenshot_overhaul.gallery_widget.filter.all"),
	FAVORITES("screenshot_overhaul.gallery_widget.filter.favorites");

	private final @NotNull String translationKey;

	FilterMode(@NotNull String translationKey) {
		this.translationKey = translationKey;
	}

	@Override
	public @NotNull String getTranslationKey() {
		return translationKey;
	}
}
