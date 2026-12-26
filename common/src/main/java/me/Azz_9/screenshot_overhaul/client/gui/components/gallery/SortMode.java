package me.Azz_9.screenshot_overhaul.client.gui.components.gallery;


import org.jetbrains.annotations.NotNull;

import me.Azz_9.flex_lib.client.ITranslatable;

public enum SortMode implements ITranslatable {
	DATE_DESC("screenshot_overhaul.gallery_widget.sort_mode.date_desc"),
	DATE_ASC("screenshot_overhaul.gallery_widget.sort_mode.date_asc"),
	WORLD_NAME_DESC("screenshot_overhaul.gallery_widget.sort_mode.world_name_desc"),
	WORLD_NAME_ASC("screenshot_overhaul.gallery_widget.sort_mode.world_name_asc"),
	SERVER_IP_DESC("screenshot_overhaul.gallery_widget.sort_mode.server_ip_desc"),
	SERVER_IP_ASC("screenshot_overhaul.gallery_widget.sort_mode.server_ip_asc"),
	FOLDER_DESC("screenshot_overhaul.gallery_widget.sort_mode.folder_desc"),
	FOLDER_ASC("screenshot_overhaul.gallery_widget.sort_mode.folder_asc");

	private final @NotNull String translationKey;

	SortMode(final @NotNull String translationKey) {
		this.translationKey = translationKey;
	}

	@Override
	public @NotNull String getTranslationKey() {
		return translationKey;
	}
}