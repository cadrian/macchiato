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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

public class TestAutomationTimeline {

	@Test
	public void linearCurveInterpolatesAndClamps() {
		final LinearAutomationCurve curve = LinearAutomationCurve.ramp(10, 20, 110, 120);
		assertEquals(20.0, curve.valueAt(0), 0.001);
		assertEquals(20.0, curve.valueAt(10), 0.001);
		assertEquals(70.0, curve.valueAt(60), 0.001);
		assertEquals(120.0, curve.valueAt(110), 0.001);
		assertEquals(120.0, curve.valueAt(200), 0.001);
	}

	@Test
	public void timelineQueriesAndEmitterTargets() {
		final AutomationTimeline timeline = new AutomationTimeline();
		final AutomationTarget cc = AutomationTarget.controlChange(7);
		final AutomationTarget tempo = AutomationTarget.TEMPO;
		timeline.addCurve(AutomationTarget.NOTE_VELOCITY, LinearAutomationCurve.ramp(0, 40, 100, 80));
		timeline.addCurve(cc, LinearAutomationCurve.ramp(0, 10, 100, 110));
		timeline.addCurve(tempo, LinearAutomationCurve.ramp(0, 60, 100, 120));
		assertEquals(60.0, timeline.valueAt(AutomationTarget.NOTE_VELOCITY, 50, -1), 0.001);
		assertEquals(10.0, timeline.valueAt(cc, 0, -1), 0.001);
		assertTrue(timeline.hasCurveAt(cc, 100));
		assertFalse(timeline.hasCurveAt(cc, 101));

		final List<String> events = new ArrayList<>();
		AutomationEmitter.emit(timeline, List.of(0L, 50L, 100L), new AutomationEmitter.Sink() {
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
		assertEquals(List.of("CC7@0=10", "CC7@50=60", "CC7@100=110", "TEMPO@0=60", "TEMPO@50=90",
				"TEMPO@100=120"), events);
	}

}
