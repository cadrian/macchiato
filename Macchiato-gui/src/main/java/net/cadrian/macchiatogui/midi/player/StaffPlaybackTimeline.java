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
import java.util.List;

import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

/**
 * Single-pass playback projection of one staff: per-element written start/end
 * ticks plus the effective clef, key signature, bar accidental state, and bar
 * length seen when visiting that element.
 */
final class StaffPlaybackTimeline {

	record Context(Clef clef, KeySignature keySignature, KeySignature barKeySignature, long barLength) {
	}

	record Entry(int index, VisibleElement modelElement, long startTick, long endTick, Context context) {
	}

	private final List<Entry> entries;
	private final long totalTicks;

	StaffPlaybackTimeline(final List<Entry> entries, final long totalTicks) {
		this.entries = entries;
		this.totalTicks = totalTicks;
	}

	static StaffPlaybackTimeline of(final Staff staff) {
		final List<Entry> entries = new ArrayList<>();
		Clef clef = new Clef();
		KeySignature keySignature = new KeySignature();
		KeySignature barKeySignature = new KeySignature();
		long barLength = 4 * PlaybackTiming.getDuration(NoteDuration.QUARTER, 4, 4);
		long tick = 0;
		final TiePitchTracker tiePitch = new TiePitchTracker();
		final int count = staff.getElementsCount();
		for (int i = 0; i < count; i++) {
			final VisibleElement element = staff.getElement(i);
			final long start = tick;
			final long writtenDuration = element instanceof final MultiRestBar multiRestBar
					? multiRestBar.getBarCount() * barLength
					: PlaybackTiming.writtenDuration(element);
			final long end = start + writtenDuration + PlaybackTiming.pauseDuration(element);
			entries.add(new Entry(i, element, start, end,
					new Context(copyClef(clef), new KeySignature(keySignature), new KeySignature(barKeySignature),
							barLength)));
			if (element instanceof final Clef newClef) {
				clef = newClef;
			} else if (element instanceof final KeySignature newKeySignature) {
				keySignature = newKeySignature;
				barKeySignature = new KeySignature(keySignature);
			} else if (element instanceof final MultiRestBar multiRestBar) {
				// visitor handles multi-rest with its own bar-length UI triggers
			} else if (element instanceof Bar) {
				barKeySignature = new KeySignature(keySignature);
			} else if (element instanceof final TimeSignature timeSignature) {
				barLength = timeSignature.getBeats()
						* PlaybackTiming.getDuration(timeSignature.getBeatValue(), 1, 1);
			} else if (element instanceof final Note note) {
				updateBarKeySignature(clef, barKeySignature, tiePitch, note);
			} else if (element instanceof final Chord chord) {
				updateBarKeySignature(clef, barKeySignature, tiePitch, chord);
			}
			tick = end;
		}
		return new StaffPlaybackTimeline(List.copyOf(entries), tick);
	}

	private static void updateBarKeySignature(final Clef clef, final KeySignature barKeySignature,
			final TiePitchTracker tiePitch, final SoundingElement sounding) {
		if (sounding.isMuted()) {
			tiePitch.breakTies();
			return;
		}
		tiePitch.beginElement();
		final int primaryCount = sounding.getPositionCount();
		for (int i = 0; i < primaryCount; i++) {
			tiePitch.resolve(clef, barKeySignature, sounding.getPosition(i), sounding.getAccidental(i), false,
					sounding.isTie() || sounding.isTie(i));
		}
		if (sounding instanceof final Chord chord
				&& (chord.isGrace() || chord.getDuration2() != null || chord.getPosition2Count() > 0)) {
			final int secondaryCount = chord.getPosition2Count();
			for (int i = 0; i < secondaryCount; i++) {
				tiePitch.resolve(clef, barKeySignature, chord.getPosition2(i), chord.getAccidental2(i), true,
						chord.isTie() || chord.isTie2(i));
			}
		}
		tiePitch.endElement();
	}

	private static Clef copyClef(final Clef source) {
		final Clef result = new Clef();
		result.setType(source.getType());
		result.setOctaveShift(source.getOctaveShift());
		return result;
	}

	List<Entry> entries() {
		return entries;
	}

	Entry entry(final int index) {
		return entries.get(index);
	}

	int size() {
		return entries.size();
	}

	long totalTicks() {
		return totalTicks;
	}

}
