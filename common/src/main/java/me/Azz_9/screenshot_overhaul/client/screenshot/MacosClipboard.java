package me.Azz_9.screenshot_overhaul.client.screenshot;

import org.jspecify.annotations.NonNull;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.macosx.ObjCRuntime;

import java.io.File;
import java.io.IOException;

/**
 * Copies images through the native macOS pasteboard. AWT can't be used there: Minecraft runs it in headless mode, and
 * disabling headless mode conflicts with the game window (see AWTHackMixin).
 * <p>
 * Must only be loaded on macOS.
 */
final class MacosClipboard {
	// Value of NSPasteboardTypePNG
	private static final @NonNull String PNG_TYPE = "public.png";

	private static final long OBJC_MSG_SEND = ObjCRuntime.getLibrary().getFunctionAddress("objc_msgSend");

	private MacosClipboard() {
	}

	static void copyPng(@NonNull File imageFile) throws IOException {
		// We are not on the main thread, so nothing else would release the autoreleased objects created below
		long pool = send(send(getClass("NSAutoreleasePool"), "alloc"), "init");
		try {
			long data = send(getClass("NSData"), "dataWithContentsOfFile:", nsString(imageFile.getAbsolutePath()));
			if (data == 0L) throw new IOException("Could not read " + imageFile);

			long pasteboard = send(getClass("NSPasteboard"), "generalPasteboard");
			if (pasteboard == 0L) throw new IOException("Could not access the macOS pasteboard");

			send(pasteboard, "clearContents");
			boolean success = JNI.invokePPPPZ(
					pasteboard, ObjCRuntime.sel_getUid("setData:forType:"), data, nsString(PNG_TYPE), OBJC_MSG_SEND
			);
			if (!success) throw new IOException("The macOS pasteboard rejected the image");
		} finally {
			JNI.invokePPV(pool, ObjCRuntime.sel_getUid("drain"), OBJC_MSG_SEND);
		}
	}

	private static long getClass(@NonNull String name) throws IOException {
		long objcClass = ObjCRuntime.objc_getClass(name);
		if (objcClass == 0L) throw new IOException("Objective-C class not found: " + name);
		return objcClass;
	}

	private static long nsString(@NonNull String string) throws IOException {
		try (MemoryStack stack = MemoryStack.stackPush()) {
			stack.nUTF8(string, true);
			return send(getClass("NSString"), "stringWithUTF8String:", stack.getPointerAddress());
		}
	}

	private static long send(long receiver, @NonNull String selector) {
		return JNI.invokePPP(receiver, ObjCRuntime.sel_getUid(selector), OBJC_MSG_SEND);
	}

	private static long send(long receiver, @NonNull String selector, long argument) {
		return JNI.invokePPPP(receiver, ObjCRuntime.sel_getUid(selector), argument, OBJC_MSG_SEND);
	}
}
