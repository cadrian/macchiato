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

import java.util.ArrayList;
import java.util.List;

import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.TupletPosition;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

/**
 * Computes deterministic tuplet metadata changes for a selection without
 * mutating the model. Grace notes are skipped in mixed selections; the
 * remaining normal rhythmic elements must match the spec's member count and
 * written duration, and may either be fresh or form exactly one complete
 * existing group of that spec (which toggles off).
 */
final class TupletEditPlanner {

	record Change(Duration duration, int oldDivisor, int newDivisor, int oldTime, int newTime,
			TupletPosition oldPosition, TupletPosition newPosition) {
	}

	private TupletEditPlanner() {
	}

	static TupletSpec inferSpec(final List<VisibleElement> selectedRhythmic) {
		int count = 0;
		for (final VisibleElement element : selectedRhythmic) {
			if (element instanceof final SoundingElement sounding && sounding.isGrace()) {
				continue;
			}
			if (element instanceof SoundingElement || element instanceof Rest) {
				count++;
			}
		}
		if (count == TupletSpec.DUPLET.notes()) {
			return TupletSpec.DUPLET;
		}
		if (count == TupletSpec.TRIPLET.notes()) {
			return TupletSpec.TRIPLET;
		}
		return null;
	}

	static List<Change> plan(final List<VisibleElement> selectedRhythmic, final TupletSpec spec) {
		if (spec == null) {
			return List.of();
		}
		final List<VisibleElement> eligible = new ArrayList<>();
		for (final VisibleElement element : selectedRhythmic) {
			if (element instanceof final SoundingElement sounding && sounding.isGrace()) {
				continue;
			}
			if (element instanceof SoundingElement || element instanceof Rest) {
				eligible.add(element);
			}
		}
		if (eligible.size() != spec.notes()) {
			return List.of();
		}

		Duration firstDuration = null;
		final List<List<Duration>> targets = new ArrayList<>(eligible.size());
		for (final VisibleElement element : eligible) {
			final Duration primary = durationOf(element);
			if (primary == null || primary.getDuration() == null) {
				return List.of();
			}
			if (firstDuration == null) {
				firstDuration = primary;
			} else if (firstDuration.getDuration() != primary.getDuration()
					|| firstDuration.getDotted() != primary.getDotted()) {
				return List.of();
			}
			final List<Duration> elementTargets = new ArrayList<>(2);
			elementTargets.add(primary);
			if (element instanceof final Chord chord && chord.getDuration2() != null) {
				elementTargets.add(chord.getDuration2());
			}
			targets.add(elementTargets);
		}

		boolean hasMetadata = false;
		boolean completeGroup = true;
		for (int i = 0; i < eligible.size(); i++) {
			final TupletPosition expected = positionFor(i, eligible.size());
			for (final Duration target : targets.get(i)) {
				if (target.getTupletDivisor() != 1 || target.getTupletTime() != 1
						|| target.getTupletPosition() != null) {
					hasMetadata = true;
				}
				if (target.getTupletDivisor() != spec.notes() || target.getTupletTime() != spec.time()
						|| target.getTupletPosition() != expected) {
					completeGroup = false;
				}
			}
		}
		if (hasMetadata && !completeGroup) {
			return List.of();
		}

		final List<Change> changes = new ArrayList<>();
		for (int i = 0; i < eligible.size(); i++) {
			final TupletPosition targetPosition = completeGroup ? null : positionFor(i, eligible.size());
			final int targetDivisor = completeGroup ? 1 : spec.notes();
			final int targetTime = completeGroup ? 1 : spec.time();
			for (final Duration target : targets.get(i)) {
				final int oldDivisor = target.getTupletDivisor();
				final int oldTime = target.getTupletTime();
				final TupletPosition oldPosition = target.getTupletPosition();
				if (oldDivisor != targetDivisor || oldTime != targetTime || oldPosition != targetPosition) {
					changes.add(new Change(target, oldDivisor, targetDivisor, oldTime, targetTime, oldPosition,
							targetPosition));
				}
			}
		}
		return changes;
	}

	private static Duration durationOf(final VisibleElement element) {
		if (element instanceof final SoundingElement sounding) {
			return sounding.getDuration();
		}
		if (element instanceof final Rest rest) {
			return rest.getDuration();
		}
		return null;
	}

	private static TupletPosition positionFor(final int index, final int count) {
		if (index == 0) {
			return TupletPosition.FIRST;
		}
		if (index == count - 1) {
			return TupletPosition.END;
		}
		return TupletPosition.MIDDLE;
	}

}
