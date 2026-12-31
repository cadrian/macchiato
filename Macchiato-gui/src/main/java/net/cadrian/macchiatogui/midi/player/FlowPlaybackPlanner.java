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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.nwc.model.Flow;
import net.cadrian.macchiatogui.nwc.model.FlowStyle;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

/**
 * Derives the score's playback segments from the flow directions on the first
 * staff that carries them. Segments are tick ranges in playback order and can
 * be repeated when a D.C./D.S. instruction jumps back.
 */
final class FlowPlaybackPlanner {

	private static final Logger LOGGER = LoggerFactory.getLogger(FlowPlaybackPlanner.class);
	private static final int MAX_FLOW_STEPS = 100;

	record Segment(long startTick, long endTick) {
		long length() {
			return Math.max(0, endTick - startTick);
		}
	}

	private record Event(long tick, FlowStyle style) {
	}

	private FlowPlaybackPlanner() {
	}

	static List<Segment> plan(final Score score) {
		final Staff staff = flowStaff(score);
		if (staff == null) {
			return List.of();
		}
		final StaffPlaybackTimeline timeline = StaffPlaybackTimeline.of(staff);
		final List<Event> events = new ArrayList<>();
		for (final StaffPlaybackTimeline.Entry entry : timeline.entries()) {
			if (entry.modelElement() instanceof final Flow flow) {
				events.add(new Event(entry.startTick(), flow.getStyle()));
			}
		}
		events.sort(Comparator.comparingLong(Event::tick));
		long segnoTick = 0;
		long codaTick = timeline.totalTicks();
		for (final Event event : events) {
			if (event.style() == FlowStyle.SEGNO) {
				segnoTick = event.tick();
			} else if (event.style() == FlowStyle.CODA) {
				codaTick = event.tick();
			}
		}
		return simulate(events, segnoTick, codaTick, timeline.totalTicks());
	}

	private static List<Segment> simulate(final List<Event> events, final long segnoTick, final long codaTick,
			final long totalTicks) {
		final List<Segment> result = new ArrayList<>();
		final Set<Event> ignored = new HashSet<>();
		long current = 0;
		boolean afterJump = false;
		int steps = 0;
		while (steps++ < MAX_FLOW_STEPS && current < totalTicks) {
			Event nextAction = null;
			for (final Event event : events) {
				if (event.tick() < current || ignored.contains(event)) {
					continue;
				}
				if (event.style() == FlowStyle.SEGNO || event.style() == FlowStyle.CODA) {
					continue;
				}
				nextAction = event;
				break;
			}
			if (nextAction == null) {
				addSegment(result, current, totalTicks);
				return result;
			}
			final long actionTick = nextAction.tick();
			final FlowStyle style = nextAction.style();
			if (style == FlowStyle.FINE) {
				if (afterJump) {
					addSegment(result, current, actionTick);
					return result;
				}
				// ignore Fine until a D.C./D.S. has happened
				ignored.add(nextAction);
				continue;
			}
			if (style == FlowStyle.TO_CODA) {
				if (afterJump) {
					addSegment(result, current, actionTick);
					current = codaTick;
				} else {
					ignored.add(nextAction);
				}
				continue;
			}
			// D.C./D.S. instructions
			addSegment(result, current, actionTick);
			afterJump = true;
			ignored.clear();
			switch (style) {
			case DA_CAPO, DC_AL_CODA, DC_AL_FINE -> current = 0;
			case DAL_SEGNO, DS_AL_CODA, DS_AL_FINE -> current = segnoTick;
			default -> {
			}
			}
		}
		if (steps >= MAX_FLOW_STEPS) {
			LOGGER.warn("Flow playback navigation exceeded {} steps; stopping", MAX_FLOW_STEPS);
		}
		return result;
	}

	private static void addSegment(final List<Segment> result, final long start, final long end) {
		if (end > start) {
			result.add(new Segment(start, end));
		}
	}

	private static Staff flowStaff(final Score score) {
		for (int i = 0; i < score.getStaffCount(); i++) {
			final Staff staff = score.getStaff(i);
			for (int e = 0; e < staff.getElementsCount(); e++) {
				if (staff.getElement(e) instanceof Flow) {
					return staff;
				}
			}
		}
		return null;
	}

	static StaffPlaybackTimeline expand(final StaffPlaybackTimeline source, final List<Segment> segments) {
		if (segments.isEmpty()) {
			return source;
		}
		final List<StaffPlaybackTimeline.Entry> result = new ArrayList<>();
		long offset = 0;
		for (final Segment segment : segments) {
			for (final StaffPlaybackTimeline.Entry entry : source.entries()) {
				if (entry.startTick() >= segment.startTick() && entry.startTick() < segment.endTick()) {
					final long start = offset + entry.startTick() - segment.startTick();
					final long end = start + (entry.endTick() - entry.startTick());
					result.add(new StaffPlaybackTimeline.Entry(result.size(), entry.modelElement(), start, end,
							entry.context()));
				}
			}
			offset += segment.length();
		}
		return new StaffPlaybackTimeline(result, offset);
	}

}
