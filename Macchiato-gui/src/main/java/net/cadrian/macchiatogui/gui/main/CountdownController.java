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

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongSupplier;

import javax.swing.SwingUtilities;

import net.cadrian.macchiatogui.midi.player.PlaybackCountdown;

/**
 * Authoritative monotonic countdown clock. A daemon scheduler owns tick
 * deadlines and the final playback deadline; the EDT only receives coalesced
 * latest-snapshot repaint requests. If painting falls behind, visual quality
 * degrades while the deadline stays exact.
 */
final class CountdownController {

	@FunctionalInterface
	interface Scheduler {
		void schedule(Runnable task, long delayNanos);
	}

	private static final long RICH_FRAME_NANOS = 16_000_000L;
	private static final long REDUCED_FRAME_NANOS = 33_000_000L;
	private static final long MINIMAL_FRAME_NANOS = 100_000_000L;
	private static final long MINIMAL_FINAL_FADE_FRAME_NANOS = 50_000_000L;
	private static final long FINAL_FADE_NANOS = 300_000_000L;
	private static final long RICH_PAINT_LIMIT_NANOS = 12_000_000L;
	private static final long REDUCED_PAINT_LIMIT_NANOS = 24_000_000L;
	private static final long MIN_FRAME_NANOS = 1_000_000L;

	private static final ScheduledExecutorService DEFAULT_SCHEDULER = Executors
			.newSingleThreadScheduledExecutor(runnable -> {
				final Thread thread = new Thread(runnable, "macchiato-countdown");
				thread.setDaemon(true);
				return thread;
			});

	private static void scheduleDefault(final Runnable task, final long delayNanos) {
		DEFAULT_SCHEDULER.schedule(task, Math.max(0L, delayNanos), TimeUnit.NANOSECONDS);
	}

	private static void runOnEdt(final Runnable action) {
		if (SwingUtilities.isEventDispatchThread()) {
			action.run();
		} else {
			SwingUtilities.invokeLater(action);
		}
	}

	private static final class Session {
		final PlaybackCountdown.CountdownPlan plan;
		final boolean show;
		final Runnable onComplete;
		final long startNanos;
		final AtomicBoolean updatePending = new AtomicBoolean();
		volatile CountdownSnapshot snapshot;

		Session(final PlaybackCountdown.CountdownPlan plan, final boolean show, final Runnable onComplete,
				final long startNanos) {
			this.plan = plan;
			this.show = show;
			this.onComplete = onComplete;
			this.startNanos = startNanos;
		}
	}

	private final Scheduler scheduler;
	private final LongSupplier nanoClock;
	private final Executor edt;
	private final AtomicReference<CountdownPresenter> presenter = new AtomicReference<>();
	private final AtomicReference<CountdownQuality> quality = new AtomicReference<>(CountdownQuality.RICH);
	private final AtomicReference<Session> active = new AtomicReference<>();

	CountdownController() {
		this(null, CountdownController::scheduleDefault, System::nanoTime, CountdownController::runOnEdt);
	}

	CountdownController(final CountdownPresenter presenter) {
		this(presenter, CountdownController::scheduleDefault, System::nanoTime, CountdownController::runOnEdt);
	}

	CountdownController(final CountdownPresenter presenter, final Scheduler scheduler, final LongSupplier nanoClock,
			final Executor edt) {
		this.presenter.set(presenter);
		this.scheduler = scheduler;
		this.nanoClock = nanoClock;
		this.edt = edt;
	}

	void setPresenter(final CountdownPresenter presenter) {
		this.presenter.set(presenter);
	}

	boolean isActive() {
		return active.get() != null;
	}

	CountdownQuality getQuality() {
		return quality.get();
	}

	void start(final PlaybackCountdown.CountdownPlan plan, final boolean show, final Runnable onComplete) {
		if (plan == null || plan.isEmpty()) {
			onComplete.run();
			return;
		}
		cancel();
		quality.set(CountdownQuality.RICH);
		final Session session = new Session(plan, show, onComplete, nanoClock.getAsLong());
		session.snapshot = snapshot(session, 0L);
		active.set(session);
		if (show) {
			final CountdownPresenter target = presenter.get();
			if (target != null) {
				dispatch(target::showCountdown);
			}
			publish(session);
		}
		final long remaining = plan.totalNanos();
		if (remaining <= 0L) {
			scheduler.schedule(() -> complete(session), 0L);
		} else {
			scheduler.schedule(() -> complete(session), remaining);
			if (show) {
				scheduleFrame(session);
			}
		}
	}

