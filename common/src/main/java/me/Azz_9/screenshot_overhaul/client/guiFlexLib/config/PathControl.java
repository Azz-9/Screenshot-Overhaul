package me.Azz_9.screenshot_overhaul.client.guiFlexLib.config;

import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.NotNull;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.nio.file.Path;

import me.Azz_9.flex_lib.client.config.gui.AbstractOptionControl;
import me.Azz_9.flex_lib.client.config.gui.Clicks;
import me.Azz_9.flex_lib.client.gui.components.button.FlexButton;
import me.Azz_9.flex_lib.client.gui.components.inputs.TextInput;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.screenshot_overhaul.utils.PathUtils;

/**
 * The control of a {@link PathOption}: a read-only field with the path (its absolute form is the tooltip of the
 * field), and a "…" button that opens the file chooser of the system.
 */
public final class PathControl extends AbstractOptionControl<Path> {

	private static final int BROWSE_BUTTON_WIDTH = 24;
	/** A path is cut by the field above this length, which would show a wrong path. */
	private static final int MAX_PATH_LENGTH = 4096;

	private final @NotNull PathOption option;
	private final @NotNull TextInput field;

	public PathControl(final @NotNull PathOption option) {
		super(new ControlRow());
		this.option = option;
		ControlRow row = (ControlRow) element();

		field = new TextInput();
		field.setReadOnly(true);
		field.setMaxLength(MAX_PATH_LENGTH);
		// the label is not next to the field in every theme: the narrator needs it from here
		field.narrationLabel(option.labelKey());
		field.declaredStyle()
				.set(StyleProperties.FLEX_GROW, 1f)
				.set(StyleProperties.FLEX_BASIS, Length.zero())
				.set(StyleProperties.MIN_WIDTH, Length.zero());

		FlexButton browse = new FlexButton();
		browse.addTextLiteral("…");
		browse.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(BROWSE_BUTTON_WIDTH))
				.set(StyleProperties.FLEX_SHRINK, 0f);
		Clicks.onClick(browse, this::openFileChooser);

		row.addPart(field);
		row.addPart(browse);

		showValue(option.getWorkingValue());
	}

	@Override
	public void showValue(final @NotNull Path path) {
		field.setValue(path.toString());
		field.tooltip(Component.literal(PathUtils.toAbsolutePath(path).toString()));
	}

	private void openFileChooser() {
		Path currentAbsolute = PathUtils.toAbsolutePath(option.getWorkingValue());

		String selectedPath = switch (option.selectionMode()) {
			case FILES_ONLY -> {
				try (MemoryStack stack = MemoryStack.stackPush()) {
					PointerBuffer filters = null;

					String extension = option.fileExtensionFilter();
					if (extension != null) {
						// TinyFD expects patterns like "*.json"
						filters = stack.mallocPointer(1);
						filters.put(stack.UTF8("*." + extension));
						filters.flip();
					}

					yield TinyFileDialogs.tinyfd_openFileDialog(
							option.dialogTitle(),
							currentAbsolute.toString(),
							filters,
							option.fileExtensionDescription(),
							false
					);
				}
			}
			case DIRECTORIES_ONLY -> TinyFileDialogs.tinyfd_selectFolderDialog(
					option.dialogTitle(),
					currentAbsolute.toString()
			);
		};
		// the user closed the chooser
		if (selectedPath == null) return;

		// shows the path, then gives it to the option
		choose(PathUtils.toStoredPath(Path.of(selectedPath)));
	}
}
