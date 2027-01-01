package me.azz_9.screenshot_overhaul;

import java.util.ArrayList;
import java.util.List;

/** Runs tasks after a number of ticks. Not thread safe: everything happens on the thread that ticks. */
public final class TickScheduler {

	private static final class Task {
		private final Runnable runnable;
		private int remainingTicks;

		private Task(final Runnable runnable, final int delayTicks) {
			this.runnable = runnable;
			this.remainingTicks = delayTicks;
		}
	}

	private final List<Task> tasks = new ArrayList<>();

	/** Runs {@code runnable} during the {@code delayTicks}-th next tick, or during the next one if there is no delay. */
	public void schedule(final Runnable runnable, final int delayTicks) {
		tasks.add(new Task(runnable, delayTicks));
	}

	public void tick() {
		// a copy: a task can schedule another one, which waits for the next tick
		for (Task task : List.copyOf(tasks)) {
			task.remainingTicks--;
			if (task.remainingTicks <= 0) {
				tasks.remove(task);
				task.runnable.run();
			}
		}
	}
}