	void cancel() {
		final Session session = active.getAndSet(null);
		if (session != null && session.show) {
			final CountdownPresenter target = presenter.get();
			if (target != null) {
				dispatch(target::hideCountdown);
			}
		}
	}

	void reportPaintNanos(final long paintNanos) {
		final CountdownQuality current = quality.get();
		final CountdownQuality target;
		if (paintNanos > REDUCED_PAINT_LIMIT_NANOS) {
			target = CountdownQuality.MINIMAL;
		} else if (paintNanos > RICH_PAINT_LIMIT_NANOS) {
			target = CountdownQuality.REDUCED;
		} else {
			return;
		}
		if (target.ordinal() > current.ordinal()) {
			quality.compareAndSet(current, target);
		}
	}

	private void scheduleFrame(final Session session) {
		if (active.get() != session) {
			return;
		}
		scheduler.schedule(() -> runFrame(session), nextFrameDelay(session));
	}

	private void runFrame(final Session session) {
		if (active.get() != session) {
			return;
		}
		// A still-pending update means the EDT did not consume the previous frame.
		if (session.updatePending.get()) {
			degradeQuality();
		}
		publish(session);
		scheduleFrame(session);
	}

	private void degradeQuality() {
		while (true) {
			final CountdownQuality current = quality.get();
			final CountdownQuality next = switch (current) {
			case RICH -> CountdownQuality.REDUCED;
			case REDUCED, MINIMAL -> CountdownQuality.MINIMAL;
			};
			if (next == current || quality.compareAndSet(current, next)) {
				return;
			}
		}
	}

	private long nextFrameDelay(final Session session) {
		final long elapsed = Math.max(0L, nanoClock.getAsLong() - session.startNanos);
		final long remaining = session.plan.totalNanos() - elapsed;
		if (remaining <= 0L) {
			return MIN_FRAME_NANOS;
		}
		final long delay;
		switch (quality.get()) {
		case RICH -> delay = RICH_FRAME_NANOS;
		case REDUCED -> delay = REDUCED_FRAME_NANOS;
		case MINIMAL -> {
			if (remaining <= FINAL_FADE_NANOS) {
				delay = MINIMAL_FINAL_FADE_FRAME_NANOS;
			} else {
				final double tick = elapsed / session.plan.nanosPerTick();
				final long nextTick = (long) Math.floor(tick) + 1L;
				final long nextTickNanos = Math.min(session.plan.totalNanos(),
						Math.round(nextTick * session.plan.nanosPerTick()));
				delay = Math.max(MINIMAL_FRAME_NANOS, nextTickNanos - elapsed);
			}
		}
		default -> delay = RICH_FRAME_NANOS;
		}
		return Math.max(MIN_FRAME_NANOS, Math.min(delay, remaining));
	}

	private void publish(final Session session) {
		if (active.get() != session || !session.show) {
			return;
		}
		session.snapshot = snapshot(session, Math.max(0L, nanoClock.getAsLong() - session.startNanos));
		if (session.updatePending.compareAndSet(false, true)) {
			dispatch(() -> {
				session.updatePending.set(false);
				if (active.get() == session) {
					final CountdownPresenter target = presenter.get();
					if (target != null) {
						target.updateCountdown(session.snapshot);
					}
				}
			});
		}
	}

	private CountdownSnapshot snapshot(final Session session, final long elapsedNanos) {
		final double nanosPerTick = session.plan.nanosPerTick();
		final double tickPosition = nanosPerTick <= 0.0 ? session.plan.tickCount()
				: Math.min(session.plan.tickCount(), elapsedNanos / nanosPerTick);
		final int tickIndex = Math.min(session.plan.tickCount() - 1, (int) Math.floor(tickPosition));
		final double tickProgress = Math.max(0.0, Math.min(1.0, tickPosition - tickIndex));
		final int remainingTicks = session.plan.tickCount() - tickIndex;
		return new CountdownSnapshot(remainingTicks, tickProgress, quality.get());
	}

	private void complete(final Session session) {
		if (!active.compareAndSet(session, null)) {
			return;
		}
		if (session.show) {
			final CountdownPresenter target = presenter.get();
			if (target != null) {
				dispatch(target::hideCountdown);
			}
		}
		session.onComplete.run();
	}

	private void dispatch(final Runnable action) {
		edt.execute(action);
	}

}
