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
package net.cadrian.macchiatogui.midi.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestTempoVarianceMidi {

	private static final long Q = NoteDuration.Tick.QUARTER;

	@Test
	public void linearTempoRampBetweenSurroundingTempos() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Tempo|Base:4th|Tempo:60|Pos:0\n|Note|Dur:4th|Pos:0\n"
				+ "|TempoVariance|Style:Accelerando|Pos:0\n|Note|Dur:4th|Pos:0\n"
				+ "|Note|Dur:4th|Pos:0\n|Tempo|Base:4th|Tempo:120|Pos:0\n");
		final ScoreAutomationPlanner.Plan plan = ScoreAutomationPlanner.plan(score.getStaff(0));
		final List<AutomationCurve> curves = plan.timeline().getCurves(AutomationTarget.TEMPO);
		assertEquals(1, curves.size());
		final AutomationCurve curve = curves.get(0);
		assertEquals(Q, curve.getStartTick());
		assertEquals(3 * Q, curve.getEndTick());
		assertEquals(60.0, curve.valueAt(Q), 0.001);
		assertEquals(90.0, curve.valueAt(2 * Q), 0.001);
		assertEquals(120.0, curve.valueAt(3 * Q), 0.001);
	}

	@Test
	public void missingPreviousOrNextTempoProducesNoRamp() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|TempoVariance|Style:Rallentando|Pos:0\n|Note|Dur:4th|Pos:0\n"
				+ "|Tempo|Base:4th|Tempo:60|Pos:0\n");
		assertEquals(0,
				ScoreAutomationPlanner.plan(score.getStaff(0)).timeline().getCurves(AutomationTarget.TEMPO).size());
	}

	@Test
	public void pauseStylesDoNotCreateTempoRamps() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Tempo|Base:4th|Tempo:60|Pos:0\n|Note|Dur:4th|Pos:0\n"
				+ "|TempoVariance|Style:Fermata|Pause:2|Pos:0\n|Note|Dur:4th|Pos:0\n"
				+ "|TempoVariance|Style:Breath Mark|Pos:0\n|Note|Dur:4th|Pos:0\n"
				+ "|TempoVariance|Style:Caesura|Pos:0\n|Note|Dur:4th|Pos:0\n"
				+ "|Tempo|Base:4th|Tempo:120|Pos:0\n");
		assertEquals(0,
				ScoreAutomationPlanner.plan(score.getStaff(0)).timeline().getCurves(AutomationTarget.TEMPO).size());
	}

	@Test
	public void tempoBaseDurationConvertsToQuarterBpmInRamp() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Tempo|Base:Half|Tempo:60|Pos:0\n|Note|Dur:4th|Pos:0\n"
				+ "|TempoVariance|Style:Ritardando|Pos:0\n|Note|Dur:4th|Pos:0\n"
				+ "|Tempo|Base:4th|Tempo:120|Pos:0\n");
		final AutomationCurve curve = ScoreAutomationPlanner
				.plan(score.getStaff(0)).timeline().getCurves(AutomationTarget.TEMPO).get(0);
		assertEquals(120.0, curve.valueAt(Q), 0.001);
		assertEquals(120.0, curve.valueAt(2 * Q), 0.001);
		assertTrue(curve.getEndTick() > curve.getStartTick());
	}

	private static Score parse(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-tempovar-midi", ".nwctxt");
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			return new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
	}

}
