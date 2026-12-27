package me.Azz_9.screenshot_overhaul.client.config;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;
import static me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotFileNameParser.MAX_FILE_STEM_LENGTH;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

import me.azz_9.flex_lib.client.config.gui.ConfigScreen;
import me.azz_9.flex_lib.client.config.options.BooleanOption;
import me.azz_9.flex_lib.client.config.options.EnumOption;
import me.azz_9.flex_lib.client.config.options.IntFieldOption;
import me.azz_9.flex_lib.client.config.options.IntSliderOption;
import me.azz_9.flex_lib.client.config.options.StringOption;
import me.azz_9.flex_lib.client.ITranslatable;
import me.azz_9.flex_lib.config.ConfigEntry;
import me.azz_9.flex_lib.config.ModConfig;
import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.SortMode;
import me.Azz_9.screenshot_overhaul.client.gui.config.PathOption;
import me.Azz_9.screenshot_overhaul.client.gui.config.ResolutionOption;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotFileNameParser;
import me.Azz_9.screenshot_overhaul.compat.CompatManager;
import me.Azz_9.screenshot_overhaul.Constants;
import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.utils.PathUtils;

/**
 * The config of the mod, on Flex Lib's config API. The values are the
 * {@link ConfigEntry}s below, the screen is {@link #screen}.
 *
 * <p>The key of an entry is also the end of its label key ({@code screenshot_overhaul.config.<key>}), which is why
 * most of them are named after the translations that already exist.</p>
 */
public class ConfigFlexLib {

	public static final int MIN_WINDOW_SIZE = 1;
	public static final int MAX_WINDOW_SIZE = 16_384;

	private static final @NotNull Codec<Path> PATH_CODEC = Codec.STRING.comapFlatMap(
			text -> {
				try {
					return DataResult.success(Path.of(text));
				} catch (InvalidPathException _) {
					return DataResult.error(() -> "Invalid path '" + text + "'");
				}
			},
			Path::toString
	);

	/** A value is never null in an entry: no panorama selected is an empty optional, stored as an empty string. */
	private static final @NotNull Codec<Optional<UUID>> OPTIONAL_UUID_CODEC = Codec.STRING.comapFlatMap(
			text -> {
				if (text.isEmpty()) return DataResult.success(Optional.empty());
				try {
					return DataResult.success(Optional.of(UUID.fromString(text)));
				} catch (IllegalArgumentException _) {
					return DataResult.error(() -> "Invalid UUID '" + text + "'");
				}
			},
			uuid -> uuid.map(UUID::toString).orElse("")
	);

	public static final ModConfig CONFIG = ModConfig.create(Constants.MOD_ID)
			.migrate(ConfigFormatMigrator::fromCamelCaseToSnakeCase);

	// General
	public static final ConfigEntry<Boolean> enableWholeMod = CONFIG.boolEntry("enable_whole_mod", true);
	public static final ConfigEntry<ScreenButtonStyle> titleScreenButtonStyle = CONFIG.enumEntry("title_screen_button_style", ScreenButtonStyle.ICON);
	public static final ConfigEntry<ScreenButtonStyle> pauseScreenButtonStyle = CONFIG.enumEntry("pause_screen_button_style", ScreenButtonStyle.ICON);
	public static final ConfigEntry<Boolean> showScreenshotsOnXaerosWorldMap = CONFIG.boolEntry("show_screenshots_on_xaeros_world_map", true);
	public static final ConfigEntry<Boolean> showScreenshotsOnJourneyMap = CONFIG.boolEntry("show_screenshots_on_journey_map", true);

