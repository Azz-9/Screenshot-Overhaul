package me.Azz_9.screenshot_overhaul.client.gui.config;

import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.Objects;
import java.util.function.UnaryOperator;

import me.Azz_9.screenshot_overhaul.utils.PathUtils;
import me.azz_9.flex_lib.client.config.ConfigOption;
import me.azz_9.flex_lib.config.ConfigEntry;

/**
 * A {@link Path} picked with the file chooser of the system.
 *
 * <p>The control is a read-only field with the path, and a "…" button that opens the chooser ({@link PathControl}).
 * It comes with the option, so {@code PathOption.builder(entry).build()} is enough.</p>
 */
public final class PathOption extends ConfigOption<Path> {

	/** What the file chooser lets the user select. */
	public enum SelectionMode {
		FILES_ONLY("screenshot_overhaul.settings.default_file_dialog_title.files_only"),
		DIRECTORIES_ONLY("screenshot_overhaul.settings.default_file_dialog_title.directories_only");

		private final @NotNull String defaultDialogTitleKey;

		SelectionMode(final @NotNull String defaultDialogTitleKey) {
			this.defaultDialogTitleKey = defaultDialogTitleKey;
		}

		public @NotNull String getDefaultDialogTitleKey() {
			return defaultDialogTitleKey;
		}
	}

	private final @NotNull SelectionMode selectionMode;
	private final @NotNull String dialogTitleKey;
	private final @Nullable String fileExtensionFilter;
	private final @Nullable String fileExtensionDescription;
	private final @NotNull UnaryOperator<Path> resolver;

	private PathOption(final @NotNull Builder builder) {
		super(builder);
		this.selectionMode = builder.selectionMode;
		this.dialogTitleKey = builder.dialogTitleKey != null ? builder.dialogTitleKey : builder.selectionMode.getDefaultDialogTitleKey();
		this.fileExtensionFilter = builder.fileExtensionFilter;
		this.fileExtensionDescription = builder.fileExtensionDescription;
		this.resolver = builder.resolver;
	}

	public @NotNull SelectionMode selectionMode() {
		return selectionMode;
	}

	/** The title of the file chooser, in the current language. */
	public @NotNull String dialogTitle() {
		return Component.translatable(dialogTitleKey).getString();
	}

	/** Lowercase extension without the dot, or null when every file can be chosen. */
	public @Nullable String fileExtensionFilter() {
		return fileExtensionFilter;
	}

	/** What the chooser says about the filter; the extension itself when there is no description. */
	public @Nullable String fileExtensionDescription() {
		return fileExtensionDescription != null ? fileExtensionDescription : fileExtensionFilter;
	}

	/** The absolute path a value of this option stands for. */
	public @NotNull Path resolve(final @NotNull Path value) {
		return resolver.apply(value);
	}

	public static @NotNull Builder builder(final @NotNull ConfigEntry<Path> entry) {
		return new Builder(entry);
	}

	public static final class Builder extends ConfigOption.Builder<Path, PathOption, Builder> {

		private @NotNull SelectionMode selectionMode = SelectionMode.FILES_ONLY;
		private @Nullable String dialogTitleKey;
		private @Nullable String fileExtensionFilter;
		private @Nullable String fileExtensionDescription;
		private @NotNull UnaryOperator<Path> resolver = PathUtils::toAbsolutePath;

		private Builder(final @NotNull ConfigEntry<Path> entry) {
			super(entry);
			control(PathControl::new);
		}

		public @NotNull Builder selectionMode(final @NotNull SelectionMode selectionMode) {
			this.selectionMode = Objects.requireNonNull(selectionMode, "selectionMode");
			return this;
		}

		/** Translation key of the title of the chooser, instead of the one of the selection mode. */
		public @NotNull Builder fileDialogTitle(final @NotNull String translationKey) {
			this.dialogTitleKey = Objects.requireNonNull(translationKey, "translationKey");
			return this;
		}

		/**
		 * Only the files with this extension can be chosen.
		 *
		 * @param extension   lowercase extension without the leading dot, e.g. {@code "png"}
		 * @param description what the chooser says about the filter
		 */
		public @NotNull Builder filterExtension(final @NotNull String extension, final @NotNull String description) {
			this.fileExtensionFilter = Objects.requireNonNull(extension, "extension");
			this.fileExtensionDescription = Objects.requireNonNull(description, "description");
			return this;
		}

		/**
		 * How to get the absolute path from a value, when an empty one means a default that is computed. It may read the
		 * working value of the other options of the screen.
		 */
		public @NotNull Builder resolver(final @NotNull UnaryOperator<Path> resolver) {
			this.resolver = Objects.requireNonNull(resolver, "resolver");
			return this;
		}

		@Override
		public @NotNull PathOption build() {
			return new PathOption(this);
		}
	}
}
