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
package net.cadrian.macchiatogui.gui.editor;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import javax.swing.SwingUtilities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.gui.editor.layout.ScoreLayout;
import net.cadrian.macchiatogui.gui.editor.layout.TimeSlice;

/**
 * Schedules coalesced background layout solves for one {@link ScoreEditor} and
 * applies their results on the EDT.
 */
final class ScoreEditorLayoutScheduler {

	private static final Logger LOGGER = LoggerFactory.getLogger(ScoreEditorLayoutScheduler.class);

	private static final ExecutorService LAYOUT_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
		final Thread thread = new Thread(r, "macchiato-layout");
		thread.setDaemon(true);
		return thread;
	});

	private final ScoreEditor editor;
	private final AtomicBoolean computingPreferredSize = new AtomicBoolean();
	private final AtomicBoolean lockComputePreferredSize = new AtomicBoolean();

	/**
	 * Guards the single background layout task: {@code layoutRunning} is true while
	 * a solve is in flight; {@code layoutDirty} coalesces edits that arrive during
	 * it so they are folded into one follow-up solve.
	 */
	private final AtomicBoolean layoutRunning = new AtomicBoolean();
	private final AtomicBoolean layoutDirty = new AtomicBoolean();
	private final AtomicLong layoutRequestCount = new AtomicLong();

	ScoreEditorLayoutScheduler(final ScoreEditor editor) {
		this.editor = editor;
	}

	/**
	 * For tests: block until this editor settles its background layout chain (a
	 * solve triggers an apply that may re-schedule another solve until no edit is
	 * pending), so element positions are deterministic before a test asserts.
	 */
	void awaitLayout() {
		for (int i = 0; i < 1000; i++) {
			try {
				LAYOUT_EXECUTOR.submit(() -> {
				}).get(10, TimeUnit.SECONDS);
			} catch (final InterruptedException e) {
				Thread.currentThread().interrupt();
				return;
			} catch (final ExecutionException | TimeoutException e) {
				throw new IllegalStateException(e);
			}
			try {
				SwingUtilities.invokeAndWait(() -> {
				});
			} catch (final InvocationTargetException e) {
				throw new IllegalStateException(e);
			} catch (final InterruptedException e) {
				Thread.currentThread().interrupt();
				return;
			}
			if (!layoutRunning.get() && !layoutDirty.get()) {
				return;
			}
		}
		throw new IllegalStateException("layout did not settle");
	}

	void computePreferredSize() {
		computePreferredSize(null);
	}

	void computePreferredSize(final Runnable run) {
		layoutRequestCount.incrementAndGet();
		if (lockComputePreferredSize.get()) {
			layoutDirty.set(true);
			return;
		}
		if (layoutRunning.get() || computingPreferredSize.getAndSet(true)) {
			layoutDirty.set(true);
			return; // coalesce: a solve is already scheduled or in flight
		}

		// Everything here runs synchronously on the EDT; keep it to the absolute
		// minimum (a viewport snapshot + a queue submit). The heavy layout is done
		// below on the background thread.
		final long edt0 = System.nanoTime();
		final ScoreEditor.LayoutState state = editor.snapshotLayoutState();
		final long edt1 = System.nanoTime();

		layoutRunning.set(true);
		LAYOUT_EXECUTOR.execute(() -> {
			final long w0 = System.nanoTime();
			ScoreLayout layout = null;
			List<TimeSlice> timeSlices = null;
			RuntimeException failure = null;
			try {
				layout = editor.createLayout(state.staves(), state.viewerMode(), state.zoom());
				timeSlices = layout.solve(0, 0);
			} catch (final RuntimeException e) {
				LOGGER.warn("Layout solve failed", e);
				failure = e;
			}
			final long w1 = System.nanoTime();
			final ScoreLayout solvedLayout = layout;
			final List<TimeSlice> solvedSlices = timeSlices;
			final RuntimeException solveFailure = failure;
			SwingUtilities.invokeLater(() -> {
				try {
					final long a0 = System.nanoTime();
					final boolean applied = solveFailure == null && solvedLayout != null
							&& editor.applyLayoutResult(solvedLayout, solvedSlices, state.anchor(), state.viewerMode(),
									state.zoom(), state.generation());
					final long a1 = System.nanoTime();
					if (applied) {
						LOGGER.info("layout EDT dispatch={}ms worker(build+solve)={}ms EDT apply={}ms",
								(edt1 - edt0) / 1_000_000.0, (w1 - w0) / 1_000_000.0, (a1 - a0) / 1_000_000.0);
					}
				} finally {
					layoutRunning.set(false);
					computingPreferredSize.set(false);
					if (layoutDirty.get()) {
						layoutDirty.set(false);
						computePreferredSize(run);
					} else if (run != null) {
						run.run();
					}
				}
			});
		});
	}

	/**
	 * Force an initial off-EDT layout pass so the first interactive edit does not
	 * race the background solver. Call from a worker thread, not the EDT.
	 */
	void warmUpLayout() {
		if (SwingUtilities.isEventDispatchThread()) {
			computePreferredSize();
			return;
		}
		try {
			SwingUtilities.invokeAndWait(this::computePreferredSize);
		} catch (final InvocationTargetException e) {
			throw new IllegalStateException(e);
		} catch (final InterruptedException e) {
			Thread.currentThread().interrupt();
			return;
		}
		awaitLayout();
	}

	long getLayoutRequestCount() {
		return layoutRequestCount.get();
	}

	void resetLayoutRequestCount() {
		layoutRequestCount.set(0);
	}

	void lockCompute() {
		lockComputePreferredSize.set(true);
	}

	void unlockCompute() {
		lockComputePreferredSize.set(false);
		SwingUtilities.invokeLater(this::computePreferredSize);
	}

}
