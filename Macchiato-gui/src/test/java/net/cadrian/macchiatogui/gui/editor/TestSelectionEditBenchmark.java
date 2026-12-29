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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;

import org.junit.Assume;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

/**
 * Diagnostic benchmark for selection duration/accidental edits on the Sol
 * score (skipped when the sample file is absent). Wall-clock values are printed
 * for comparison, not asserted.
 */
public class TestSelectionEditBenchmark {

	private static final int ITERATIONS = 5;

	@Test
	public void selectionEditKeys() throws Exception {
		final Path file = Path.of(System.getProperty("user.dir"), "tmp", "sol-score.nwctxt");
		Assume.assumeTrue(Files.exists(file));
		final Score score = new NwcModelBuilder(file.toString()).read();
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		editor[0].awaitLayout();

		final Staff model = score.getStaff(0);
		final int[] durationRun = findDurationRun(model);
		final int[] accidentalRun = findAccidentalRun(model);
		Assume.assumeTrue(durationRun != null && accidentalRun != null);

		final int durationFrom = durationRun[0] + 1;
		final int durationTo = durationRun[1] + 1;
		final int accidentalFrom = accidentalRun[0] + 1;
		final int accidentalTo = accidentalRun[1] + 1;

		measure(editor[0], "duration-change", ITERATIONS, () -> {
			editor[0].getStaves().get(0).restoreSelection(durationFrom, durationTo);
		}, iteration -> {
			final NoteDuration initial = firstDuration(model, durationRun);
			final NoteDuration a = initial == NoteDuration.HALF ? NoteDuration.QUARTER : NoteDuration.HALF;
			final NoteDuration b = a == NoteDuration.HALF ? NoteDuration.QUARTER : NoteDuration.HALF;
			editor[0].changeDurationOnSelection(iteration % 2 == 0 ? a : b);
		});

		measure(editor[0], "accidental-toggle", ITERATIONS, () -> {
			editor[0].getStaves().get(0).restoreSelection(accidentalFrom, accidentalTo);
		}, iteration -> {
			final Accidental initial = firstAccidental(model, accidentalRun);
			final Accidental a = initial == Accidental.SHARP ? Accidental.FLAT : Accidental.SHARP;
			final Accidental b = a == Accidental.SHARP ? Accidental.FLAT : Accidental.SHARP;
			editor[0].toggleAccidentalOnSelection(iteration % 2 == 0 ? a : b);
		});

		measure(editor[0], "duration-step", ITERATIONS, () -> {
			editor[0].getStaves().get(0).restoreSelection(durationFrom, durationTo);
			editor[0].changeDurationOnSelection(NoteDuration.QUARTER);
		}, iteration -> {
			editor[0].stepSelectedDuration(iteration % 2 == 0 ? 1 : -1);
		});

		measureBurst(editor[0], "repeated-key-burst", ITERATIONS, () -> {
			editor[0].getStaves().get(0).restoreSelection(durationFrom, durationTo);
			editor[0].changeDurationOnSelection(NoteDuration.QUARTER);
		}, () -> {
			for (int i = 0; i < ITERATIONS; i++) {
				editor[0].changeDurationOnSelection(i % 2 == 0 ? NoteDuration.HALF : NoteDuration.QUARTER);
			}
		});
	}

	private static void measure(final ScoreEditor editor, final String name, final int iterations,
			final Runnable setup, final Consumer<Integer> operation) throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			setup.run();
			operation.accept(0);
		});
		editor.awaitLayout();
		editor.resetLayoutRequestCount();
		long actionNanos = 0;
		long settleNanos = 0;
		for (int i = 0; i < iterations; i++) {
			final int iteration = i;
			final long t0 = System.nanoTime();
			SwingUtilities.invokeAndWait(() -> operation.accept(iteration));
			final long t1 = System.nanoTime();
			editor.awaitLayout();
			final long t2 = System.nanoTime();
			actionNanos += t1 - t0;
			settleNanos += t2 - t1;
		}
		final long requests = editor.getLayoutRequestCount();
		print(name, iterations, actionNanos, settleNanos, requests);
	}

	private static void measureBurst(final ScoreEditor editor, final String name, final int iterations,
			final Runnable setup, final Runnable burst) throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			setup.run();
			burst.run();
		});
		editor.awaitLayout();
		editor.resetLayoutRequestCount();
		final long t0 = System.nanoTime();
		SwingUtilities.invokeAndWait(burst);
		final long t1 = System.nanoTime();
		editor.awaitLayout();
		final long t2 = System.nanoTime();
		print(name, iterations, (t1 - t0) / iterations, (t2 - t1) / iterations,
				editor.getLayoutRequestCount() / iterations);
	}

	private static void print(final String name, final int iterations, final long actionNanos, final long settleNanos,
			final long requests) {
		System.out.printf("selection-edit benchmark %s: edits=%d avgAction=%.3fms avgSettle=%.3fms "
				+ "avgTotal=%.3fms layoutRequests/edit=%.2f%n", name, iterations, actionNanos / (double) iterations / 1_000_000.0,
				settleNanos / (double) iterations / 1_000_000.0,
				(actionNanos + settleNanos) / (double) iterations / 1_000_000.0,
				requests / (double) iterations);
	}

	private static int[] findDurationRun(final Staff staff) {
		int bestStart = -1;
		int bestEnd = -1;
		int runStart = -1;
		NoteDuration previous = null;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			final VisibleElement element = staff.getElement(i);
			final NoteDuration duration;
			if (element instanceof final Note note) {
				duration = note.getDuration().getDuration();
			} else if (element instanceof final Rest rest) {
				duration = rest.getDuration().getDuration();
			} else {
				runStart = -1;
				previous = null;
				continue;
			}
			if (runStart >= 0 && duration == previous) {
				if (i - runStart > bestEnd - bestStart) {
					bestStart = runStart;
					bestEnd = i;
				}
			} else {
				runStart = i;
				previous = duration;
				if (bestStart < 0) {
					bestStart = i;
					bestEnd = i;
				}
			}
		}
		return bestStart < 0 ? null : new int[] { bestStart, bestEnd };
	}

	private static int[] findAccidentalRun(final Staff staff) {
		int bestStart = -1;
		int bestEnd = -1;
		int runStart = -1;
		Accidental previous = null;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			final VisibleElement element = staff.getElement(i);
			if (!(element instanceof final Note note)) {
				runStart = -1;
				previous = null;
				continue;
			}
			final Accidental accidental = note.getAccidental(0);
			if (runStart >= 0 && accidental == previous) {
				if (i - runStart > bestEnd - bestStart) {
					bestStart = runStart;
					bestEnd = i;
				}
			} else {
				runStart = i;
				previous = accidental;
				if (bestStart < 0) {
					bestStart = i;
					bestEnd = i;
				}
			}
		}
		return bestStart < 0 ? null : new int[] { bestStart, bestEnd };
	}

	private static NoteDuration firstDuration(final Staff staff, final int[] run) {
		final VisibleElement element = staff.getElement(run[0]);
		return element instanceof final Note note ? note.getDuration().getDuration()
				: ((Rest) element).getDuration().getDuration();
	}

	private static Accidental firstAccidental(final Staff staff, final int[] run) {
		return ((Note) staff.getElement(run[0])).getAccidental(0);
	}

}
