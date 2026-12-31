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
package net.cadrian.macchiatogui.gui.print;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.layout.TimeSlice;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestBoundaryPrint {

	private static final double ZOOM = 30.0;
	private static final int DPI = 300;

	@Test
	public void boundaryNewSystemAndNewPageDriveBreaks() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Bar\n|Boundary|Style:NewSystem|NewPage:Y\n"
				+ "|Note|Dur:4th|Pos:0\n|Bar\n");
		final PrintView view = buildView(score);
		final MeasureIndex index = MeasureIndex.build(view);
		assertEquals(2, index.getMeasures().size());
		assertTrue(index.getMeasures().get(0).forcedSystemBreak());
		assertTrue(index.getMeasures().get(1).forcedPageBreak());

		final SystemBreaker.Result breaks = SystemBreaker.breakSystems(view, index, settings(score, 100000.0));
		assertEquals(2, breaks.systems().size());
		assertTrue(breaks.systems().get(1).startNewPage());

		final PrintDocument document = PageComposer.compose(view, index, settings(score, 100000.0));
		assertEquals(2, document.getPages().size());
	}

	@Test
	public void hiddenBoundaryIsIgnoredInPrint() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Bar\n|Boundary|Style:NewSystem|NewPage:Y|Visibility:Never\n"
				+ "|Note|Dur:4th|Pos:0\n|Bar\n");
		final PrintView view = buildView(score);
		final MeasureIndex index = MeasureIndex.build(view);
		assertFalse(index.getMeasures().get(0).forcedSystemBreak());
		assertFalse(index.getMeasures().get(1).forcedPageBreak());
		final SystemBreaker.Result breaks = SystemBreaker.breakSystems(view, index, settings(score, 100000.0));
		assertEquals(1, breaks.systems().size());
		assertFalse(breaks.systems().get(0).startNewPage());
	}

	@Test
	public void gapReservesSharedTimeSliceWidthWithoutBreakingAlignment() throws Exception {
		final String withoutGap = "|AddStaff|Name:\"S1\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Bar\n|Note|Dur:4th|Pos:0\n|Bar\n"
				+ "|AddStaff|Name:\"S2\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Bar\n|Note|Dur:4th|Pos:0\n|Bar\n";
		final String withGap = "|AddStaff|Name:\"S1\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Bar\n|Boundary|Style:Gap|Width:200|SystemConnections:N\n"
				+ "|Note|Dur:4th|Pos:0\n|Bar\n"
				+ "|AddStaff|Name:\"S2\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Bar\n|Note|Dur:4th|Pos:0\n|Bar\n";

		final PagedScoreLayout.Result plain = layout(parse(withoutGap));
		final PagedScoreLayout.Result gapped = layout(parse(withGap));
		final double plainWidth = plain.systems().get(0).naturalWidth();
		final double gappedWidth = gapped.systems().get(0).naturalWidth();
		assertTrue("gap should add printed width", gappedWidth > plainWidth + 1.0);

		final PagedSystem system = gapped.systems().get(0);
		assertFalse(system.staffGaps().isEmpty());
		final List<Double> positions = new ArrayList<>();
		boolean found = false;
		for (final TimeSlice slice : system.timeSlices()) {
			if (slice.getTime() != NoteDuration.Tick.QUARTER) {
				continue;
			}
			for (int i = 0; i < slice.getEventsCount(); i++) {
				if (slice.getEvent(i) instanceof final PositionedMusicalElement positioned) {
					positions.add(positioned.getPosition());
					found = true;
				}
			}
		}
		assertTrue(found);
		assertEquals(2, positions.size());
		assertEquals(positions.get(0), positions.get(1), 0.001);
	}

	private static PagedScoreLayout.Result layout(final Score score) {
		final PrintView view = buildView(score);
		final MeasureIndex index = MeasureIndex.build(view);
		return PagedScoreLayout.layout(view, index, settings(score, 100000.0));
	}

	private static PrintSettings settings(final Score score, final double contentPixels) {
		final double widthPoints = contentPixels * 72.0 / DPI;
		final PaperFormat paper = PaperFormat.custom("Custom", widthPoints, 2000.0, PageOrientation.PORTRAIT,
				DPI);
		return new PrintSettings(score.getProperties().getPageSetup(), paper, List.of(0, 1), 1.0);
	}

	private static PrintView buildView(final Score score) {
		return new PrintViewBuilder().build(new ApplicationContext(), score, ZOOM);
	}

	private static Score parse(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-boundary-print", ".nwctxt");
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			return new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
	}

}
