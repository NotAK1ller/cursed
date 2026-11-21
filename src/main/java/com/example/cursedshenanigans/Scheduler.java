package com.example.cursedshenanigans;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Minimal server-tick scheduler for multi-step moves (a barrage of punches, a vortex that lasts two seconds).
 * Everything runs on the server thread. Tasks must check for themselves whether the player is still alive.
 */
public final class Scheduler {
	private static final class Task {
		final long due;
		final Runnable action;

		Task(long due, Runnable action) {
			this.due = due;
			this.action = action;
		}
	}

	private static final List<Task> TASKS = new ArrayList<>();
	private static long now = 0;

	private Scheduler() {
	}

	/** Runs {@code action} after {@code delayTicks} server ticks (0 means the next tick). */
	public static void later(int delayTicks, Runnable action) {
		TASKS.add(new Task(now + Math.max(0, delayTicks), action));
	}

	/** Runs {@code step(0..count-1)}, one call every {@code periodTicks}, the first after {@code delayTicks}. */
	public static void repeat(int delayTicks, int periodTicks, int count, IntConsumer step) {
		for (int i = 0; i < count; i++) {
			final int index = i;
			later(delayTicks + i * periodTicks, () -> step.accept(index));
		}
	}

	/** Server ticks counted by this scheduler (used for short timers such as disarm). */
	public static long now() {
		return now;
	}

	public static void tick() {
		now++;
		List<Task> due = new ArrayList<>();
		Iterator<Task> iterator = TASKS.iterator();
		while (iterator.hasNext()) {
			Task task = iterator.next();
			if (task.due <= now) {
				due.add(task);
				iterator.remove();
			}
		}
		for (Task task : due) {
			try {
				task.action.run();
			} catch (RuntimeException e) {
				CursedShenanigans.LOGGER.error("Scheduled move step failed", e);
			}
		}
	}

	/** Drops everything, used when a world closes so nothing keeps a reference to it. */
	public static void clear() {
		TASKS.clear();
	}
}
