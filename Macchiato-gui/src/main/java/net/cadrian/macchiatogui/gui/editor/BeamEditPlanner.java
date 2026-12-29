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
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.cadrian.macchiatogui.nwc.model.BeamPosition;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

/**
 * Computes deterministic beam-marker changes for a selection without mutating
 * the model. Selected normal notes/chords are used when present; selected grace
 * notes are skipped in a mixed selection. Existing valid groups touched by the
 * selection are normalized/split so no malformed FIRST..END chain is produced.
 */
final class BeamEditPlanner {

	record Change(SoundingElement element, BeamPosition oldBeam, BeamPosition newBeam) {
	}

	private BeamEditPlanner() {
	}

	static List<Change> plan(final Staff staff, final List<SoundingElement> selectedSounding) {
		final List<SoundingElement> eligible = eligibleSelection(selectedSounding);
		if (eligible.size() < 2 || !eligible.stream().allMatch(BeamEditPlanner::isBeamable)) {
			return List.of();
		}

		final List<List<SoundingElement>> groups = findBeamGroups(staff);
		final Map<SoundingElement, Integer> groupOf = new IdentityHashMap<>();
		for (int groupIndex = 0; groupIndex < groups.size(); groupIndex++) {
			for (final SoundingElement member : groups.get(groupIndex)) {
				groupOf.put(member, groupIndex);
			}
		}

		final Set<SoundingElement> selectedSet = Collections.newSetFromMap(new IdentityHashMap<>());
		selectedSet.addAll(eligible);
		final Set<Integer> selectedGroupIds = new HashSet<>();
		boolean allSameGroup = true;
		Integer commonGroup = null;
		for (final SoundingElement element : eligible) {
			final Integer group = groupOf.get(element);
			if (group == null) {
				allSameGroup = false;
				continue;
			}
			selectedGroupIds.add(group);
			if (commonGroup == null) {
				commonGroup = group;
			} else if (!commonGroup.equals(group)) {
				allSameGroup = false;
			}
		}

		final Map<SoundingElement, BeamPosition> updates = new IdentityHashMap<>();
		if (allSameGroup) {
			normalizeRemaining(groups.get(commonGroup), selectedSet, updates);
			for (final SoundingElement element : eligible) {
				updates.put(element, null);
			}
		} else {
			for (final List<SoundingElement> group : groups) {
				boolean intersects = false;
				for (final SoundingElement member : group) {
					if (selectedSet.contains(member)) {
						intersects = true;
						break;
					}
				}
				if (intersects) {
					normalizeRemaining(group, selectedSet, updates);
				}
			}
			if (selectedGroupIds.size() > 1) {
				// Several existing beam groups are involved: first un-beam the
				// whole selection; a subsequent Ctrl+B creates the merged group.
				for (final SoundingElement element : eligible) {
					updates.put(element, null);
				}
			} else {
				for (int i = 0; i < eligible.size(); i++) {
					final BeamPosition beam = i == 0 ? BeamPosition.FIRST
							: i == eligible.size() - 1 ? BeamPosition.END : BeamPosition.MIDDLE;
					updates.put(eligible.get(i), beam);
				}
			}
		}

		final List<Change> result = new ArrayList<>();
		final int count = staff.getElementsCount();
		for (int i = 0; i < count; i++) {
			final VisibleElement element = staff.getElement(i);
			if (element instanceof final SoundingElement sounding && updates.containsKey(sounding)) {
				final BeamPosition oldBeam = sounding.getBeamPosition();
				final BeamPosition newBeam = updates.get(sounding);
				if (oldBeam != newBeam) {
					result.add(new Change(sounding, oldBeam, newBeam));
				}
			}
		}
		return result;
	}

	private static List<SoundingElement> eligibleSelection(final List<SoundingElement> selected) {
		boolean hasNormal = false;
		for (final SoundingElement element : selected) {
			if (!element.isGrace()) {
				hasNormal = true;
				break;
			}
		}
		final List<SoundingElement> result = new ArrayList<>();
		for (final SoundingElement element : selected) {
			if (hasNormal && element.isGrace()) {
				continue;
			}
			result.add(element);
		}
		return result;
	}

	private static boolean isBeamable(final SoundingElement element) {
		if (element.getDuration() == null) {
			return false;
		}
		final NoteDuration duration = element.getDuration().getDuration();
		return duration == NoteDuration.EIGHTH || duration == NoteDuration.SIXTEENTH
				|| duration == NoteDuration.THIRTY_SECOND || duration == NoteDuration.SIXTY_FOURTH;
	}

	private static List<List<SoundingElement>> findBeamGroups(final Staff staff) {
		final List<List<SoundingElement>> groups = new ArrayList<>();
		List<SoundingElement> current = null;
		final int count = staff.getElementsCount();
		for (int i = 0; i < count; i++) {
			final VisibleElement element = staff.getElement(i);
			if (!(element instanceof final SoundingElement sounding)) {
				continue;
			}
			final BeamPosition beam = sounding.getBeamPosition();
			if (beam == null) {
				continue;
			}
			switch (beam) {
			case FIRST -> {
				current = new ArrayList<>();
				current.add(sounding);
			}
			case MIDDLE -> {
				if (current != null) {
					current.add(sounding);
				}
			}
			case END -> {
				if (current != null) {
					current.add(sounding);
					if (current.size() >= 2) {
						groups.add(current);
					}
					current = null;
				}
			}
			}
		}
		return groups;
	}

	private static void normalizeRemaining(final List<SoundingElement> group,
			final Set<SoundingElement> selected, final Map<SoundingElement, BeamPosition> updates) {
		List<SoundingElement> run = new ArrayList<>();
		for (final SoundingElement member : group) {
			if (selected.contains(member)) {
				flushRun(run, updates);
				run = new ArrayList<>();
			} else {
				run.add(member);
			}
		}
		flushRun(run, updates);
	}

	private static void flushRun(final List<SoundingElement> run,
			final Map<SoundingElement, BeamPosition> updates) {
		if (run.isEmpty()) {
			return;
		}
		if (run.size() == 1) {
			updates.put(run.get(0), null);
			return;
		}
		for (int i = 0; i < run.size(); i++) {
			final BeamPosition beam = i == 0 ? BeamPosition.FIRST
					: i == run.size() - 1 ? BeamPosition.END : BeamPosition.MIDDLE;
			updates.put(run.get(i), beam);
		}
	}

}
