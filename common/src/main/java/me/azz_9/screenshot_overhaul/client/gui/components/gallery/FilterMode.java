package me.azz_9.screenshot_overhaul.client.gui.components.gallery;


import com.demonwav.mcdev.annotations.Translatable;

import me.azz_9.flex_lib.client.ITranslatable;

public enum FilterMode implements ITranslatable {
	ALL("screenshot_overhaul.gallery_widget.filter.all"),
	FAVORITES("screenshot_overhaul.gallery_widget.filter.favorites");

	private final String translationKey;

	FilterMode(@Translatable String translationKey) {
		this.translationKey = translationKey;
	}

	@Override
	public String getTranslationKey() {
		return translationKey;
	}
}