	// Screenshot
	/** Relative to the game directory when it can be, see {@link PathUtils#toStoredPath}. */
	public static final ConfigEntry<Path> screenshotsDir = CONFIG.builder("screenshots_dir", PATH_CODEC, Path.of("screenshots"))
			.sanitizer(path -> path.isAbsolute() ? PathUtils.toStoredPath(path) : path)
			.build();
	public static final ConfigEntry<String> screenshotsFileName = CONFIG.builder("screenshots_file_name", Codec.STRING, "<datetime>")
			.sanitizer(pattern -> ScreenshotFileNameParser.validate(pattern) ? pattern : "<datetime>")
			.build();
	public static final ConfigEntry<Boolean> useCustomResolution = CONFIG.boolEntry("use_custom_resolution", false);
	public static final ConfigEntry<Resolution2D> screenshotResolution = CONFIG.builder("screenshot_resolution", Resolution2D.CODEC, Resolution2D.QHD())
			.label("screenshot_overhaul.config.resolution")
			.sanitizer(Resolution2D::clamped)
			.build();
	public static final ConfigEntry<Boolean> showChatMessage = CONFIG.boolEntry("show_chat_message", true);
	public static final ConfigEntry<Boolean> showPreview = CONFIG.boolEntry("show_preview", true);
	public static final ConfigEntry<PreviewPlacement> previewPlacement = CONFIG.enumEntry("preview_placement", PreviewPlacement.BOTTOM_RIGHT);
	public static final ConfigEntry<Boolean> screenshotSound = CONFIG.boolEntry("screenshot_sound", false);
	public static final ConfigEntry<Boolean> screenshotFlash = CONFIG.boolEntry("screenshot_flash", false);
	public static final ConfigEntry<Boolean> hideChatOnScreenshot = CONFIG.boolEntry("hide_chat_on_screenshot", false);
	public static final ConfigEntry<Boolean> hideHudOnScreenshot = CONFIG.boolEntry("hide_hud_on_screenshot", false);
	public static final ConfigEntry<Boolean> hideHandOnScreenshot = CONFIG.boolEntry("hide_hand_on_screenshot", false);
	public static final ConfigEntry<Boolean> grabScreenshotOnAdvancement = CONFIG.boolEntry("grab_screenshot_on_advancement", false);
	public static final ConfigEntry<Integer> advancementScreenshotDelay = CONFIG.intEntry("advancement_screenshot_delay", 20, 0, 100);
	public static final ConfigEntry<Boolean> useAdvancementFileName = CONFIG.boolEntry("use_advancement_file_name", false);
	public static final ConfigEntry<String> advancementFileName = CONFIG.builder("advancement_file_name", Codec.STRING, "<datetime>")
			.sanitizer(pattern -> ScreenshotFileNameParser.validate(pattern) ? pattern : "<datetime>")
			.build();

	// Panorama
	public static final ConfigEntry<String> panoramaFolderName = CONFIG.builder("panorama_folder_name", Codec.STRING, "panorama_<datetime>")
			.sanitizer(pattern -> ScreenshotFileNameParser.validate(pattern) ? pattern : "panorama_<datetime>")
			.build();
	public static final ConfigEntry<Integer> panoramaResolution = CONFIG.intEntry("panorama_resolution", 1024, 256, 4096);
	// TODO peut être faire en sorte que cette option soit juste un raccourci pour minecraft.gameRenderer.getGameRenderState().optionsRenderState.panoramaSpeed qui est déjà une option de base du jeu
	public static final ConfigEntry<Integer> rotationSpeed = CONFIG.intEntry("rotation_speed", 10, 0, 100);
	public static final ConfigEntry<RotationDirection> rotationDirection = CONFIG.enumEntry("rotation_direction", RotationDirection.TO_LEFT);
	public static final ConfigEntry<Integer> verticalAngle = CONFIG.intEntry("vertical_angle", 10, -180, 180);
	public static final ConfigEntry<Integer> startingHorizontalAngle = CONFIG.intEntry("starting_horizontal_angle", 0, 0, 360);

	// Not in the screen: what the galleries remember
	public static final ConfigEntry<SortMode> screenshotSortOrder = CONFIG.enumEntry("screenshot_sort_order", SortMode.DATE_DESC);
	public static final ConfigEntry<SortMode> panoramaSortOrder = CONFIG.enumEntry("panorama_sort_order", SortMode.DATE_DESC);
	public static final ConfigEntry<Optional<UUID>> selectedPanoramaUUID = CONFIG.entry("selected_panorama_uuid", OPTIONAL_UUID_CODEC, Optional.empty());

