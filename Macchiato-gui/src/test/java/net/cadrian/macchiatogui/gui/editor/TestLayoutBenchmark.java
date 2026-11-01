package net.cadrian.macchiatogui.gui.editor;

import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Assume;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.layout.ScoreLayout;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

/**
 * Headless layout benchmark (not a correctness test): times build/solve/sizes
 * of ScoreLayout on the Sol score. Skipped when the sample file is absent.
 */
public class TestLayoutBenchmark {

	@Test
	public void benchmark() throws Exception {
		final Path file = Path.of(System.getProperty("user.dir"), "tmp", "sol-score.nwctxt");
		Assume.assumeTrue(Files.exists(file));
		final Score score = new NwcModelBuilder(file.toString()).read();
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		editor[0].awaitLayout();

		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor ed = editor[0];
			final StaffEditor staff = ed.getStaves().get(0);
			System.out.println("staves=" + ed.getStaves().size() + " elements=" + staff.getElementsCount());

			// warm up
			for (int i = 0; i < 3; i++) {
				layout(ed);
			}

			final int n = 10;
			long build = 0, solve = 0, sizes = 0;
			for (int i = 0; i < n; i++) {
				final long[] t = layout(ed);
				build += t[0];
				solve += t[1];
				sizes += t[2];
			}
			System.out.printf("relayout avg over %d: build=%.3fms solve=%.3fms sizes=%.3fms total=%.3fms%n", n,
					build / (double) n / 1_000_000.0, solve / (double) n / 1_000_000.0,
					sizes / (double) n / 1_000_000.0, (build + solve + sizes) / (double) n / 1_000_000.0);
		});
	}

	private static long[] layout(final ScoreEditor ed) {
		final long t0 = System.nanoTime();
		final ScoreLayout layout = new ScoreLayout(ed, (ScoreEditorBarsHeader) ed.getBarsHeader(),
				(ScoreEditorStavesHeader) ed.getStavesHeader(), ed.getStaves(), false, ed.getZoom());
		final long t1 = System.nanoTime();
		layout.solve(0, 0);
		final long t2 = System.nanoTime();
		layout.setSizes(0, 0);
		final long t3 = System.nanoTime();
		return new long[] { t1 - t0, t2 - t1, t3 - t2 };
	}

}