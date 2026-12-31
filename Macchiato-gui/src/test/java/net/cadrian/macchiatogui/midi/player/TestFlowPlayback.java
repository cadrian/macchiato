/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.midi.player;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Flow;
import net.cadrian.macchiatogui.nwc.model.FlowStyle;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestFlowPlayback {

	@Test
	public void dsAlCodaJumpsToSegnoThenToCoda() {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(flow(FlowStyle.SEGNO));
		staff.addElement(note());
		staff.addElement(flow(FlowStyle.TO_CODA));
		staff.addElement(note());
		staff.addElement(flow(FlowStyle.DS_AL_CODA));
		staff.addElement(note());
		staff.addElement(flow(FlowStyle.CODA));
		staff.addElement(note());
		score.addStaff(staff);

		final List<FlowPlaybackPlanner.Segment> segments = FlowPlaybackPlanner.plan(score);
		assertEquals(3, segments.size());
		final long q = NoteDuration.Tick.QUARTER;
		assertEquals(0, segments.get(0).startTick());
		assertEquals(2 * q, segments.get(0).endTick());
		assertEquals(0, segments.get(1).startTick());
		assertEquals(q, segments.get(1).endTick());
		assertEquals(3 * q, segments.get(2).startTick());
		assertEquals(4 * q, segments.get(2).endTick());
	}

	private static Note note() {
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		note.setDuration(duration);
		return note;
	}

	private static Flow flow(final FlowStyle style) {
		final Flow flow = new Flow();
		flow.setStyle(style);
		return flow;
	}

}