	static {
		CONFIG.tryLoad();
	}

	/** The screenshots directory as an absolute path, created if it does not exist. */
	public static @NotNull Path getAbsoluteScreenshotsDir() {
		Path absolute = PathUtils.toAbsolutePath(screenshotsDir.value());
		if (!Files.exists(absolute)) {
			try {
				Files.createDirectories(absolute);
			} catch (IOException e) {
				ScreenshotLogger.error("Could not create screenshotsDir: {}, error: {}", screenshotsDir.value(), e.getMessage());
			}
		}

		return absolute;
	}

	public static boolean allowCustomResolution() {
		return useCustomResolution.value() && MINECRAFT.level != null;
	}

	/** Builds the screen each time: an option keeps its working value, so one must not outlive its screen. */
	public static @NotNull Screen screen(@Nullable Screen parent) {
		// General
		BooleanOption enableWholeModOption = BooleanOption.builder(enableWholeMod).build();
		EnumOption<ScreenButtonStyle> titleScreenButtonStyleOption = EnumOption.builder(titleScreenButtonStyle)
				.dependsOn(enableWholeModOption)
				.build();
		EnumOption<ScreenButtonStyle> pauseScreenButtonStyleOption = EnumOption.builder(pauseScreenButtonStyle)
				.dependsOn(enableWholeModOption)
				.build();
		BooleanOption showScreenshotsOnXaerosWorldMapOption = BooleanOption.builder(showScreenshotsOnXaerosWorldMap)
				.dependsOn(CompatManager::xaerosWorldMapPresent)
				.dependsOn(enableWholeModOption)
				.build();
		BooleanOption showScreenshotsOnJourneyMapOption = BooleanOption.builder(showScreenshotsOnJourneyMap)
				.dependsOn(CompatManager::journeyMapPresent)
				.dependsOn(enableWholeModOption)
				.build();

		// Screenshot
		StringOption screenshotsFileNameOption = StringOption.builder(screenshotsFileName)
				.maxLength(MAX_FILE_STEM_LENGTH)
				.tooltip("screenshot_overhaul.config.screenshots_file_name.tooltip")
				.validate(ScreenshotFileNameParser::validate, Component.translatable("screenshot_overhaul.config.screenshots_file_name.invalid"))
				.dependsOn(enableWholeModOption)
				.build();
		PathOption screenshotsDirOption = PathOption.builder(screenshotsDir)
				.selectionMode(PathOption.SelectionMode.DIRECTORIES_ONLY)
				.fileDialogTitle("screenshot_overhaul.config.screenshots_dir.file_dialog_title")
				.dependsOn(enableWholeModOption)
				.build();
		BooleanOption useCustomResolutionOption = BooleanOption.builder(useCustomResolution)
				.dependsOn(enableWholeModOption)
				.build();
		ResolutionOption screenshotResolutionOption = ResolutionOption.builder(screenshotResolution)
				.addPreset(Resolution2D.fullHD(), "Full HD")
				.addPreset(Resolution2D.QHD(), "QHD")
				.addPreset(Resolution2D.UHD(), "UHD")
				.dependsOn(useCustomResolutionOption)
				.dependsOn(enableWholeModOption)
				.build();
		BooleanOption showChatMessageOption = BooleanOption.builder(showChatMessage)
				.dependsOn(enableWholeModOption)
				.build();
		BooleanOption showPreviewOption = BooleanOption.builder(showPreview)
				.dependsOn(enableWholeModOption)
				.build();
		EnumOption<PreviewPlacement> previewPlacementOption = EnumOption.builder(previewPlacement)
				.dependsOn(showPreviewOption)
				.dependsOn(enableWholeModOption)
				.build();
		BooleanOption screenshotSoundOption = BooleanOption.builder(screenshotSound)
				.dependsOn(enableWholeModOption)
				.build();
		BooleanOption screenshotFlashOption = BooleanOption.builder(screenshotFlash)
				.dependsOn(enableWholeModOption)
				.build();
		BooleanOption hideHudOnScreenshotOption = BooleanOption.builder(hideHudOnScreenshot)
				.dependsOn(enableWholeModOption)
				.build();
		BooleanOption hideChatOnScreenshotOption = BooleanOption.builder(hideChatOnScreenshot)
				// hiding the hud already hides the chat
				.dependsOn(() -> !hideHudOnScreenshotOption.workingValue())
				.dependsOn(enableWholeModOption)
				.build();
		BooleanOption hideHandOnScreenshotOption = BooleanOption.builder(hideHandOnScreenshot)
				.dependsOn(enableWholeModOption)
				.build();
		BooleanOption grabScreenshotOnAdvancementOption = BooleanOption.builder(grabScreenshotOnAdvancement)
				.dependsOn(enableWholeModOption)
				.build();
		IntSliderOption advancementScreenshotDelayOption = IntSliderOption.builder(advancementScreenshotDelay, 0, 100)
				.dependsOn(grabScreenshotOnAdvancementOption)
				.dependsOn(enableWholeModOption)
				.build();
		BooleanOption useAdvancementFileNameOption = BooleanOption.builder(useAdvancementFileName)
				.dependsOn(grabScreenshotOnAdvancementOption)
				.dependsOn(enableWholeModOption)
				.build();
		StringOption advancementFileNameOption = StringOption.builder(advancementFileName)
				.maxLength(MAX_FILE_STEM_LENGTH)
				.tooltip("screenshot_overhaul.config.advancement_file_name.tooltip")
				.validate(ScreenshotFileNameParser::validate, Component.translatable("screenshot_overhaul.config.screenshots_file_name.invalid"))
				.dependsOn(useAdvancementFileNameOption)
				.dependsOn(grabScreenshotOnAdvancementOption)
				.dependsOn(enableWholeModOption)
				.build();

		// Panorama
		StringOption panoramaFolderNameOption = StringOption.builder(panoramaFolderName)
				.maxLength(MAX_FILE_STEM_LENGTH)
				.tooltip("screenshot_overhaul.config.screenshots_file_name.tooltip")
				.validate(ScreenshotFileNameParser::validate, Component.translatable("screenshot_overhaul.config.panorama_folder_name.invalid"))
				.dependsOn(enableWholeModOption)
				.build();
		IntFieldOption panoramaResolutionOption = IntFieldOption.builder(panoramaResolution)
				.range(256, 4096)
				.tooltip(resolution -> resolution > 2048 ? "screenshot_overhaul.config.panorama_resolution.warning_high" : null)
				.dependsOn(enableWholeModOption)
				.build();
		// live: the panorama behind the screen follows the sliders while they move
		IntSliderOption rotationSpeedOption = IntSliderOption.builder(rotationSpeed, 0, 100)
				.dependsOn(enableWholeModOption)
				.buildLive();
		EnumOption<RotationDirection> rotationDirectionOption = EnumOption.builder(rotationDirection)
				.dependsOn(enableWholeModOption)
				.buildLive();
		IntSliderOption verticalAngleOption = IntSliderOption.builder(verticalAngle, -180, 180)
				.dependsOn(enableWholeModOption)
				.buildLive();
		IntSliderOption startingHorizontalAngleOption = IntSliderOption.builder(startingHorizontalAngle, 0, 360)
				.dependsOn(enableWholeModOption)
				.buildLive();

		return ConfigScreen.builder("screenshot_overhaul.config.title", CONFIG)
				.tab("screenshot_overhaul.config.category.general", tab -> tab
						.option(enableWholeModOption)
						.option(titleScreenButtonStyleOption)
						.option(pauseScreenButtonStyleOption)
						.option(showScreenshotsOnXaerosWorldMapOption)
						.option(showScreenshotsOnJourneyMapOption))
				.tab("screenshot_overhaul.config.category.screenshot", tab -> tab
						.option(screenshotsFileNameOption)
						.option(screenshotsDirOption)
						.option(useCustomResolutionOption)
						.option(screenshotResolutionOption)
						.option(showChatMessageOption)
						.option(showPreviewOption)
						.option(previewPlacementOption)
						.option(screenshotSoundOption)
						.option(screenshotFlashOption)
						.section("screenshot_overhaul.config.section.hidden_element")
						.option(hideHudOnScreenshotOption)
						.option(hideChatOnScreenshotOption)
						.option(hideHandOnScreenshotOption)
						.section("screenshot_overhaul.config.section.advancement")
						.option(grabScreenshotOnAdvancementOption)
						.option(advancementScreenshotDelayOption)
						.option(useAdvancementFileNameOption)
						.option(advancementFileNameOption))
				.tab("screenshot_overhaul.config.category.panorama", tab -> tab
						.option(panoramaFolderNameOption)
						.option(panoramaResolutionOption)
						.section("screenshot_overhaul.config.section.panorama_animation")
						.option(rotationSpeedOption)
						.option(rotationDirectionOption)
						.option(verticalAngleOption)
						.option(startingHorizontalAngleOption))
				.build(parent);
	}

