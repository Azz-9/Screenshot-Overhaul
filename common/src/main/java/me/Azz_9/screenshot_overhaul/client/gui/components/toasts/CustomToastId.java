package me.Azz_9.screenshot_overhaul.client.gui.components.toasts;

import net.minecraft.client.gui.components.toasts.SystemToast;

import org.jetbrains.annotations.NotNull;

public class CustomToastId {

	private CustomToastId() {
	}

	public static final @NotNull SystemToast.SystemToastId SCREENSHOT_DELETE_FAILED = new SystemToast.SystemToastId();
	public static final @NotNull SystemToast.SystemToastId SCREENSHOT_RESTORE_FAILED = new SystemToast.SystemToastId();
	public static final @NotNull SystemToast.SystemToastId SCREENSHOT_COPY_FAILED = new SystemToast.SystemToastId();
}
