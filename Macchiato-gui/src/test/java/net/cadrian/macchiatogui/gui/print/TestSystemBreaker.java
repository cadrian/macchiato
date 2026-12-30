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
import net.cadrian.macchiatogui.gui.editor.element.SlurTieArc;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.gui.editor.MeasureCounter;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BeamPosition;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestSystemBreaker {

	private static final double ZOOM = 30.0;
	private static final int DPI = 300;

	@Test
	public void horizontalJustifierSpreadsExtraAndPreservesSum() {
		final double[] zero = HorizontalJustifier.distribute(10, 0);
		assertEquals(0, zero.length);
		final double[] none = HorizontalJustifier.distribute(-5, 3);
		assertEquals(0.0, none[0], 0.0);
		final double[] parts = HorizontalJustifier.distribute(10.0, 3);
		assertEquals(3, parts.length);
		assertEquals(3.333333, parts[0], 0.0001);
		assertEquals(3.333333, parts[1], 0.0001);
		assertEquals(3.333334, parts[2], 0.000001);
		assertEquals(10.0, parts[0] + parts[1] + parts[2], 0.000001);
	}

	@Test
	public void breaksByWidthAndJustifiesNonLastSystemsOnly() {
		final Score score = scoreWithMeasures(3, false);
		final double[] natural = measureWidths(score, 100000.0);
		final double startGap = SystemStartElements.startGap(settings(score, 100000.0, false).getStaffZoom());
		final double targetAvailable = natural[0] + natural[1] + 1.0 + startGap;
		final SystemBreaker.Result result = breakSystems(score, targetAvailable, false);
		assertEquals(2, result.systems().size());
		final SystemBreak first = result.systems().get(0);
		final SystemBreak last = result.systems().get(1);
		assertEquals(0, first.firstMeasureIndex());
		assertEquals(1, first.lastMeasureIndex());
		assertFalse(first.ragged());
		assertEquals(result.availableWidth(), first.width(), 0.0001);
		assertEquals(first.width() - startGap,
				first.measureWidths().stream().mapToDouble(Double::doubleValue).sum(), 0.0001);
		for (int i = 0; i < first.measureWidths().size(); i++) {
			assertTrue(first.measureWidths().get(i) >= first.naturalMeasureWidths().get(i));
		}
		assertEquals(2, last.firstMeasureIndex());
		assertEquals(2, last.lastMeasureIndex());
		assertTrue(last.ragged());
		assertEquals(last.naturalWidth(), last.width(), 0.0001);
		assertEquals(natural[2], last.naturalMeasureWidths().get(0), 0.0001);

		final SystemBreaker.Result extended = breakSystems(score, targetAvailable, true);
		final SystemBreak extendedLast = extended.systems().get(extended.systems().size() - 1);
		assertFalse(extendedLast.ragged());
		assertEquals(extended.availableWidth(), extendedLast.width(), 0.0001);
	}

	@Test
	public void forcedSystemBreakStartsNewSystem() {
		final Score score = scoreWithMeasures(4, false);
		final Staff staff = score.getStaff(0);
		final Bar forcedBar = findBars(staff).get(1);
		forcedBar.setSysBreak(true);
		final SystemBreaker.Result result = breakSystems(score, 100000.0, false);
		assertEquals(2, result.systems().size());
		assertEquals(0, result.systems().get(0).firstMeasureIndex());
		assertEquals(1, result.systems().get(0).lastMeasureIndex());
		assertEquals(2, result.systems().get(1).firstMeasureIndex());
		assertEquals(3, result.systems().get(1).lastMeasureIndex());
		assertTrue(result.systems().get(0).endTick() == result.systems().get(1).startTick());
	}

	@Test
	public void parsedSysBreakAndXBarCntDriveBreaksAndMeasureNumbers() throws Exception {
		final Path file = Files.createTempFile("macchiato-bar-print", ".nwctxt");
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n|Bar\n"
					+ "|Note|Dur:4th|Pos:0\n|Bar|XBarCnt:Y|SysBreak:Y\n"
					+ "|Note|Dur:4th|Pos:0\n|Bar\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			final Score score = new NwcModelBuilder(file.toString()).read();
			final PrintView view = buildView(score);
			final MeasureIndex index = MeasureIndex.build(view);
			assertEquals(3, index.getMeasures().size());
			assertFalse(index.getMeasures().get(0).forcedSystemBreak());
			assertTrue(index.getMeasures().get(1).forcedSystemBreak());
			assertTrue(index.getMeasures().get(1).excludeFromBarCount());
			assertEquals(1, index.getMeasures().get(0).measureNumber());
			assertEquals(MeasureCounter.NUMBER_NONE, index.getMeasures().get(1).measureNumber());
			assertEquals(2, index.getMeasures().get(2).measureNumber());

			final SystemBreaker.Result result = SystemBreaker.breakSystems(view, index,
					settings(score, 100000.0, false));
			assertEquals(2, result.systems().size());
			assertEquals(1, result.systems().get(0).lastMeasureIndex());
			assertEquals(2, result.systems().get(1).firstMeasureIndex());
		} finally {
			Files.deleteIfExists(file);
		}
	}

	@Test
	public void oversizedMeasureStaysAloneWithoutHanging() {
		final Score score = scoreWithMeasures(2, false);
		final SystemBreaker.Result result = breakSystems(score, 10.0, false);
		assertEquals(2, result.systems().size());
		assertEquals(1, result.systems().get(0).measures().size());
		assertEquals(1, result.systems().get(1).measures().size());
		assertTrue(result.systems().get(0).naturalWidth() > result.availableWidth());
		assertTrue(result.systems().get(1).naturalWidth() > result.availableWidth());

		final Score many = scoreWithMeasures(60, false);
		final SystemBreaker.Result manyResult = breakSystems(many, 10.0, false);
		assertEquals(60, manyResult.systems().size());
	}

	@Test
	public void systemStartStateTracksRunningAndAuthoredAtBoundary() {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		staff.addElement(new KeySignature());
		staff.addElement(new TimeSignature());
		staff.addElement(note());
		final Bar forcedBar = new Bar();
		forcedBar.setSysBreak(true);
		staff.addElement(forcedBar);
		final Clef bass = new Clef();
		bass.setType(ClefType.BASS);
		staff.addElement(bass);
		final KeySignature flatKey = new KeySignature();
		flatKey.set('B', Accidental.FLAT);
		staff.addElement(flatKey);
		final TimeSignature threeFour = new TimeSignature();
		threeFour.setBeats(3);
		staff.addElement(threeFour);
		staff.addElement(note());
		staff.addElement(new Bar());
		score.addStaff(staff);

		final SystemBreaker.Result result = breakSystems(score, 100000.0, false);
		assertEquals(2, result.systems().size());
		final SystemStartState first = result.systems().get(0).startState();
		assertTrue(first.firstSystem());
		assertEquals(1, first.staves().size());
		final StaffStartState firstStaff = first.staves().get(0);
		assertEquals(ClefType.TREBLE, firstStaff.clef().getType());
		assertEquals(Accidental.NATURAL, firstStaff.keySignature().get('B'));
		assertEquals(4, firstStaff.timeSignature().getBeats());
		assertTrue(firstStaff.clefAuthoredAtStart());
		assertTrue(firstStaff.keyAuthoredAtStart());
		assertTrue(firstStaff.timeAuthoredAtStart());

		final SystemStartState second = result.systems().get(1).startState();
		assertFalse(second.firstSystem());
		final StaffStartState secondStaff = second.staves().get(0);
		assertEquals(ClefType.BASS, secondStaff.clef().getType());
		assertEquals(Accidental.FLAT, secondStaff.keySignature().get('B'));
		assertEquals(3, secondStaff.timeSignature().getBeats());
		assertTrue(secondStaff.clefAuthoredAtStart());
		assertTrue(secondStaff.keyAuthoredAtStart());
		assertTrue(secondStaff.timeAuthoredAtStart());

		final Score unchanged = new Score("test");
		final Staff unchangedStaff = new Staff();
		unchangedStaff.addElement(new Clef());
		unchangedStaff.addElement(new KeySignature());
		unchangedStaff.addElement(new TimeSignature());
		unchangedStaff.addElement(note());
		final Bar unchangedBar = new Bar();
		unchangedBar.setSysBreak(true);
		unchangedStaff.addElement(unchangedBar);
		unchangedStaff.addElement(note());
		unchangedStaff.addElement(new Bar());
		unchanged.addStaff(unchangedStaff);
		final SystemBreaker.Result unchangedResult = breakSystems(unchanged, 100000.0, false);
		final StaffStartState noAuthored = unchangedResult.systems().get(1).startState().staves().get(0);
		assertEquals(ClefType.TREBLE, noAuthored.clef().getType());
		assertEquals(4, noAuthored.timeSignature().getBeats());
		assertFalse(noAuthored.clefAuthoredAtStart());
		assertFalse(noAuthored.keyAuthoredAtStart());
		assertFalse(noAuthored.timeAuthoredAtStart());
	}

	@Test
	public void beamGroupAcrossBarlinePreventsAutomaticWidthBreak() {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		final Note first = note();
		first.setBeamPosition(BeamPosition.FIRST);
		staff.addElement(first);
		staff.addElement(new Bar());
		final Note second = note();
		second.setBeamPosition(BeamPosition.END);
		staff.addElement(second);
		staff.addElement(new Bar());
		score.addStaff(staff);

		final double[] natural = measureWidths(score, 100000.0);
		final double targetAvailable = Math.max(natural[0], natural[1]) + 1.0;
		final SystemBreaker.Result result = breakSystems(score, targetAvailable, false);
		assertEquals(1, result.systems().size());
		assertEquals(2, result.systems().get(0).measures().size());
		assertTrue(result.systems().get(0).naturalWidth() > result.availableWidth());
	}

	@Test
	public void crossSystemSlurIsRecorded() {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		final Note first = note();
		first.setSlur(true);
		staff.addElement(first);
		final Bar forcedBar = new Bar();
		forcedBar.setSysBreak(true);
		staff.addElement(forcedBar);
		staff.addElement(note());
		staff.addElement(new Bar());
		score.addStaff(staff);

		final SystemBreaker.Result result = breakSystems(score, 100000.0, false);
		assertEquals(2, result.systems().size());
		assertEquals(1, result.crossSystemArcs().size());
		final CrossSystemArc cross = result.crossSystemArcs().get(0);
		assertEquals(SlurTieArc.Type.SLUR, cross.arc().getType());
		assertEquals(0, cross.sourceSystemIndex());
		assertEquals(1, cross.targetSystemIndex());
		assertEquals(0, cross.staffIndex());
		assertNotNull(cross.source());
		assertNotNull(cross.target());
	}

	private static SystemBreaker.Result breakSystems(final Score score, final double targetAvailable,
			final boolean extendLastSystem) {
		final PrintView wideView = buildView(score);
		final MeasureIndex wideIndex = MeasureIndex.build(wideView);
		final SystemBreaker.Result wide = SystemBreaker.breakSystems(wideView, wideIndex,
				settings(score, 100000.0, extendLastSystem));
		final double contentPixels = targetAvailable + wide.indent();
		score.getProperties().getPageSetup().setExtendLastSystem(extendLastSystem);
		final PrintView view = buildView(score);
		final MeasureIndex index = MeasureIndex.build(view);
		return SystemBreaker.breakSystems(view, index, settings(score, contentPixels, extendLastSystem));
	}

	private static double[] measureWidths(final Score score, final double contentPixels) {
		final PrintView view = buildView(score);
		final MeasureIndex index = MeasureIndex.build(view);
		final SystemBreaker.Result result = SystemBreaker.breakSystems(view, index,
				settings(score, contentPixels, false));
		final SystemBreak first = result.systems().get(0);
		final double[] widths = new double[first.naturalMeasureWidths().size()];
		for (int i = 0; i < widths.length; i++) {
			widths[i] = first.naturalMeasureWidths().get(i);
		}
		return widths;
	}

	private static PrintSettings settings(final Score score, final double contentPixels, final boolean extend) {
		score.getProperties().getPageSetup().setExtendLastSystem(extend);
		final double widthPoints = contentPixels * 72.0 / DPI;
		final PaperFormat paper = PaperFormat.custom("Custom", widthPoints, 2000.0, PageOrientation.PORTRAIT,
				DPI);
		return new PrintSettings(score.getProperties().getPageSetup(), paper, List.of(0), 1.0);
	}

	private static PrintView buildView(final Score score) {
		return new PrintViewBuilder().build(new ApplicationContext(), score, ZOOM);
	}

	private static Score scoreWithMeasures(final int count, final boolean extendLastSystem) {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		for (int i = 0; i < count; i++) {
			staff.addElement(note());
			staff.addElement(new Bar());
		}
		score.addStaff(staff);
		score.getProperties().getPageSetup().setExtendLastSystem(extendLastSystem);
		return score;
	}

	private static List<Bar> findBars(final Staff staff) {
		final List<Bar> bars = new ArrayList<>();
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final Bar bar) {
				bars.add(bar);
			}
		}
		return bars;
	}

	private static Note note() {
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		note.setDuration(duration);
		note.setPosition(0, 0f);
		return note;
	}

}