	public enum ScreenButtonStyle implements ITranslatable {
		ICON("screenshot_overhaul.config.button_style.icon"),
		CLASSIC("screenshot_overhaul.config.button_style.classic");

		private final @NotNull String translationKey;

		ScreenButtonStyle(@NotNull String translationKey) {
			this.translationKey = translationKey;
		}

		@Override
		public @NotNull String getTranslationKey() {
			return translationKey;
		}

		public @NotNull Component getText() {
			return Component.translatable(getTranslationKey());
		}
	}

	public enum RotationDirection implements ITranslatable {
		TO_LEFT("screenshot_overhaul.config.rotation_direction.to_left"),
		TO_RIGHT("screenshot_overhaul.config.rotation_direction.to_right");

		private final @NotNull String translationKey;

		RotationDirection(@NotNull String translationKey) {
			this.translationKey = translationKey;
		}

		@Override
		public @NotNull String getTranslationKey() {
			return translationKey;
		}

		public @NotNull Component getText() {
			return Component.translatable(getTranslationKey());
		}
	}

	public enum PreviewPlacement implements ITranslatable {
		TOP_LEFT("screenshot_overhaul.config.preview_placement.top_left"),
		TOP_RIGHT("screenshot_overhaul.config.preview_placement.top_right"),
		BOTTOM_RIGHT("screenshot_overhaul.config.preview_placement.bottom_right"),
		BOTTOM_LEFT("screenshot_overhaul.config.preview_placement.bottom_left");

