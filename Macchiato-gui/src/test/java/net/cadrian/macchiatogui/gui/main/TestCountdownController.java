/*
 * This file is part of Macchiato.
 *
 * Macchiato is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * Macchiato is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Macchiato.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.cadrian.macchiatogui.gui.main;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.PriorityQueue;
import java.util.function.LongSupplier;

import org.junit.Test;

import net.cadrian.macchiatogui.midi.player.PlaybackCountdown;

public class TestCountdownController {

	private static final long MS = 1_000_000L;
	private static final long SEC = 1_000_000_000L;

	private static final class FakeClock implements LongSupplier {
		long now;

		@Override
		public long getAsLong() {
			return now;
		}
	}

	private static final class FakeScheduler implements CountdownController.Scheduler {
		private record Task(long due, long seq, Runnable runnable) {
		}

		private final FakeClock clock;
		private final PriorityQueue<Task> tasks = new PriorityQueue<>(
				Comparator.comparingLong(Task::due).thenComparingLong(Task::seq));
		private long seq;

		FakeScheduler(final FakeClock clock) {
			this.clock = clock;
		}

		@Override
		public void schedule(final Runnable task, final long delayNanos) {
			tasks.add(new Task(clock.getAsLong() + Math.max(0L, delayNanos), seq++, task));
		}

		void advance(final long deltaNanos) {
			clock.now += deltaNanos;
			while (!tasks.isEmpty() && tasks.peek().due <= clock.now) {
				tasks.poll().runnable.run();
			}
		}
	}

	private static final class QueueExecutor implements java.util.concurrent.Executor {
		private final Deque<Runnable> queue = new ArrayDeque<>();

		@Override
		public void execute(final Runnable command) {
			queue.add(command);
		}

		void drain() {
			while (!queue.isEmpty()) {
				queue.poll().run();
			}
		}

		int size() {
			return queue.size();
		}
	}

	private static final class RecordingPresenter implements CountdownPresenter {
		int shows;
		int hides;
		final List<CountdownSnapshot> snapshots = new ArrayList<>();

		@Override
		public void showCountdown() {
			shows++;
		}

		@Override
		public void updateCountdown(final CountdownSnapshot snapshot) {
			snapshots.add(snapshot);
		}

		@Override
		public void hideCountdown() {
			hides++;
		}

		CountdownSnapshot last() {
			return snapshots.get(snapshots.size() - 1);
		}
	}

	private static PlaybackCountdown.CountdownPlan plan(final int ticks, final double nanosPerTick) {
		return new PlaybackCountdown.CountdownPlan(ticks, nanosPerTick, Math.round(ticks * nanosPerTick));
	}

	@Test
	public void startsAndTracksTicksFromMonotonicClock() {
		final FakeClock clock = new FakeClock();
		final FakeScheduler scheduler = new FakeScheduler(clock);
		final RecordingPresenter presenter = new RecordingPresenter();
		final int[] completed = { 0 };
		final CountdownController controller = new CountdownController(presenter, scheduler, clock, Runnable::run);

		controller.start(plan(4, SEC), true, () -> completed[0]++);

		assertTrue(controller.isActive());
		assertEquals(1, presenter.shows);
		assertEquals(4, presenter.last().remainingTicks());
		assertEquals(0.0, presenter.last().tickProgress(), 0.001);

		scheduler.advance(1_500L * MS);
		assertEquals(0, completed[0]);
		assertEquals(3, presenter.last().remainingTicks());
		assertEquals(0.488, presenter.last().tickProgress(), 0.02);

		scheduler.advance(2_500L * MS);
		assertEquals(1, completed[0]);
		assertFalse(controller.isActive());
		assertEquals(1, presenter.hides);
	}

	@Test
	public void deadlineCompletesEvenWhenEdtHasNotDrainedUpdates() {
		final FakeClock clock = new FakeClock();
		final FakeScheduler scheduler = new FakeScheduler(clock);
		final RecordingPresenter presenter = new RecordingPresenter();
		final QueueExecutor edt = new QueueExecutor();
		final int[] completed = { 0 };
		final CountdownController controller = new CountdownController(presenter, scheduler, clock, edt);

		controller.start(plan(4, SEC), true, () -> completed[0]++);
		scheduler.advance(4_000L * MS - 1L);
		assertEquals(0, completed[0]);
		assertTrue(controller.isActive());

		scheduler.advance(1L);
		assertEquals(1, completed[0]);
		assertFalse(controller.isActive());
		assertEquals(0, presenter.shows);
		assertEquals(0, presenter.hides);

		edt.drain();
		assertEquals(1, presenter.shows);
		assertEquals(1, presenter.hides);
	}

	@Test
	public void coalescesPendingEdtUpdatesAndAlwaysPublishesLatestSnapshot() {
		final FakeClock clock = new FakeClock();
		final FakeScheduler scheduler = new FakeScheduler(clock);
		final RecordingPresenter presenter = new RecordingPresenter();
		final QueueExecutor edt = new QueueExecutor();
		final CountdownController controller = new CountdownController(presenter, scheduler, clock, edt);

		controller.start(plan(10, SEC), true, () -> {
		});
		edt.drain();
		assertEquals(1, presenter.snapshots.size());
		presenter.snapshots.clear();

		scheduler.advance(100L * MS);
		assertEquals(1, edt.size());
		scheduler.advance(100L * MS);
		assertEquals(1, edt.size());

		edt.drain();
		assertEquals(1, presenter.snapshots.size());
		assertEquals(200L * MS, (long) (presenter.last().tickProgress() * SEC), 20L * MS);
	}

	@Test
	public void cancelPreventsCompletionAndDoesNotRunLaterFrames() {
		final FakeClock clock = new FakeClock();
		final FakeScheduler scheduler = new FakeScheduler(clock);
		final RecordingPresenter presenter = new RecordingPresenter();
		final int[] completed = { 0 };
		final QueueExecutor edt = new QueueExecutor();
		final CountdownController controller = new CountdownController(presenter, scheduler, clock, edt);

		controller.start(plan(4, SEC), true, () -> completed[0]++);
		edt.drain();
		scheduler.advance(SEC);
		controller.cancel();
		assertFalse(controller.isActive());
		edt.drain();
		assertEquals(1, presenter.hides);
		final int snapshotsAtCancel = presenter.snapshots.size();

		scheduler.advance(10L * SEC);
		edt.drain();
		assertEquals(0, completed[0]);
		assertEquals(snapshotsAtCancel, presenter.snapshots.size());
	}

	@Test
	public void hiddenCountdownStillHonorsDeadlineWithoutPresenterCalls() {
		final FakeClock clock = new FakeClock();
		final FakeScheduler scheduler = new FakeScheduler(clock);
		final RecordingPresenter presenter = new RecordingPresenter();
		final int[] completed = { 0 };
		final CountdownController controller = new CountdownController(presenter, scheduler, clock, Runnable::run);

		controller.start(plan(2, SEC / 2), false, () -> completed[0]++);
		assertTrue(controller.isActive());
		assertEquals(0, presenter.shows);
		scheduler.advance(SEC / 2);
		assertEquals(SEC / 2, clock.now);
		scheduler.advance(SEC / 2);
		assertEquals(1, completed[0]);
		assertFalse(controller.isActive());
		assertEquals(0, presenter.shows);
		assertEquals(0, presenter.snapshots.size());
		assertEquals(0, presenter.hides);
	}

	@Test
	public void qualityDegradesOnSlowPaintAndPendingEdtFrames() {
		final FakeClock clock = new FakeClock();
		final FakeScheduler scheduler = new FakeScheduler(clock);
		final RecordingPresenter presenter = new RecordingPresenter();
		final QueueExecutor edt = new QueueExecutor();
		final CountdownController controller = new CountdownController(presenter, scheduler, clock, edt);

		controller.start(plan(10, SEC), true, () -> {
		});
		edt.drain();
		assertEquals(CountdownQuality.RICH, controller.getQuality());

		controller.reportPaintNanos(13L * MS);
		assertEquals(CountdownQuality.REDUCED, controller.getQuality());
		controller.reportPaintNanos(25L * MS);
		assertEquals(CountdownQuality.MINIMAL, controller.getQuality());

		controller.cancel();
		edt.drain();
		controller.start(plan(10, SEC), true, () -> {
		});
		assertEquals(CountdownQuality.RICH, controller.getQuality());
		scheduler.advance(20L * MS); // update still pending in EDT
		assertEquals(CountdownQuality.REDUCED, controller.getQuality());
	}

	@Test
	public void emptyPlanCompletesImmediatelyWithoutPresenter() {
		final FakeClock clock = new FakeClock();
		final FakeScheduler scheduler = new FakeScheduler(clock);
		final RecordingPresenter presenter = new RecordingPresenter();
		final int[] completed = { 0 };
		final CountdownController controller = new CountdownController(presenter, scheduler, clock, Runnable::run);

		controller.start(PlaybackCountdown.CountdownPlan.NONE, true, () -> completed[0]++);
		assertEquals(1, completed[0]);
		assertFalse(controller.isActive());
		assertEquals(0, presenter.shows);
	}

}
