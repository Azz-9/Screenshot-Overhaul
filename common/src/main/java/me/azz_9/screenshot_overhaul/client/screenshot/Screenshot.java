package me.azz_9.screenshot_overhaul.client.screenshot;

import static me.azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import java.io.File;
import java.util.Objects;

import me.azz_9.screenshot_overhaul.client.config.Config;
import me.azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.azz_9.screenshot_overhaul.client.metadata.MetadataUtils;

public class Screenshot {
	private final File file;
	private final String pathRelativeToScreenshotDir;
	private Metadata metadata;

	public Screenshot(File file, Metadata metadata, String pathRelativeToScreenshotDir) {
		this.file = file;
		this.pathRelativeToScreenshotDir = pathRelativeToScreenshotDir;
		this.metadata = metadata;
	}

	public Screenshot(File file, Metadata metadata) {
		this(file, metadata, Config.getAbsoluteScreenshotsDir().relativize(file.toPath()).toString());
	}

	public File file() {
		return file;
	}

	public Metadata getMetadata() {
		return metadata;
	}

	public void setMetadata(Metadata metadata) {
		this.metadata = metadata;
	}

	public String pathRelativeToScreenshotDir() {
		return pathRelativeToScreenshotDir;
	}

	@Override
	public boolean equals(Object o) {
		if (!(o instanceof Screenshot that)) return false;
		return Objects.equals(file, that.file);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(file);
	}

	public boolean hasBeenTakenInTheCurrentWorldOrServer() {
		return MINECRAFT.getSingleplayerServer() != null && Objects.equals(getMetadata().getWorldId(), MetadataUtils.getWorldId()) ||
				MINECRAFT.getCurrentServer() != null && Objects.equals(getMetadata().getServerIp(), MINECRAFT.getCurrentServer().ip);
	}
}