		private final @NotNull String translationKey;

		PreviewPlacement(@NotNull String translationKey) {
			this.translationKey = translationKey;
		}

		@Override
		public @NotNull String getTranslationKey() {
			return translationKey;
		}

		public @NotNull Component getText() {
			return Component.translatable(getTranslationKey());
		}
	}

	public record Resolution2D(int width, int height) {

		public static final @NotNull Codec<Resolution2D> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.INT.fieldOf("width").forGetter(Resolution2D::width),
				Codec.INT.fieldOf("height").forGetter(Resolution2D::height)
		).apply(instance, Resolution2D::new));

		public static @NotNull Resolution2D fullHD() {
			return new Resolution2D(1920, 1080);
		}

		public static @NotNull Resolution2D QHD() {
			return new Resolution2D(2560, 1440);
		}

		public static @NotNull Resolution2D UHD() {
			return new Resolution2D(3840, 2160);
		}

		/** The same resolution with each side brought into {@code [MIN_WINDOW_SIZE, MAX_WINDOW_SIZE]}. */
		public @NotNull Resolution2D clamped() {
			return new Resolution2D(Math.clamp(width, MIN_WINDOW_SIZE, MAX_WINDOW_SIZE), Math.clamp(height, MIN_WINDOW_SIZE, MAX_WINDOW_SIZE));
		}

		@Override
		public @NotNull String toString() {
			return width + "x" + height;
		}
	}
}
