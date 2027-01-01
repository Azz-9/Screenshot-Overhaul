package me.azz_9.screenshot_overhaul;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

class TickSchedulerTest {

	private final TickScheduler scheduler = new TickScheduler();
	private final List<String> runs = new ArrayList<>();

	private void tick(final int count) {
		for (int i = 0; i < count; i++) scheduler.tick();
	}

	@Test
	void aTaskRunsOnceAfterItsDelay() {
		scheduler.schedule(() -> runs.add("a"), 3);

		tick(2);
		assertEquals(List.of(), runs);

		tick(5);
		assertEquals(List.of("a"), runs);
	}

	@Test
	void aTaskWithoutDelayRunsAtTheNextTick() {
		scheduler.schedule(() -> runs.add("a"), 0);
		assertEquals(List.of(), runs);

		tick(1);
		assertEquals(List.of("a"), runs);
	}

	@Test
	void theTasksOfATickRunInTheirOrder() {
		scheduler.schedule(() -> runs.add("late"), 2);
		scheduler.schedule(() -> runs.add("a"), 1);
		scheduler.schedule(() -> runs.add("b"), 1);

		tick(2);
		assertEquals(List.of("a", "b", "late"), runs);
	}

	@Test
	void aTaskCanScheduleAnother() {
		scheduler.schedule(() -> {
			runs.add("a");
			scheduler.schedule(() -> runs.add("b"), 0);
		}, 1);

		tick(1);
		assertEquals(List.of("a"), runs);
		tick(1);
		assertEquals(List.of("a", "b"), runs);
	}
}
