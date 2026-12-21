package me.Azz_9.screenshot_overhaul.client.guiFlexLib.config;

import static me.Azz_9.screenshot_overhaul.client.config.ConfigFlexLib.MAX_WINDOW_SIZE;
import static me.Azz_9.screenshot_overhaul.client.config.ConfigFlexLib.MIN_WINDOW_SIZE;

import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import me.Azz_9.flex_lib.client.config.ConfigOption;
import me.Azz_9.flex_lib.config.ConfigEntry;
import me.Azz_9.screenshot_overhaul.client.config.ConfigFlexLib.Resolution2D;

/**
 * A {@link Resolution2D} typed as two numbers, with buttons that fill them with a usual resolution
 * ({@link Builder#addPreset}). Each side must be between {@code MIN_WINDOW_SIZE} and
 * {@code MAX_WINDOW_SIZE} of {@code ConfigFlexLib}, otherwise the option is invalid.
 *
 * <p>The control ({@link ResolutionControl}) comes with the option.</p>
 */
public final class ResolutionOption extends ConfigOption<Resolution2D> {

	/** A button of the control: what it shows, and the resolution it picks. */
	public record Preset(@NotNull Resolution2D resolution, @NotNull String label) {
	}

	private final @NotNull List<Preset> presets;

	private ResolutionOption(final @NotNull Builder builder) {
		super(builder);
		this.presets = List.copyOf(builder.presets);
	}

	public @NotNull List<Preset> presets() {
		return presets;
	}

	public static @NotNull Builder builder(final @NotNull ConfigEntry<Resolution2D> entry) {
		return new Builder(entry);
	}

	public static final class Builder extends ConfigOption.Builder<Resolution2D, ResolutionOption, Builder> {

		private final @NotNull List<Preset> presets = new ArrayList<>();

		private Builder(final @NotNull ConfigEntry<Resolution2D> entry) {
			super(entry);
			control(ResolutionControl::new);
			validate(
					resolution -> isInRange(resolution.width()) && isInRange(resolution.height()),
					Component.translatable("flex_lib.config.validation.out_of_range", MIN_WINDOW_SIZE, MAX_WINDOW_SIZE)
			);
		}

		/**
		 * Adds a button that sets the resolution.
		 *
		 * @param label text of the button, shown as it is
		 */
		public @NotNull Builder addPreset(final @NotNull Resolution2D resolution, final @NotNull String label) {
			presets.add(new Preset(Objects.requireNonNull(resolution, "resolution"), Objects.requireNonNull(label, "label")));
			return this;
		}

		@Override
		public @NotNull ResolutionOption build() {
			return new ResolutionOption(this);
		}
	}

	/** Whether one side of a resolution is acceptable. */
	static boolean isInRange(final int side) {
		return side >= MIN_WINDOW_SIZE && side <= MAX_WINDOW_SIZE;
	}
}
