package me.Azz_9.screenshot_overhaul.client.guiFlexLib.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import me.Azz_9.flex_lib.client.config.ConfigSession;
import me.Azz_9.flex_lib.client.config.TrackableChanges;
import me.Azz_9.flex_lib.client.config.gui.SavableScreen;

/**
 * A {@link SavableScreen} whose edited items are the entries of a gallery.
 *
 * <p>A session tracks a fixed list, while a gallery replaces its entries as a whole (a refresh, a deletion, a new
 * filter): the entries are tracked as one item, and {@link #setTrackedItems} changes what it holds.</p>
 *
 * <p>The entries are edited in place (a name field, a metadata panel) and do not tell the session, so the screen
 * asks it to read their state again on every frame; this is what keeps "Save and quit" up to date.</p>
 */
public abstract class AbstractGalleryScreen extends SavableScreen {

	private final @NonNull TrackedEntries entries;

	protected AbstractGalleryScreen(final @NonNull Component title, final @Nullable Screen parent) {
		this(title, parent, new TrackedEntries());
	}

	private AbstractGalleryScreen(final @NonNull Component title, final @Nullable Screen parent, final @NonNull TrackedEntries entries) {
		super(title, parent, new ConfigSession().track(entries));
		this.entries = entries;
	}

	/** Replaces the entries that are saved, reverted and checked with the screen. */
	protected void setTrackedItems(final @NonNull Collection<? extends TrackableChanges> items) {
		entries.set(items);
	}

	@Override
	public void extractRenderState(final @NonNull GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float delta) {
		session().notifyChanged();
		super.extractRenderState(graphics, mouseX, mouseY, delta);
	}

	/** The entries of the gallery, seen by the session as a single item. */
	private static final class TrackedEntries implements TrackableChanges {

		private final @NonNull Set<TrackableChanges> items = Collections.newSetFromMap(new IdentityHashMap<>());

		synchronized void set(final @NonNull Collection<? extends TrackableChanges> newItems) {
			items.clear();
			items.addAll(newItems);
		}

		private synchronized @NonNull List<TrackableChanges> snapshot() {
			return new ArrayList<>(items);
		}

		@Override
		public boolean hasChanged() {
			return snapshot().stream().anyMatch(TrackableChanges::hasChanged);
		}

		@Override
		public boolean isValid() {
			return snapshot().stream().allMatch(TrackableChanges::isValid);
		}

		@Override
		public void commitChanges() {
			snapshot().forEach(TrackableChanges::commitChanges);
		}

		@Override
		public void revertChanges() {
			snapshot().forEach(TrackableChanges::revertChanges);
		}
	}
}
