package me.azz_9.screenshot_overhaul.client.gui.config;

import com.demonwav.mcdev.annotations.Translatable;

import net.minecraft.network.chat.Component;

import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.Objects;
import java.util.function.UnaryOperator;

import me.azz_9.flex_lib.client.config.ConfigOption;
import me.azz_9.flex_lib.config.ConfigEntry;
import me.azz_9.screenshot_overhaul.utils.PathUtils;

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

		private final String defaultDialogTitleKey;

		SelectionMode(final @Translatable String defaultDialogTitleKey) {
			this.defaultDialogTitleKey = defaultDialogTitleKey;
		}

		public String getDefaultDialogTitleKey() {
			return defaultDialogTitleKey;
		}
	}

	private final SelectionMode selectionMode;
	private final String dialogTitleKey;
	private final @Nullable String fileExtensionFilter;
	private final @Nullable String fileExtensionDescription;
	private final UnaryOperator<Path> resolver;

	private PathOption(final Builder builder) {
		super(builder);
		this.selectionMode = builder.selectionMode;
		this.dialogTitleKey = builder.dialogTitleKey != null ? builder.dialogTitleKey : builder.selectionMode.getDefaultDialogTitleKey();
		this.fileExtensionFilter = builder.fileExtensionFilter;
		this.fileExtensionDescription = builder.fileExtensionDescription;
		this.resolver = builder.resolver;
	}

	public SelectionMode selectionMode() {
		return selectionMode;
	}

	/** The title of the file chooser, in the current language. */
	public String dialogTitle() {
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
	public Path resolve(final Path value) {
		return resolver.apply(value);
	}

	public static Builder builder(final ConfigEntry<Path> entry) {
		return new Builder(entry);
	}

	public static final class Builder extends ConfigOption.Builder<Path, PathOption, Builder> {

		private SelectionMode selectionMode = SelectionMode.FILES_ONLY;
		private @Nullable String dialogTitleKey;
		private @Nullable String fileExtensionFilter;
		private @Nullable String fileExtensionDescription;
		private UnaryOperator<Path> resolver = PathUtils::toAbsolutePath;

		private Builder(final ConfigEntry<Path> entry) {
			super(entry);
			control(PathControl::new);
		}

		public Builder selectionMode(final SelectionMode selectionMode) {
			this.selectionMode = Objects.requireNonNull(selectionMode, "selectionMode");
			return this;
		}

		/** Translation key of the title of the chooser, instead of the one of the selection mode. */
		public Builder fileDialogTitle(final @Translatable String translationKey) {
			this.dialogTitleKey = Objects.requireNonNull(translationKey, "translationKey");
			return this;
		}

		/**
		 * Only the files with this extension can be chosen.
		 *
		 * @param extension   lowercase extension without the leading dot, e.g. {@code "png"}
		 * @param description what the chooser says about the filter
		 */
		public Builder filterExtension(final String extension, final String description) {
			this.fileExtensionFilter = Objects.requireNonNull(extension, "extension");
			this.fileExtensionDescription = Objects.requireNonNull(description, "description");
			return this;
		}

		/**
		 * How to get the absolute path from a value, when an empty one means a default that is computed. It may read the
		 * working value of the other options of the screen.
		 */
		public Builder resolver(final UnaryOperator<Path> resolver) {
			this.resolver = Objects.requireNonNull(resolver, "resolver");
			return this;
		}

		@Override
		public PathOption build() {
			return new PathOption(this);
		}
	}
}
