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
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestMpcMidi {

	private static final long Q = NoteDuration.Tick.QUARTER;

	@Test
	public void linearSweepProducesStaircase() throws Exception {
		final Score score = parse("|MPC|Controller:expression|Style:Linear Sweep|TimeRes:Quarter|SweepRes:2"
				+ "|Pt1:0,0|Pt2:4,127|Pos:0\n");
		final AutomationTimeline timeline = ScoreAutomationPlanner.plan(score.getStaff(0)).timeline();
		final AutomationTarget cc = AutomationTarget.controlChange(11);
		final List<AutomationCurve> curves = timeline.getCurves(cc);
		assertEquals(1, curves.size());
		final AutomationCurve curve = curves.get(0);
		assertEquals(0, curve.getStartTick());
		assertEquals(4 * Q, curve.getEndTick());
		assertEquals(0.0, curve.valueAt(0), 0.001);
		assertEquals(63.5, curve.valueAt(2 * Q), 0.001);
		assertEquals(127.0, curve.valueAt(4 * Q), 0.001);
		assertEquals(95.25, curve.valueAt(3 * Q), 0.001);
	}

	@Test
	public void absoluteEmitsOnlySettingTicks() throws Exception {
		final Score score = parse("|MPC|Controller:volume|Style:Absolute|TimeRes:Quarter|SweepRes:1"
				+ "|Pt1:0,10|Pt2:2,100|Pos:0\n|Note|Dur:Half|Pos:0\n");
		final ScoreAutomationPlanner.Plan plan = ScoreAutomationPlanner.plan(score.getStaff(0));
		final List<String> events = new ArrayList<>();
		AutomationEmitter.emit(plan.timeline(), plan.sampleTicks(), new AutomationEmitter.Sink() {
			@Override
			public void controlChange(final long tick, final int controller, final int value) {
				events.add("CC" + controller + "@" + tick + "=" + value);
			}

			@Override
			public void tempoChange(final long tick, final int bpm) {
				events.add("TEMPO@" + tick + "=" + bpm);
			}

			@Override
			public void pitchBend(final long tick, final int value) {
				events.add("PB@" + tick + "=" + value);
			}
		});
		assertEquals(List.of("CC7@0=10", "CC7@" + 2 * Q + "=100"), events);
	}

	@Test
	public void tempoAndPitchBendTargetsAreSupported() throws Exception {
		final Score score = parse("|MPC|Controller:tempo|Style:Linear Sweep|TimeRes:Quarter|SweepRes:1"
				+ "|Pt1:0,60|Pt2:2,120|Pos:0\n"
				+ "|MPC|Controller:pitch bend|Style:Absolute|TimeRes:Quarter|SweepRes:1"
				+ "|Pt1:0,0|Pt2:1,127|Pos:0\n");
		final AutomationTimeline timeline = ScoreAutomationPlanner.plan(score.getStaff(0)).timeline();
		final AutomationCurve tempo = timeline.getCurves(AutomationTarget.TEMPO).get(0);
		assertEquals(60.0, tempo.valueAt(0), 0.001);
		assertEquals(120.0, tempo.valueAt(2 * Q), 0.001);
		final AutomationCurve bend = timeline.getCurves(AutomationTarget.PITCH_BEND).get(0);
		assertEquals(0.0, bend.valueAt(0), 0.001);
		assertEquals(16383.0, bend.valueAt(Q), 0.001);
	}

	@Test
	public void resetPointBreaksSweep() throws Exception {
		final Score score = parse("|MPC|Controller:pan|Style:Absolute|TimeRes:Quarter|SweepRes:1"
				+ "|Pt1:0,0|Pt2:2,100|Pt3:,20|Pos:0\n");
		final AutomationTimeline timeline = ScoreAutomationPlanner.plan(score.getStaff(0)).timeline();
		final List<AutomationCurve> curves = timeline.getCurves(AutomationTarget.controlChange(10));
		assertEquals(2, curves.size());
		assertTrue(curves.get(1).getStartTick() == 0);
		assertEquals(20.0, curves.get(1).valueAt(0), 0.001);
	}

	private static Score parse(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-mpc-midi", ".nwctxt");
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n" + body
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			return new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
	}

}
